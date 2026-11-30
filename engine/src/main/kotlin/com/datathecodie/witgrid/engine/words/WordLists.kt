package com.datathecodie.witgrid.engine.words

import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Offline English word pools. Words use lowercase ASCII and have lengths from 3 through 12.
 *
 * [read] is blocking I/O and expands to on the order of 10^5 strings. Call it off the main thread.
 */
class WordLists private constructor(
    val playableByLength: Map<Int, List<String>>,
    val validityByLength: Map<Int, List<String>>,
    val themes: Map<String, List<String>>,
) {
    /** Checks the validity pool, which includes every playable word, using the exact lowercase spelling. */
    fun isValid(word: String): Boolean =
        validityByLength[word.length].orEmpty().binarySearch(word) >= 0

    /** Writes the word asset and closes [output]. */
    fun write(output: OutputStream) {
        GZIPOutputStream(output).bufferedWriter(Charsets.US_ASCII).use { writer ->
            writer.append("[playable]\n")
            playableByLength.values.forEach { band ->
                band.forEach { writer.append(it).append('\n') }
            }
            writer.append("[validity]\n")
            validityByLength.values.forEach { band ->
                band.forEach { writer.append(it).append('\n') }
            }
            themes.forEach { (theme, words) ->
                writer.append("[theme ").append(theme).append("]\n")
                words.forEach { writer.append(it).append('\n') }
            }
        }
    }

    companion object {
        val lengths = 3..12
        private val themeId = Regex("[a-z]+(?:-[a-z]+)*")

        /** Builds sorted, deduplicated bands and checks that every theme word is playable. */
        fun create(
            playable: Iterable<String>,
            validity: Iterable<String>,
            themes: Map<String, List<String>>,
        ): WordLists {
            val playableByLength = lengthBands(playable)
            val playableWords = playableByLength.values.flatten()
            val validityByLength = lengthBands(playableWords.asSequence() + validity.asSequence())
            val sortedThemes = themes.toSortedMap().mapValues { (theme, words) ->
                require(themeId.matches(theme) && words.isNotEmpty()) { "Invalid word theme '$theme'" }
                require(words.all { playableByLength[it.length].orEmpty().binarySearch(it) >= 0 }) {
                    "Theme '$theme' has a word outside the playable pool"
                }
                words.distinct().sorted()
            }
            return WordLists(playableByLength, validityByLength, sortedThemes)
        }

        /** Reads the word asset and closes [input]. Blocking; do not call on the main thread. */
        fun read(input: InputStream): WordLists {
            val sections = linkedMapOf<String, MutableList<String>>()
            var words: MutableList<String>? = null
            input.use { compressed ->
                GZIPInputStream(compressed).bufferedReader(Charsets.US_ASCII).useLines { lines ->
                    lines.forEach { line ->
                        if (line.startsWith('[') && line.endsWith(']')) {
                            val section = line.substring(1, line.lastIndex)
                            require(section !in sections) { "Repeated word section '$section'" }
                            words = mutableListOf<String>().also { sections[section] = it }
                        } else {
                            requireNotNull(words) { "Word before the first section" }.add(line)
                        }
                    }
                }
            }
            val playable = requireNotNull(sections.remove("playable")) { "Missing playable word section" }
            val validity = requireNotNull(sections.remove("validity")) { "Missing validity word section" }
            val themes = sections.mapKeys { (section, _) ->
                require(section.startsWith("theme ")) { "Unknown word section '$section'" }
                section.removePrefix("theme ")
            }
            return create(playable, validity, themes)
        }

        private fun lengthBands(words: Sequence<String>): Map<Int, List<String>> {
            val groups = words.groupBy { word ->
                require(word.length in lengths && word.all { it in 'a'..'z' }) { "Invalid word '$word'" }
                word.length
            }
            return lengths.associateWith { length -> groups[length].orEmpty().distinct().sorted() }
        }

        private fun lengthBands(words: Iterable<String>): Map<Int, List<String>> = lengthBands(words.asSequence())
    }
}
