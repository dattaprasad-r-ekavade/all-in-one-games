package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.words.WordLists
import java.nio.file.Files
import java.nio.file.Path

internal class WordCuration(
    private val blocked: Set<String>,
    private val stems: List<String>,
    private val notPlayable: Set<String>,
) {
    fun allowInValidity(word: String): Boolean =
        word !in blocked && stems.none { word.startsWith(it) }

    fun allowInPlayable(word: String): Boolean =
        allowInValidity(word) && word !in notPlayable

    companion object {
        fun load(): WordCuration = WordCuration(
            blocked = readCuration("block-list.txt").toSet(),
            stems = readCuration("block-stems.txt"),
            notPlayable = readCuration("not-playable.txt").toSet(),
        )

        fun readSource(path: Path, allow: (String) -> Boolean): List<String> =
            Files.newBufferedReader(path, Charsets.ISO_8859_1).useLines { lines ->
                lines.map(String::trim)
                    // Preserve case until after filtering, so proper names cannot become playable.
                    .filter { word ->
                        word.length in WordLists.lengths && word.all { it in 'a'..'z' } && allow(word)
                    }
                    .toList()
                    .also { require(it.isNotEmpty()) { "No usable words in $path" } }
            }

        fun readCuration(name: String): List<String> =
            requireNotNull(WordCuration::class.java.getResourceAsStream("words/$name")) {
                "Missing word curation file '$name'"
            }.bufferedReader(Charsets.US_ASCII).useLines { lines ->
                lines.map(String::trim).filter { it.isNotEmpty() && !it.startsWith('#') }.toList()
            }
    }
}
