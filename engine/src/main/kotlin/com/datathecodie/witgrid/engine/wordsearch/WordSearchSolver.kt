package com.datathecodie.witgrid.engine.wordsearch

/** Finds exact grid runs so hints can reveal a word without search or hidden state. */
object WordSearchSolver {
    fun findSelection(puzzle: WordSearchPuzzle, word: String): Select? {
        require(word in puzzle.words) { "Word must belong to the puzzle" }
        for (start in 0 until puzzle.cellCount) {
            for (direction in puzzle.allowedDirections) {
                val end = direction.step(start, word.length - 1, puzzle.width, puzzle.height) ?: continue
                val matches = word.indices.all { offset ->
                    val row = start / puzzle.width + direction.rowStep * offset
                    val column = start % puzzle.width + direction.columnStep * offset
                    puzzle.rows[row][column] == word[offset]
                }
                if (matches) return Select(start, end)
            }
        }
        return null
    }
}
