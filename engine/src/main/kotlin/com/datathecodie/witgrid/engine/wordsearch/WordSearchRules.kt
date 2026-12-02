package com.datathecodie.witgrid.engine.wordsearch

object WordSearchRules {
    fun applySelection(state: WordSearchState, action: Select): WordSearchState {
        require(!isWon(state.puzzle, state)) { "Puzzle is already won" }
        // A player may drag from the last letter to the first, so both readings of the line count.
        val letters = selectedLetters(state.puzzle, action)
        val listedWords = listOf(letters, letters.reversed()).filter { it in state.puzzle.words }
        require(listedWords.isNotEmpty()) { "Selection does not match a listed word" }
        val word = requireNotNull(listedWords.firstOrNull { it !in state.foundWords }) {
            "Word has already been found"
        }
        return state.copy(
            foundWords = state.foundWords + word,
            foundLines = state.foundLines + (word to action),
        )
    }

    fun isWon(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean =
        state.foundWords.containsAll(puzzle.words)

    fun isLost(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean = false

    private fun selectedLetters(puzzle: WordSearchPuzzle, action: Select): String {
        require(action.start in 0 until puzzle.cellCount && action.end in 0 until puzzle.cellCount) {
            "Selection endpoint is outside the grid"
        }
        val startRow = action.start / puzzle.width
        val startColumn = action.start % puzzle.width
        val endRow = action.end / puzzle.width
        val endColumn = action.end % puzzle.width
        val rowDistance = endRow - startRow
        val columnDistance = endColumn - startColumn
        val distance = maxOf(kotlin.math.abs(rowDistance), kotlin.math.abs(columnDistance))
        require(rowDistance == 0 || columnDistance == 0 || kotlin.math.abs(rowDistance) == kotlin.math.abs(columnDistance)) {
            "Selection must follow a straight row, column or diagonal"
        }
        val rowStep = rowDistance.compareTo(0)
        val columnStep = columnDistance.compareTo(0)
        if (distance > 0) {
            val direction = WordSearchDirection.entries.single {
                it.rowStep == rowStep && it.columnStep == columnStep
            }
            val reverseDirection = opposite(direction)
            require(direction in puzzle.allowedDirections || reverseDirection in puzzle.allowedDirections) {
                "Selection direction is not allowed for this puzzle"
            }
        }
        return buildString(distance + 1) {
            repeat(distance + 1) { offset ->
                val row = startRow + rowStep * offset
                val column = startColumn + columnStep * offset
                append(puzzle.rows[row][column])
            }
        }
    }

    fun selectionSpells(puzzle: WordSearchPuzzle, word: String, selection: Select): Boolean =
        try {
            val letters = selectedLetters(puzzle, selection)
            letters == word || letters.reversed() == word
        } catch (_: IllegalArgumentException) {
            false
        }

    private fun opposite(direction: WordSearchDirection): WordSearchDirection =
        WordSearchDirection.entries.single {
            it.rowStep == -direction.rowStep && it.columnStep == -direction.columnStep
        }
}
