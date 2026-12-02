package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal data class ValidatedBankFile(
    val name: String,
    val gameId: String,
    val pack: Pack?,
    val entries: List<BankEntry>,
) {
    val gradeHistogram: Map<String, Int>
        get() = entries.groupingBy { it.grade }.eachCount().toSortedMap()
}

internal data class ValidationReport(val files: List<ValidatedBankFile>) {
    val puzzleCount: Int
        get() = files.sumOf { it.entries.size }
}

/** File and generation operations for the offline puzzle bank. */
internal class BankgenService(
    games: List<BankGame>,
    private val bankDirectory: Path,
    private val workerCount: Int = Runtime.getRuntime().availableProcessors().coerceIn(1, 8),
) {
    private val gamesById = games.associateBy { it.id }

    init {
        require(gamesById.size == games.size) { "Bank game IDs must be unique" }
        require(workerCount > 0) { "Bank generator needs at least one worker" }
    }

    fun generate(
        gameId: String,
        pack: Pack,
        count: Int,
        seed: Long,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): Path {
        require(count > 0) { "Puzzle count must be positive" }
        return generateFile(gameId, List(count) { pack }, "${gameId}-${pack.name.lowercase()}", seed, onProgress)
    }

    fun generateDaily(
        gameId: String,
        seed: Long,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): Path = generateFile(
        gameId = gameId,
        packs = List(DAILY_PUZZLE_COUNT) { Pack.values()[it % Pack.values().size] },
        fileStem = "$gameId-daily",
        seed = seed,
        onProgress = onProgress,
    )

    fun validateAll(threadCount: Int = defaultValidationThreads()): ValidationReport {
        require(threadCount > 0) { "Validation needs at least one thread" }
        require(Files.isDirectory(bankDirectory)) { "Bank directory does not exist: $bankDirectory" }
        val files = Files.list(bankDirectory).use { paths ->
            paths.filter {
                Files.isRegularFile(it) &&
                    (it.fileName.toString().endsWith(BANK_FILE_SUFFIX) ||
                        it.fileName.toString().endsWith(INTRO_FILE_SUFFIX))
            }
                .sorted()
                .toList()
        }
        require(files.isNotEmpty()) { "No bank files found in $bankDirectory" }
        return mergeValidation(validateFiles(files, threadCount))
    }

    fun printStats(appendable: Appendable) {
        val report = validateAll()
        report.files.forEach { file ->
            appendable.append(file.name).append(": ").append(file.entries.size.toString()).append(" puzzles\n")
            file.gradeHistogram.forEach { (grade, count) ->
                appendable.append("  ").append(grade).append(": ").append(count.toString()).append('\n')
            }
        }
        appendable.append("Total: ").append(report.puzzleCount.toString()).append(" puzzles in ")
            .append(report.files.size.toString()).append(" files\n")
    }

    private fun generateFile(
        gameId: String,
        packs: List<Pack>,
        fileStem: String,
        seed: Long,
        onProgress: (completed: Int, total: Int) -> Unit,
    ): Path {
        require(packs.isNotEmpty()) { "Puzzle count must be positive" }
        val game = requireNotNull(gamesById[gameId]) { "Unknown game '$gameId'" }
        val seedStream = SplitMix64(seed)
        val puzzleSeeds = List(packs.size) { seedStream.nextLong() }
        val completed = AtomicInteger()
        val executor = Executors.newFixedThreadPool(minOf(workerCount, packs.size))
        val lines = try {
            val work = packs.indices.map { index ->
                Callable {
                    val line = game.generateLine(puzzleSeeds[index], packs[index])
                    onProgress(completed.incrementAndGet(), packs.size)
                    line
                }
            }
            executor.invokeAll(work).map { future ->
                try {
                    future.get()
                } catch (failure: ExecutionException) {
                    val cause = failure.cause ?: failure
                    throw IllegalStateException("Puzzle generation failed: ${cause.message}", cause)
                }
            }
        } finally {
            executor.shutdownNow()
        }

        Files.createDirectories(bankDirectory)
        val output = bankDirectory.resolve("$fileStem$BANK_FILE_SUFFIX")
        val existing = loadExistingUniqueness(gameId, output.fileName.toString())
        val seenIds = HashSet(existing.ids)
        val seenPuzzles = HashSet(existing.fingerprints)
        val uniqueLines = ArrayList<String>(lines.size)
        lines.forEachIndexed { index, generatedLine ->
            var attempt = 0
            var line = generatedLine
            while (true) {
                val entry = game.validateLine(line, packs[index])
                if (entry.id !in seenIds && entry.fingerprint !in seenPuzzles) {
                    seenIds.add(entry.id)
                    seenPuzzles.add(entry.fingerprint)
                    uniqueLines.add(line)
                    break
                }
                attempt += 1
                require(attempt <= UNIQUE_RETRY_LIMIT) {
                    "Could not generate a unique ${game.id} ${packs[index]} puzzle after $attempt retries"
                }
                line = game.generateLine(retrySeed(puzzleSeeds[index], attempt), packs[index])
            }
        }
        writeGzipLinesAtomically(output, uniqueLines)
        return output
    }

    private fun retrySeed(base: Long, attempt: Int): Long {
        val rng = SplitMix64(base)
        repeat(attempt) { rng.nextLong() }
        return rng.nextLong()
    }

    private fun loadExistingUniqueness(gameId: String, outputFileName: String): ExistingUniqueness {
        if (!Files.isDirectory(bankDirectory)) {
            return ExistingUniqueness(emptySet(), emptySet())
        }
        val game = gamesById[gameId] ?: return ExistingUniqueness(emptySet(), emptySet())
        val ids = HashSet<String>()
        val fingerprints = HashSet<String>()
        Files.list(bankDirectory).use { paths ->
            paths.filter { Files.isRegularFile(it) }.forEach { path ->
                val name = path.fileName.toString()
                if (name == outputFileName) return@forEach
                val info = try {
                    bankFileInfo(name)
                } catch (_: IllegalArgumentException) {
                    return@forEach
                }
                if (info.gameId != gameId) return@forEach
                val fileLines = if (info.isIntro) readTextLines(path) else readGzipLines(path)
                fileLines.forEach { line ->
                    val entry = game.validateLine(line, info.pack)
                    ids.add(entry.id)
                    fingerprints.add(entry.fingerprint)
                }
            }
        }
        return ExistingUniqueness(ids, fingerprints)
    }

    /**
     * Each file is checked on its own. A readable file keeps its lines even when the
     * count is wrong, so the caller can still report row failures. Uniqueness and daily
     * pack coverage stay on the caller, in sorted file order, so the report does not
     * follow worker completion order.
     */
    private fun validateFiles(files: List<Path>, threadCount: Int): List<FileWork> {
        // Files are read on the caller; the pool checks single lines. One slow file (Mosaic
        // Expert uniqueness) would otherwise hold the whole run on one thread.
        val prepared = files.map { path ->
            val name = path.fileName.toString()
            try {
                name to prepareFile(path)
            } catch (failure: Exception) {
                name to FileWork.structural(name, withFileName(name, failure.message ?: failure.javaClass.simpleName))
            }
        }
        val lineJobs = prepared.flatMap { (name, file) ->
            if (file !is PreparedFile) emptyList() else file.lines.indices.map { index -> Triple(name, file, index) }
        }
        val outcomes: List<LineOutcome> = if (threadCount == 1) {
            lineJobs.map { (name, file, index) -> validateLine(name, file, index) }
        } else {
            val executor = Executors.newFixedThreadPool(threadCount)
            try {
                val futures = executor.invokeAll(lineJobs.map { (name, file, index) -> Callable { validateLine(name, file, index) } })
                futures.mapIndexed { jobIndex, future ->
                    try {
                        future.get()
                    } catch (failure: ExecutionException) {
                        val (name, _, index) = lineJobs[jobIndex]
                        val cause = failure.cause ?: failure
                        LineOutcome(null, "$name line ${index + 1}: ${cause.message ?: cause.javaClass.simpleName}")
                    }
                }
            } catch (failure: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IllegalStateException("Validation was interrupted", failure)
            } finally {
                executor.shutdownNow()
            }
        }
        var next = 0
        return prepared.map { (name, file) ->
            if (file !is PreparedFile) return@map file as FileWork
            val fileOutcomes = outcomes.subList(next, next + file.lines.size)
            next += file.lines.size
            FileWork(
                name = name,
                gameId = file.game.id,
                pack = file.pack,
                outcomes = fileOutcomes,
                countFailure = file.countFailure?.let { withFileName(name, it) },
                structuralFailure = null,
            )
        }
    }

    private fun validateLine(name: String, file: PreparedFile, index: Int): LineOutcome = try {
        LineOutcome(file.game.validateLine(file.lines[index], file.pack), null)
    } catch (failure: Exception) {
        LineOutcome(null, "$name line ${index + 1}: ${failure.message ?: failure.javaClass.simpleName}")
    }

    private fun prepareFile(path: Path): PreparedFile {
        val name = path.fileName.toString()
        val info = bankFileInfo(name)
        val game = requireNotNull(gamesById[info.gameId]) {
            "No registered game engine for '${info.gameId}'"
        }
        val lines = if (info.isIntro) readTextLines(path) else readGzipLines(path)
        require(lines.isNotEmpty()) { "Bank file $name is empty" }
        val countFailure = when {
            info.isIntro && lines.size != 1 ->
                "Intro file $name must contain exactly one puzzle"
            info.pack == null && lines.size != DAILY_PUZZLE_COUNT ->
                "Daily file $name must contain $DAILY_PUZZLE_COUNT puzzles"
            else -> null
        }
        return PreparedFile(game, info.pack, lines, countFailure)
    }

    /**
     * Failures stay in file order. Inside a file the count failure comes first, then each
     * row (line failure, duplicate id, duplicate layout), then a missing daily pack.
     * That order does not depend on which worker finished first.
     */
    private fun mergeValidation(works: List<FileWork>): ValidationReport {
        val seenIds = HashSet<String>()
        val seenPuzzles = HashSet<String>()
        val failures = mutableListOf<String>()
        val validatedFiles = mutableListOf<ValidatedBankFile>()
        for (work in works) {
            val structuralFailure = work.structuralFailure
            if (structuralFailure != null) {
                failures += structuralFailure
                continue
            }
            val countFailure = work.countFailure
            if (countFailure != null) {
                failures += countFailure
            }
            val entries = ArrayList<BankEntry>(work.outcomes.size)
            val decodedPacks = HashSet<Pack>()
            var linesOk = countFailure == null
            work.outcomes.forEachIndexed { index, outcome ->
                val lineFailure = outcome.failure
                if (lineFailure != null) {
                    failures += lineFailure
                    linesOk = false
                    return@forEachIndexed
                }
                val entry = requireNotNull(outcome.entry)
                decodedPacks += entry.pack
                val rowFailures = duplicateFailures(work, index, entry, seenIds, seenPuzzles)
                if (rowFailures.isNotEmpty()) {
                    failures += rowFailures
                    linesOk = false
                } else {
                    entries += entry
                }
            }
            if (work.pack == null && decodedPacks != Pack.values().toSet()) {
                failures += "${work.name}: daily file must include every pack"
                linesOk = false
            }
            if (linesOk) {
                validatedFiles += ValidatedBankFile(work.name, work.gameId, work.pack, entries)
            }
        }
        if (failures.isNotEmpty()) {
            throw BankValidationException(failures.joinToString(separator = "\n"))
        }
        return ValidationReport(validatedFiles)
    }

    /**
     * The id check and the layout check both run. A duplicate id still records its layout,
     * so one row can report both and a later row can still report that layout.
     */
    private fun duplicateFailures(
        work: FileWork,
        index: Int,
        entry: BankEntry,
        seenIds: MutableSet<String>,
        seenPuzzles: MutableSet<String>,
    ): List<String> {
        val rowFailures = mutableListOf<String>()
        if (!seenIds.add("${work.gameId}|${entry.id}")) {
            rowFailures += "${work.name} line ${index + 1}: Duplicate puzzle ID '${entry.id}' in the bank"
        }
        if (!seenPuzzles.add("${work.gameId}|${entry.fingerprint}")) {
            rowFailures += "${work.name} line ${index + 1}: Duplicate ${work.gameId} puzzle in ${work.name}"
        }
        return rowFailures
    }

    private fun withFileName(fileName: String, message: String): String =
        if (message.startsWith(fileName)) message else "$fileName: $message"

    private fun bankFileInfo(fileName: String): BankFileInfo {
        if (fileName.endsWith(INTRO_FILE_SUFFIX)) {
            val gameId = fileName.removeSuffix(INTRO_FILE_SUFFIX)
            require(gameId.isNotBlank()) { "Invalid intro file name '$fileName'" }
            return BankFileInfo(gameId, Pack.EASY, isIntro = true)
        }
        require(fileName.endsWith(BANK_FILE_SUFFIX)) { "Unsupported bank file '$fileName'" }
        val stem = fileName.removeSuffix(BANK_FILE_SUFFIX)
        val delimiter = stem.lastIndexOf('-')
        require(delimiter > 0 && delimiter < stem.lastIndex) { "Invalid bank file name '$fileName'" }
        val gameId = stem.substring(0, delimiter)
        val packName = stem.substring(delimiter + 1)
        val pack = if (packName == "daily") null else {
            requireNotNull(Pack.values().firstOrNull { it.name.equals(packName, ignoreCase = true) }) {
                "Invalid pack in bank file '$fileName'"
            }
        }
        return BankFileInfo(gameId, pack, isIntro = false)
    }

    private fun readTextLines(path: Path): List<String> = try {
        Files.newBufferedReader(path, StandardCharsets.UTF_8).use(BufferedReader::readLines)
    } catch (failure: IOException) {
        throw BankValidationException("Could not read bank file ${path.fileName}: ${failure.message}", failure)
    }

    private fun readGzipLines(path: Path): List<String> = try {
        GZIPInputStream(Files.newInputStream(path)).bufferedReader(StandardCharsets.UTF_8)
            .use(BufferedReader::readLines)
    } catch (failure: IOException) {
        throw BankValidationException("Could not read bank file ${path.fileName}: ${failure.message}", failure)
    }

    private fun writeGzipLinesAtomically(path: Path, lines: List<String>) {
        val temporaryPath = path.resolveSibling("${path.fileName}.tmp")
        try {
            GZIPOutputStream(Files.newOutputStream(temporaryPath)).use { compressed ->
                BufferedWriter(OutputStreamWriter(compressed, StandardCharsets.UTF_8)).use { writer ->
                    lines.forEach { line ->
                        writer.write(line)
                        writer.write('\n'.code)
                    }
                }
            }
            try {
                Files.move(temporaryPath, path, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporaryPath, path, REPLACE_EXISTING)
            }
        } catch (failure: Exception) {
            Files.deleteIfExists(temporaryPath)
            throw failure
        }
    }

    private data class BankFileInfo(val gameId: String, val pack: Pack?, val isIntro: Boolean)

    private data class ExistingUniqueness(val ids: Set<String>, val fingerprints: Set<String>)

    private data class PreparedFile(
        val game: BankGame,
        val pack: Pack?,
        val lines: List<String>,
        val countFailure: String?,
    )

    private data class LineOutcome(val entry: BankEntry?, val failure: String?)

    private data class FileWork(
        val name: String,
        val gameId: String,
        val pack: Pack?,
        val outcomes: List<LineOutcome>,
        val countFailure: String?,
        val structuralFailure: String?,
    ) {
        companion object {
            fun structural(name: String, message: String): FileWork =
                FileWork(name, "", null, emptyList(), countFailure = null, structuralFailure = message)
        }
    }

    companion object {
        const val DAILY_PUZZLE_COUNT: Int = 365
        private const val BANK_FILE_SUFFIX = ".txt.gz"
        private const val INTRO_FILE_SUFFIX = "-intro.txt"
        private const val UNIQUE_RETRY_LIMIT = 200

        fun defaultValidationThreads(): Int =
            (Runtime.getRuntime().availableProcessors() - 1).coerceAtLeast(1)
    }
}

internal class BankValidationException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)
