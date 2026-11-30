package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.Pack

/** Immutable row-major letter grid and the words hidden in it. */
data class WordSearchPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val rows: List<String>,
    val words: List<String>,
    val allowedDirections: Set<WordSearchDirection>,
) {
    val height: Int get() = rows.size
    val width: Int get() = rows.first().length
    val cellCount: Int get() = width * height

    init {
        require(bankId.isNotBlank() && bankId.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid bankId: $bankId"
        }
        require(difficulty.isNotBlank() && difficulty.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid difficulty: $difficulty"
        }
        require(rows.isNotEmpty() && rows.size <= MAX_DIMENSION) { "Grid height must be between 1 and $MAX_DIMENSION" }
        require(rows.all { it.isNotEmpty() && it.length == rows.first().length }) { "Grid rows must have equal non-zero widths" }
        require(rows.first().length <= MAX_DIMENSION) { "Grid width must not exceed $MAX_DIMENSION" }
        require(rows.all { row -> row.all { it in 'A'..'Z' } }) { "Grid must contain uppercase English letters only" }
        require(words.isNotEmpty()) { "A word search must contain at least one word" }
        require(words.all { word -> word.length in 1..MAX_DIMENSION && word.all { it in 'A'..'Z' } }) {
            "Words must contain uppercase English letters and fit the grid limit"
        }
        require(words.distinct().size == words.size) { "Words must be unique" }
        require(allowedDirections.isNotEmpty()) { "At least one direction must be allowed" }
        require(words.all { word -> containsWord(word) }) { "Every listed word must occur in an allowed direction" }
    }

    private fun containsWord(word: String): Boolean = (0 until cellCount).any { start ->
        allowedDirections.any { direction ->
            if (direction.step(start, word.length - 1, width, height) == null) {
                false
            } else {
                word.indices.all { offset ->
                    val row = start / width + direction.rowStep * offset
                    val column = start % width + direction.columnStep * offset
                    rows[row][column] == word[offset]
                }
            }
        }
    }

    companion object {
        const val MAX_DIMENSION = 20
    }
}
