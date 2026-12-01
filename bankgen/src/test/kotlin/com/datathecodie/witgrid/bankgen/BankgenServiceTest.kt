package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.BankLine
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.GameEngine
import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.Mark
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.Technique
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class BankgenServiceTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun generationUsesWorkerThreadsAndKeepsPuzzleLinesStableForASeed() {
        val firstDirectory = temporaryDirectory.resolve("first")
        val secondDirectory = temporaryDirectory.resolve("second")
        val progress = java.util.concurrent.atomic.AtomicInteger()
        val parallelEngine = FakeEngine(CountDownLatch(3))
        val firstService = service(firstDirectory, workerCount = 3, engine = parallelEngine)
        val firstPath = firstService.generate("fake", Pack.EASY, 12, 991) { _, _ ->
            progress.incrementAndGet()
        }
        val secondPath = service(secondDirectory, workerCount = 1).generate("fake", Pack.EASY, 12, 991)
        val firstLines = readGzip(firstPath)
        val secondLines = readGzip(secondPath)

        assertEquals(firstLines, secondLines)
        assertTrue(parallelEngine.generationThreads.size >= 3)
        assertTrue(Files.readAllBytes(firstPath).contentEquals(Files.readAllBytes(secondPath)))
        assertEquals(12, firstLines.size)
        assertEquals(12, progress.get())
        assertEquals(12, firstLines.map { BankLine.decode(it).id }.toSet().size)
        assertEquals(12, service(firstDirectory).validateAll().puzzleCount)

        val stats = StringBuilder()
        service(firstDirectory).printStats(stats)
        assertTrue(stats.contains("fake-step:1: 12"))
        assertTrue(stats.contains("Total: 12 puzzles in 1 files"))
    }

    @Test
    fun dailyGenerationWrites365PuzzlesAcrossMixedPacks() {
        val path = service(temporaryDirectory).generateDaily("fake", seed = 31)
        val lines = readGzip(path)
        val packCounts = lines.map { BankLine.decode(it).pack }.groupingBy { it }.eachCount()

        assertEquals("fake-daily.txt.gz", path.fileName.toString())
        assertEquals(365, lines.size)
        assertEquals(92, packCounts[Pack.EASY])
        assertEquals(91, packCounts[Pack.MEDIUM])
        assertEquals(91, packCounts[Pack.HARD])
        assertEquals(91, packCounts[Pack.EXPERT])
        assertEquals(365, service(temporaryDirectory).validateAll().puzzleCount)
    }

    @Test
    fun validationRejectsDailyFilesThatOmitAPack() {
        val bankDirectory = temporaryDirectory.resolve("single-pack-daily")
        Files.createDirectories(bankDirectory)
        val engine = FakeEngine()
        val lines = (0 until BankgenService.DAILY_PUZZLE_COUNT).map { index ->
            engine.encodePuzzle(engine.generate(SplitMix64(index.toLong()), Pack.EASY))
        }
        writeGzip(bankDirectory.resolve("fake-daily.txt.gz"), lines)

        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(bankDirectory).validateAll()
        }

        assertTrue(failure.message.orEmpty().contains("must include every pack"))
    }

    @Test
    fun validateAllFailsWithFileAndLineForACorruptedPuzzle() {
        val bankDirectory = temporaryDirectory.resolve("bank")
        Files.createDirectories(bankDirectory)
        val validLine = fakeGame().generateLine(8, Pack.MEDIUM)
        writeGzip(bankDirectory.resolve("fake-medium.txt.gz"), listOf(validLine, "broken"))
        val output = StringBuilder()
        val errors = StringBuilder()

        val exitCode = BankgenCommandLine(service(bankDirectory), output, errors)
            .run(arrayOf("validate", "--all"))

        assertEquals(1, exitCode)
        assertTrue(errors.contains("fake-medium.txt.gz line 2"))
        assertFalse(output.contains("Validated"))
    }

    @Test
    fun validationIncludesOneRawEasyIntroPuzzle() {
        val bankDirectory = temporaryDirectory.resolve("intro-bank")
        Files.createDirectories(bankDirectory)
        val line = fakeGame().generateLine(18, Pack.EASY)
        Files.writeString(bankDirectory.resolve("fake-intro.txt"), "$line\n", Charsets.UTF_8)

        val report = service(bankDirectory).validateAll()
        val stats = StringBuilder()
        service(bankDirectory).printStats(stats)

        assertEquals(1, report.puzzleCount)
        assertEquals("fake-intro.txt", report.files.single().name)
        assertEquals(Pack.EASY, report.files.single().pack)
        assertTrue(stats.contains("fake-intro.txt: 1 puzzles"))
    }

    @Test
    fun validationRequiresExactlyOnePuzzleInEachRawIntroFile() {
        val bankDirectory = temporaryDirectory.resolve("multiple-intro-puzzles")
        Files.createDirectories(bankDirectory)
        val game = fakeGame()
        val lines = listOf(18L, 19L).map { seed -> game.generateLine(seed, Pack.EASY) }
        Files.writeString(
            bankDirectory.resolve("fake-intro.txt"),
            lines.joinToString(separator = "\n", postfix = "\n"),
            Charsets.UTF_8,
        )

        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(bankDirectory).validateAll()
        }

        assertTrue(failure.message.orEmpty().contains("exactly one puzzle"))
    }

    @Test
    fun validationRejectsDuplicatePuzzleContentWithDifferentIds() {
        val bankDirectory = temporaryDirectory.resolve("duplicates")
        Files.createDirectories(bankDirectory)
        val engine = FakeEngine()
        val first = engine.encodePuzzle(FakePuzzle("FAKE-A", Pack.EASY, "same", "solution", "fake-step:1"))
        val second = engine.encodePuzzle(FakePuzzle("FAKE-B", Pack.EASY, "same", "solution", "fake-step:1"))
        writeGzip(bankDirectory.resolve("fake-easy.txt.gz"), listOf(first, second))

        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(bankDirectory).validateAll()
        }

        assertTrue(failure.message.orEmpty().contains("Duplicate fake puzzle"))
    }

    @Test
    fun validationRejectsAmbiguousPuzzlesWrongGradesAndWrongFilePacks() {
        val bankDirectory = temporaryDirectory.resolve("invalid-records")
        Files.createDirectories(bankDirectory)
        val engine = FakeEngine()
        val cases = listOf(
            "fake-easy.txt.gz" to engine.encodePuzzle(
                FakePuzzle("FAKE-AMBIGUOUS", Pack.EASY, "ambiguous", "solution", "fake-step:1"),
            ),
            "fake-hard.txt.gz" to engine.encodePuzzle(
                FakePuzzle("FAKE-WRONG-PACK", Pack.MEDIUM, "payload", "solution", "fake-step:1"),
            ),
            "fake-medium.txt.gz" to engine.encodePuzzle(
                FakePuzzle("FAKE-WRONG-GRADE", Pack.MEDIUM, "payload", "solution", "wrong-grade"),
            ),
        )

        cases.forEach { (fileName, line) ->
            writeGzip(bankDirectory.resolve(fileName), listOf(line))
        }

        cases.forEach { (fileName, _) ->
            val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
                service(bankDirectory).validateAll()
            }
            assertTrue(failure.message.orEmpty().contains(fileName))
            Files.delete(bankDirectory.resolve(fileName))
        }
    }

    @Test
    fun validationReportsTruncatedGzipFileName() {
        val bankDirectory = temporaryDirectory.resolve("truncated")
        Files.createDirectories(bankDirectory)
        val path = bankDirectory.resolve("fake-easy.txt.gz")
        val completeGzip = ByteArrayOutputStream().use { buffer ->
            GZIPOutputStream(buffer).use { gzip -> gzip.write("valid-line".toByteArray()) }
            buffer.toByteArray()
        }
        Files.write(path, completeGzip.copyOf(completeGzip.size - 4))

        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(bankDirectory).validateAll()
        }

        assertTrue(failure.message.orEmpty().contains("fake-easy.txt.gz"))
    }

    @Test
    fun parallelValidationMatchesOneThreadForAGoodBankAndForTwoFailures() {
        val goodDirectory = temporaryDirectory.resolve("parallel-good")
        Files.createDirectories(goodDirectory)
        val game = fakeGame()
        writeGzip(goodDirectory.resolve("fake-medium.txt.gz"), listOf(game.generateLine(3, Pack.MEDIUM)))
        writeGzip(goodDirectory.resolve("fake-easy.txt.gz"), listOf(game.generateLine(4, Pack.EASY)))

        val sequential = service(goodDirectory).validateAll(threadCount = 1)
        val entered = CountDownLatch(2)
        val overlapping = service(
            goodDirectory,
            engine = FakeEngine(
                onCountSolutions = {
                    entered.countDown()
                    check(entered.await(5, TimeUnit.SECONDS)) { "Validation workers did not overlap" }
                },
            ),
        ).validateAll(threadCount = 4)

        assertEquals(sequential, overlapping)
        assertEquals(0L, entered.count)
        assertEquals(2, sequential.puzzleCount)
        assertEquals(
            validationReportText(goodDirectory, "--all", "--threads", "1"),
            validationReportText(goodDirectory, "--threads", "4", "--all"),
        )

        val badDirectory = temporaryDirectory.resolve("parallel-bad")
        Files.createDirectories(badDirectory)
        writeGzip(badDirectory.resolve("fake-medium.txt.gz"), listOf("broken-medium"))
        writeGzip(badDirectory.resolve("fake-easy.txt.gz"), listOf("broken-easy"))
        val oneThread = validationFailureMessage(badDirectory, threadCount = 1)
        val manyThreads = validationFailureMessage(badDirectory, threadCount = 4)

        assertEquals(oneThread, manyThreads)
        assertTrue(oneThread.contains("fake-easy.txt.gz line 1"))
        assertTrue(oneThread.contains("fake-medium.txt.gz line 1"))
        assertTrue(oneThread.indexOf("fake-easy.txt.gz") < oneThread.indexOf("fake-medium.txt.gz"))
        val oneCommand = validationReportText(badDirectory, "--all", "--threads", "1")
        val manyCommand = validationReportText(badDirectory, "--all", "--threads", "4")
        assertEquals(oneCommand, manyCommand)
        assertTrue(oneCommand.startsWith("1\n"))
        assertFalse(oneCommand.contains("Validated"))

        val mixedDirectory = temporaryDirectory.resolve("parallel-mixed")
        Files.createDirectories(mixedDirectory)
        val engine = FakeEngine()
        fun puzzle(id: String, pack: Pack, payload: String): String = engine.encodePuzzle(
            FakePuzzle(id, pack, payload, "solution", "fake-step:1"),
        )
        writeGzip(
            mixedDirectory.resolve("fake-daily.txt.gz"),
            listOf(
                puzzle("A", Pack.EASY, "layout-x"),
                "broken-daily",
                puzzle("A", Pack.EASY, "layout-y"),
                puzzle("B", Pack.EASY, "layout-y"),
            ),
        )
        writeGzip(
            mixedDirectory.resolve("fake-easy.txt.gz"),
            listOf(
                puzzle("F", Pack.EASY, "layout-x"),
                puzzle("A", Pack.EASY, "layout-z"),
                puzzle("A", Pack.EASY, "layout-x"),
            ),
        )
        Files.writeString(
            mixedDirectory.resolve("fake-intro.txt"),
            listOf(
                puzzle("D", Pack.EASY, "layout-q"),
                puzzle("D", Pack.EASY, "layout-q"),
            ).joinToString(separator = "\n", postfix = "\n"),
            Charsets.UTF_8,
        )
        writeGzip(mixedDirectory.resolve("unknown-easy.txt.gz"), listOf("ignored"))
        writeGzip(mixedDirectory.resolve("unknown-medium.txt.gz"), listOf("ignored"))
        val expectedFailures = listOf(
            "fake-daily.txt.gz: Daily file fake-daily.txt.gz must contain ${BankgenService.DAILY_PUZZLE_COUNT} puzzles",
            "fake-daily.txt.gz line 2: A bank line must have exactly six fields",
            "fake-daily.txt.gz line 3: Duplicate puzzle ID 'A' in the bank",
            "fake-daily.txt.gz line 4: Duplicate fake puzzle in fake-daily.txt.gz",
            "fake-daily.txt.gz: daily file must include every pack",
            "fake-easy.txt.gz line 1: Duplicate fake puzzle in fake-easy.txt.gz",
            "fake-easy.txt.gz line 2: Duplicate puzzle ID 'A' in the bank",
            "fake-easy.txt.gz line 3: Duplicate puzzle ID 'A' in the bank",
            "fake-easy.txt.gz line 3: Duplicate fake puzzle in fake-easy.txt.gz",
            "fake-intro.txt: Intro file fake-intro.txt must contain exactly one puzzle",
            "fake-intro.txt line 2: Duplicate puzzle ID 'D' in the bank",
            "fake-intro.txt line 2: Duplicate fake puzzle in fake-intro.txt",
            "unknown-easy.txt.gz: No registered game engine for 'unknown'",
            "unknown-medium.txt.gz: No registered game engine for 'unknown'",
        )
        val oneThreadMixed = validationFailureMessage(mixedDirectory, threadCount = 1)
        val manyThreadsMixed = validationFailureMessage(mixedDirectory, threadCount = 4)

        assertEquals(expectedFailures.joinToString(separator = "\n"), oneThreadMixed)
        assertEquals(oneThreadMixed, manyThreadsMixed)
        assertEquals(
            validationReportText(mixedDirectory, "--all", "--threads", "1"),
            validationReportText(mixedDirectory, "--all", "--threads", "4"),
        )
    }

    @Test
    fun workerExceptionFailsValidationAndNamesTheFile() {
        val bankDirectory = temporaryDirectory.resolve("worker-exception")
        Files.createDirectories(bankDirectory)
        val line = fakeGame().generateLine(9, Pack.EASY)
        writeGzip(bankDirectory.resolve("fake-easy.txt.gz"), listOf(line))
        val engine = FakeEngine(onCountSolutions = { throw IllegalStateException("solver blew up") })

        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(bankDirectory, engine = engine).validateAll(threadCount = 2)
        }

        assertTrue(failure.message.orEmpty().contains("fake-easy.txt.gz line 1"))
        assertTrue(failure.message.orEmpty().contains("solver blew up"))
    }

    @Test
    fun commandLineGeneratesPackFileAndRejectsBadArguments() {
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service(temporaryDirectory), output, errors)
        val exitCode = cli.run(
            arrayOf(
                "generate",
                "--game", "fake",
                "--pack", "hard",
                "--count", "3",
                "--seed", "5",
            ),
        )

        assertEquals(0, exitCode)
        assertTrue(output.contains("fake-hard.txt.gz"))
        assertEquals(3, readGzip(temporaryDirectory.resolve("fake-hard.txt.gz")).size)
        assertEquals(1, cli.run(arrayOf("generate", "--game", "missing", "--pack", "easy", "--count", "1", "--seed", "1")))
    }

    @Test
    fun defaultBankDirectoryResolvesFromTheGradleModuleWorkingDirectory() {
        val currentDirectory = Path.of("").toAbsolutePath().normalize()

        assertEquals(defaultBankDirectory(), defaultBankDirectory(currentDirectory.resolve("bankgen")))
    }

    private fun service(
        directory: Path,
        workerCount: Int = 3,
        engine: FakeEngine = FakeEngine(),
    ) = BankgenService(
        games = listOf(fakeGame(engine)),
        bankDirectory = directory,
        workerCount = workerCount,
    )

    private fun fakeGame(engine: FakeEngine = FakeEngine()): BankGame = EngineBankGame(engine) { grade ->
        "${grade.hardestTechnique?.id ?: "none"}:${grade.stepCount}"
    }

    private fun validationReportText(directory: Path, vararg arguments: String): String {
        val output = StringBuilder()
        val errors = StringBuilder()
        val exitCode = BankgenCommandLine(service(directory), output, errors)
            .run(arrayOf("validate", *arguments))
        return "$exitCode\n$output$errors"
    }

    private fun validationFailureMessage(directory: Path, threadCount: Int): String {
        val failure = org.junit.jupiter.api.Assertions.assertThrows(BankValidationException::class.java) {
            service(directory).validateAll(threadCount)
        }
        return failure.message.orEmpty()
    }

    private fun readGzip(path: Path): List<String> =
        GZIPInputStream(Files.newInputStream(path)).bufferedReader(Charsets.UTF_8).use { it.readLines() }

    private fun writeGzip(path: Path, lines: List<String>) {
        GZIPOutputStream(Files.newOutputStream(path)).bufferedWriter(Charsets.UTF_8).use { writer ->
            lines.forEach { line ->
                writer.write(line)
                writer.write('\n'.code)
            }
        }
    }

    private data class FakePuzzle(
        val id: String,
        val pack: Pack,
        val payload: String,
        val solution: String,
        val storedGrade: String,
    )

    private data class FakeState(val puzzle: FakePuzzle)

    private class FakeEngine(
        private val generationBarrier: CountDownLatch? = null,
        private val onCountSolutions: (() -> Unit)? = null,
    ) : GameEngine<FakePuzzle, FakeState> {
        val generationThreads = ConcurrentHashMap.newKeySet<String>()

        override val id: String = "fake"

        override fun decodePuzzle(line: String): FakePuzzle {
            val bankLine = BankLine.decode(line)
            return FakePuzzle(
                bankLine.id,
                bankLine.pack,
                bankLine.payload,
                bankLine.solution,
                bankLine.grade,
            )
        }

        override fun encodePuzzle(puzzle: FakePuzzle): String = BankLine(
            puzzle.id,
            size = 1,
            payload = puzzle.payload,
            solution = puzzle.solution,
            pack = puzzle.pack,
            grade = puzzle.storedGrade,
        ).encode()

        override fun initialState(puzzle: FakePuzzle): FakeState = FakeState(puzzle)

        override fun applyMove(state: FakeState, move: Move): FakeState = state

        override fun isSolved(puzzle: FakePuzzle, state: FakeState): Boolean = true

        override fun mistakes(puzzle: FakePuzzle, state: FakeState): List<Cell> = emptyList()

        override fun countSolutions(puzzle: FakePuzzle, limit: Int): Int {
            onCountSolutions?.invoke()
            return if (puzzle.payload == "ambiguous") minOf(2, limit) else 1
        }

        override fun nextStep(puzzle: FakePuzzle, state: FakeState): HintStep? = null

        override fun grade(puzzle: FakePuzzle): Grade = Grade(FAKE_TECHNIQUE, 1, puzzle.pack)

        override fun generate(rng: SplitMix64, pack: Pack): FakePuzzle {
            generationThreads += Thread.currentThread().name
            generationBarrier?.let { barrier ->
                barrier.countDown()
                check(barrier.await(5, TimeUnit.SECONDS)) { "Generation did not use concurrent workers" }
            }
            val token = rng.nextLong().toString(16)
            return FakePuzzle(
                id = "FAKE-${pack.name}-$token",
                pack = pack,
                payload = "payload-$token",
                solution = "solution-$token",
                storedGrade = "fake-step:1",
            )
        }

        override fun encodeState(state: FakeState): ByteArray = byteArrayOf()

        override fun decodeState(bytes: ByteArray): FakeState = FakeState(
            FakePuzzle("FAKE-RESTORED", Pack.EASY, "payload", "solution", "fake-step:1"),
        )

        private companion object {
            val FAKE_TECHNIQUE = Technique("fake-step", "Fake step", 0)
        }
    }
}
