package com.datathecodie.witgrid.games.wordsearch

import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchDirection
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchRules
import com.datathecodie.witgrid.engine.wordsearch.WordSearchSolver
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState

/** TalkBack facts for one letter. Row and column are 1-based. */
internal data class WordSearchCellSpeech(
    val letter: Char,
    val row: Int,
    val column: Int,
    val found: Boolean,
)

/** TalkBack facts for one listed word. */
internal data class WordSearchWordSpeech(
    val word: String,
    val found: Boolean,
)

internal data class WordSearchDrag(val start: Int, val current: Int, val release: Int?)

/**
 * Drag and two-tap selection for Word Search.
 * A line snaps to the nearest direction the puzzle permits and stops on the grid.
 * A line that is not an unfound listed word is dropped, which is the clear-with-no-penalty rule.
 */
internal object WordSearchBoardInput {
    fun selection(state: WordSearchState, start: Int, end: Int): Select? {
        if (WordSearchRules.isWon(state.puzzle, state)) return null
        val cells = snappedCells(state.puzzle, start, end)
        if (cells.size < 2) return null
        val letters = lettersAt(state.puzzle, cells)
        val reversed = letters.reversed()
        val matched = state.puzzle.words.any { word ->
            word !in state.foundWords && (word == letters || word == reversed)
        }
        if (!matched) return null
        return Select(cells.first(), cells.last())
    }

    fun selection(state: WordSearchState, drag: WordSearchDrag): Select? =
        drag.release?.let { release -> selection(state, drag.start, release) }

    /** Cells of the snapped line, or empty when the gesture does not make one. */
    fun snappedCells(puzzle: WordSearchPuzzle, start: Int, end: Int): List<Int> {
        if (start !in 0 until puzzle.cellCount || end !in 0 until puzzle.cellCount) return emptyList()
        val width = puzzle.width
        val startRow = start / width
        val startColumn = start % width
        val rowDelta = end / width - startRow
        val columnDelta = end % width - startColumn
        if (rowDelta == 0 && columnDelta == 0) return emptyList()
        val direction = nearestDirection(puzzle, rowDelta, columnDelta) ?: return emptyList()
        val steps = stepsToward(rowDelta, columnDelta, direction)
        val clamped = clampSteps(startRow, startColumn, direction, steps, width, puzzle.height)
        if (clamped < 1) return emptyList()
        return List(clamped + 1) { offset ->
            (startRow + direction.rowStep * offset) * width + startColumn + direction.columnStep * offset
        }
    }

    fun foundLines(state: WordSearchState): List<List<Int>> =
        state.puzzle.words.mapNotNull { word ->
            if (word !in state.foundWords) return@mapNotNull null
            // A state copied with new found words keeps its old line map; fall back to the solver's
            // placement, as a version 1 save does, so a found word is never drawn or spoken as hidden.
            val placed = state.foundLines[word]
                ?: WordSearchSolver.findSelection(state.puzzle, word)
                ?: return@mapNotNull null
            snappedCells(state.puzzle, placed.start, placed.end).takeIf { it.size >= 2 }
        }

    fun foundCellIndices(state: WordSearchState): Set<Int> = foundLines(state).flatten().toSet()

    fun cellSpeech(state: WordSearchState, index: Int, foundCellIndices: Set<Int> = foundCellIndices(state)): WordSearchCellSpeech {
        require(index in 0 until state.puzzle.cellCount) { "Cell is outside the grid" }
        val width = state.puzzle.width
        val row = index / width
        val column = index % width
        return WordSearchCellSpeech(
            letter = state.puzzle.rows[row][column],
            row = row + 1,
            column = column + 1,
            found = index in foundCellIndices,
        )
    }

    fun wordSpeech(state: WordSearchState, word: String): WordSearchWordSpeech {
        require(word in state.puzzle.words) { "Word is not on this puzzle's list" }
        return WordSearchWordSpeech(word, word in state.foundWords)
    }

    private fun lettersAt(puzzle: WordSearchPuzzle, cells: List<Int>): String = buildString(cells.size) {
        val width = puzzle.width
        for (cell in cells) {
            append(puzzle.rows[cell / width][cell % width])
        }
    }

    /**
     * Among directions the pack allows (a reverse drag counts), pick the one closest to the finger.
     * The same angle keeps the lower enum ordinal so the snap does not flicker between two axes.
     */
    private fun nearestDirection(
        puzzle: WordSearchPuzzle,
        rowDelta: Int,
        columnDelta: Int,
    ): WordSearchDirection? {
        var best: WordSearchDirection? = null
        for (direction in WordSearchDirection.entries) {
            if (!usable(puzzle, direction)) continue
            val dot = rowDelta * direction.rowStep + columnDelta * direction.columnStep
            if (dot <= 0) continue
            val current = best
            if (current == null) {
                best = direction
                continue
            }
            val bestDot = rowDelta * current.rowStep + columnDelta * current.columnStep
            val directionLength = direction.rowStep * direction.rowStep + direction.columnStep * direction.columnStep
            val bestLength = current.rowStep * current.rowStep + current.columnStep * current.columnStep
            val closer = dot.toLong() * dot * bestLength
            val incumbent = bestDot.toLong() * bestDot * directionLength
            if (closer > incumbent || (closer == incumbent && direction.ordinal < current.ordinal)) {
                best = direction
            }
        }
        return best
    }

    private fun usable(puzzle: WordSearchPuzzle, direction: WordSearchDirection): Boolean {
        if (direction in puzzle.allowedDirections) return true
        val opposite = WordSearchDirection.entries.single {
            it.rowStep == -direction.rowStep && it.columnStep == -direction.columnStep
        }
        return opposite in puzzle.allowedDirections
    }

    private fun stepsToward(rowDelta: Int, columnDelta: Int, direction: WordSearchDirection): Int {
        val lengthSquared = direction.rowStep * direction.rowStep + direction.columnStep * direction.columnStep
        val dot = rowDelta * direction.rowStep + columnDelta * direction.columnStep
        if (dot <= 0 || lengthSquared == 0) return 0
        return (dot + lengthSquared / 2) / lengthSquared
    }

    private fun clampSteps(
        row: Int,
        column: Int,
        direction: WordSearchDirection,
        steps: Int,
        width: Int,
        height: Int,
    ): Int {
        var allowed = steps
        if (direction.rowStep > 0) allowed = minOf(allowed, height - 1 - row)
        if (direction.rowStep < 0) allowed = minOf(allowed, row)
        if (direction.columnStep > 0) allowed = minOf(allowed, width - 1 - column)
        if (direction.columnStep < 0) allowed = minOf(allowed, column)
        return allowed
    }
}
