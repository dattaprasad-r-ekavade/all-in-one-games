package com.datathecodie.witgrid.games.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuBoardPlayTest {
    @Test
    fun playsHandFixturePuzzleToSolvedThroughRectangleInput() {
        val puzzle = horizontalStripFixture()
        var state = ShikakuState.initial(puzzle)

        assertFalse(ShikakuRules.isSolved(puzzle, state))
        for (row in 0 until puzzle.size) {
            val moves = ShikakuBoardInput.dragMoves(
                state = state,
                path = listOf(Cell(row * puzzle.size), Cell(row * puzzle.size + puzzle.size - 1)),
                selectedRectangleId = row + 1,
            )
            assertEquals(puzzle.size - 1, moves.size)
            state = moves.fold(state, ShikakuState::withMove)
        }

        assertTrue(ShikakuRules.isSolved(puzzle, state))
        assertEquals(puzzle.solution, state.rectangleIds.filterNotNull())
    }

    @Test
    fun dragThatHoldsExactlyOneClueSelectsThatClue() {
        val puzzle = horizontalStripFixture()
        val state = ShikakuState.initial(puzzle)
        val fullRow = listOf(Cell(6), Cell(0))

        assertEquals(1, ShikakuBoardInput.dragRectangleId(state, fullRow, selectedRectangleId = 2))
        val moves = ShikakuBoardInput.dragMoves(state, fullRow, selectedRectangleId = 2)
        assertEquals(puzzle.size - 1, moves.size)
        assertTrue(moves.all { it is Move.SetDigit && it.digit == 1 })

        val twoClues = listOf(Cell(0), Cell(puzzle.size))
        assertEquals(2, ShikakuBoardInput.dragRectangleId(state, twoClues, selectedRectangleId = 2))
    }

    @Test
    fun talkBackLabelsDistinguishClueAssignedAndEmptyCells() {
        val puzzle = horizontalStripFixture()
        val state = ShikakuState.initial(puzzle)
            .withMove(Move.SetDigit(Cell(1), 1))

        val clue = ShikakuBoardInput.cellSpeech(state, Cell(0))
        val assigned = ShikakuBoardInput.cellSpeech(state, Cell(1))
        val empty = ShikakuBoardInput.cellSpeech(state, Cell(2))

        assertEquals(ShikakuCellSpeech.CLUE, clue.kind)
        assertEquals(puzzle.size, clue.value)
        assertEquals(ShikakuCellSpeech.ASSIGNED, assigned.kind)
        assertEquals(1, assigned.value)
        assertEquals(ShikakuCellSpeech.EMPTY, empty.kind)
        assertEquals(null, empty.value)
        assertTrue(clue.kind != assigned.kind && assigned.kind != empty.kind)
    }

    @Test
    fun visibleNumbersArePuzzleCluesAndNeverAssignedRectangleIds() {
        val puzzle = horizontalStripFixture()
        val state = ShikakuState.initial(puzzle)
            .withMove(Move.SetDigit(Cell(1), 3))

        assertEquals(puzzle.size, shikakuVisibleClue(state, Cell(0)))
        assertEquals(null, shikakuVisibleClue(state, Cell(1)))
    }

    @Test
    fun refusesWrongAreaAndOccupiedRectangleAndCanClearAnAssignment() {
        val puzzle = horizontalStripFixture()
        var state = ShikakuState.initial(puzzle)

        assertEquals(
            emptyList<Move>(),
            ShikakuBoardInput.dragMoves(state, listOf(Cell(0), Cell(1)), selectedRectangleId = 1),
        )
        val firstStrip = ShikakuBoardInput.dragMoves(
            state,
            listOf(Cell(0), Cell(puzzle.size - 1)),
            selectedRectangleId = 1,
        )
        state = firstStrip.fold(state, ShikakuState::withMove)
        assertEquals(emptyList<Move>(), ShikakuBoardInput.tapMoves(state, Cell(1), 2))
        assertEquals(listOf(Move.SetDigit(Cell(1), 0)), ShikakuBoardInput.clearMoves(state, Cell(1)))
    }

    private fun horizontalStripFixture(): ShikakuPuzzle {
        val size = 7
        val clues = MutableList<Int?>(size * size) { null }
        for (row in 0 until size) clues[row * size] = size
        return ShikakuPuzzle(
            id = "SH-BOARD-HORIZONTAL-STRIPS",
            size = size,
            clues = clues,
            solution = List(size * size) { index -> index / size + 1 },
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:0",
        )
    }
}
