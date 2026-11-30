package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.words.WordLists
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal object WordAssetCommand {
    private const val MAXIMUM_COMPRESSED_BYTES = 1_000_000

    fun run(arguments: List<String>, output: Appendable): Int {
        require(arguments.size in 2..3) { "Use: words <2of12.txt> <WORD.LST> [<output-file>]" }
        val destination = (arguments.getOrNull(2)?.let(Path::of)
            ?: defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")).toAbsolutePath()
        val blocked = readCuration("block-list.txt").toSet()
        val themes = readCuration("themes.txt").map { line ->
            val (theme, words) = line.split('=', limit = 2)
            theme to words.split(' ')
        }
        require(themes.map { it.first }.distinct().size == themes.size) { "Duplicate word theme" }
        val playable = readSource(Path.of(arguments[0]), blocked)
        val validity = readSource(Path.of(arguments[1]), blocked)
        val lists = WordLists.create(playable, validity, themes.toMap())
        val compressed = ByteArrayOutputStream()
        lists.write(compressed)
        require(compressed.size() < MAXIMUM_COMPRESSED_BYTES) { "Word asset must be under 1 MB" }

        // A failed import should leave the previously committed asset intact.
        Files.createDirectories(destination.parent)
        val temporary = Files.createTempFile(destination.parent, "words-", ".tmp")
        try {
            Files.write(temporary, compressed.toByteArray())
            Files.move(temporary, destination, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
        output.append("Wrote ").append(destination.toString()).append('\n')
        return 0
    }

    private fun readSource(path: Path, blocked: Set<String>): List<String> =
        Files.newBufferedReader(path, Charsets.ISO_8859_1).useLines { lines ->
            lines.map(String::trim)
                // Preserve case until after filtering, so proper names cannot become playable.
                .filter { word ->
                    word.length in WordLists.lengths && word.all { it in 'a'..'z' } && word !in blocked
                }
                .toList()
                .also { require(it.isNotEmpty()) { "No usable words in $path" } }
        }

    private fun readCuration(name: String): List<String> =
        requireNotNull(javaClass.getResourceAsStream("words/$name")) { "Missing word curation file '$name'" }
            .bufferedReader(Charsets.US_ASCII).useLines { lines ->
                lines.map(String::trim).filter { it.isNotEmpty() && !it.startsWith('#') }.toList()
            }
}
