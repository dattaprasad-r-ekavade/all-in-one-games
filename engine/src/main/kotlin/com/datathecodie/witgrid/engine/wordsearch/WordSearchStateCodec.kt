package com.datathecodie.witgrid.engine.wordsearch

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

object WordSearchStateCodec {
    private const val MAGIC = 0x57535053 // "WSPS"
    private const val VERSION = 2
    private const val OLD_VERSION = 1
    private const val MAX_SAVE_BYTES = 1_048_576

    fun encode(state: WordSearchState): ByteArray {
        validate(state)
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeByte(VERSION)
            output.writeUTF(WordSearchCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.puzzle.words.count { it in state.foundWords })
            state.puzzle.words.filter { it in state.foundWords }.forEach { word ->
                val line = requireNotNull(state.foundLines[word])
                output.writeUTF(word)
                output.writeInt(line.start)
                output.writeInt(line.end)
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): WordSearchState {
        require(bytes.size <= MAX_SAVE_BYTES) { "State save is too large" }
        try {
            return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                require(input.readInt() == MAGIC) { "State save belongs to another game" }
                val version = input.readUnsignedByte()
                require(version == VERSION || version == OLD_VERSION) {
                    "Unsupported state save version: $version"
                }
                val puzzle = WordSearchCodec.decodeLine(input.readUTF())
                val foundCount = input.readInt()
                require(foundCount in 0..puzzle.words.size) { "Invalid found word count" }
                val foundWords = LinkedHashSet<String>(foundCount)
                val foundLines = LinkedHashMap<String, Select>(foundCount)
                repeat(foundCount) {
                    val word = input.readUTF()
                    require(word in puzzle.words) { "Save contains a word outside the puzzle" }
                    require(foundWords.add(word)) { "Save contains a duplicate found word" }
                    val line = if (version == VERSION) {
                        Select(input.readInt(), input.readInt())
                    } else {
                        requireNotNull(WordSearchSolver.findSelection(puzzle, word)) {
                            "Save contains a word with no grid placement"
                        }
                    }
                    require(WordSearchRules.selectionSpells(puzzle, word, line)) {
                        "Save contains a line that does not spell its word"
                    }
                    foundLines[word] = line
                }
                require(input.available() == 0) { "State save contains trailing data" }
                WordSearchState(puzzle, foundWords, foundLines).also(::validate)
            }
        } catch (exception: IllegalArgumentException) {
            throw exception
        } catch (exception: IOException) {
            throw IllegalArgumentException("Malformed state save", exception)
        }
    }

    private fun validate(state: WordSearchState) {
        require(state.foundWords.all { it in state.puzzle.words }) { "Found word is outside the puzzle" }
        require(state.foundLines.keys == state.foundWords) { "Found words and saved lines do not match" }
        state.foundLines.forEach { (word, line) ->
            require(WordSearchRules.selectionSpells(state.puzzle, word, line)) {
                "Saved line does not spell its word"
            }
        }
    }
}
