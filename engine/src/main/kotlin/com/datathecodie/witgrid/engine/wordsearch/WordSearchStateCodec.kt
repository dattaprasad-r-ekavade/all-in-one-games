package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object WordSearchStateCodec {
    private const val MAGIC = 0x57535053 // "WSPS"

    fun encode(state: WordSearchState): ByteArray {
        validate(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(WordSearchCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.foundWords.size)
            state.puzzle.words.filter { it in state.foundWords }.forEach(output::writeUTF)
        }
    }

    fun decode(bytes: ByteArray): WordSearchState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = WordSearchCodec.decodeLine(input.readUTF())
        val foundCount = input.readInt()
        require(foundCount in 0..puzzle.words.size) { "Invalid found word count" }
        val foundWords = LinkedHashSet<String>(foundCount)
        repeat(foundCount) {
            val word = input.readUTF()
            require(word in puzzle.words) { "Save contains a word outside the puzzle" }
            require(foundWords.add(word)) { "Save contains a duplicate found word" }
        }
        WordSearchState(puzzle, foundWords).also(::validate)
    }

    private fun validate(state: WordSearchState) {
        require(state.foundWords.all { it in state.puzzle.words }) { "Found word is outside the puzzle" }
    }
}
