package com.datathecodie.witgrid.games.tictactoe

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TicTacToeBoardInputTest {
    @Test
    fun fixtureCanBePlayedThroughBoardTapsToAWin() {
        var state = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(1L, Pack.EASY))
        val humanMoves = listOf(0, 1, 2)
        val computerReplies = listOf(3, 4)
        humanMoves.forEachIndexed { turnIndex, cell ->
            assertTrue(TicTacToeBoardInput.isCellClickable(state, cell, enabled = true))
            val action = requireNotNull(TicTacToeBoardInput.tapCell(state, cell))
            state = TicTacToeEngine.applyAction(state, action)
            if (turnIndex < computerReplies.size) {
                val replyCell = computerReplies[turnIndex]
                assertNull(TicTacToeBoardInput.tapCell(state, replyCell))
                assertFalse(TicTacToeBoardInput.isCellClickable(state, replyCell, enabled = true))
                state = TicTacToeEngine.applyAction(state, TicTacToePosition(replyCell / 3, replyCell % 3))
            }
        }

        assertEquals(MatchOutcome.WIN, TicTacToeEngine.outcome(state))
        assertNull(TicTacToeBoardInput.tapCell(state, 8))
        assertFalse(TicTacToeBoardInput.isCellClickable(state, 8, enabled = true))
    }

    @Test
    fun occupiedComputerTurnAndDisabledCellsAreNotClickable() {
        val initial = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(2L, Pack.EASY))
        assertTrue(TicTacToeBoardInput.isCellClickable(initial, 4, enabled = true))
        assertFalse(TicTacToeBoardInput.isCellClickable(initial, 4, enabled = false))

        val computerTurn = TicTacToeEngine.applyAction(initial, requireNotNull(TicTacToeBoardInput.tapCell(initial, 4)))
        assertNull(TicTacToeBoardInput.tapCell(computerTurn, 4))
        assertNull(TicTacToeBoardInput.tapCell(computerTurn, 0))
        assertFalse(TicTacToeBoardInput.isCellClickable(computerTurn, 4, enabled = true))
        assertFalse(TicTacToeBoardInput.isCellClickable(computerTurn, 0, enabled = true))

        val humanTurnAgain = TicTacToeEngine.applyAction(computerTurn, TicTacToePosition(0, 0))
        assertNull(TicTacToeBoardInput.tapCell(humanTurnAgain, 4))
        assertFalse(TicTacToeBoardInput.isCellClickable(humanTurnAgain, 4, enabled = true))
        assertTrue(TicTacToeBoardInput.isCellClickable(humanTurnAgain, 1, enabled = true))

        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeBoardInput.tapCell(initial, -1)
        }
    }

    @Test
    fun cellIndexAtMaps3x3And7x7BoundariesAndRejectsOutsideBoard() {
        assertEquals(0, TicTacToeBoardInput.cellIndexAt(0f, 0f, 300f, 300f, 3))
        assertEquals(0, TicTacToeBoardInput.cellIndexAt(99.99f, 99.99f, 300f, 300f, 3))
        assertEquals(1, TicTacToeBoardInput.cellIndexAt(100f, 0f, 300f, 300f, 3))
        assertEquals(3, TicTacToeBoardInput.cellIndexAt(0f, 100f, 300f, 300f, 3))
        assertEquals(8, TicTacToeBoardInput.cellIndexAt(200f, 200f, 300f, 300f, 3))
        assertEquals(8, TicTacToeBoardInput.cellIndexAt(299.99f, 299.99f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(-0.01f, 0f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(0f, -0.01f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(300f, 150f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(150f, 300f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(0f, 0f, 0f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(Float.NaN, 10f, 300f, 300f, 3))
        assertNull(TicTacToeBoardInput.cellIndexAt(10f, 10f, 300f, 300f, 0))

        assertEquals(0, TicTacToeBoardInput.cellIndexAt(0f, 0f, 350f, 350f, 7))
        assertEquals(0, TicTacToeBoardInput.cellIndexAt(49.99f, 49.99f, 350f, 350f, 7))
        assertEquals(1, TicTacToeBoardInput.cellIndexAt(50f, 0f, 350f, 350f, 7))
        assertEquals(7, TicTacToeBoardInput.cellIndexAt(0f, 50f, 350f, 350f, 7))
        assertEquals(48, TicTacToeBoardInput.cellIndexAt(300f, 300f, 350f, 350f, 7))
        assertEquals(48, TicTacToeBoardInput.cellIndexAt(349.99f, 349.99f, 350f, 350f, 7))
        assertNull(TicTacToeBoardInput.cellIndexAt(-0.01f, 25f, 350f, 350f, 7))
        assertNull(TicTacToeBoardInput.cellIndexAt(25f, -0.01f, 350f, 350f, 7))
        assertNull(TicTacToeBoardInput.cellIndexAt(350f, 25f, 350f, 350f, 7))
        assertNull(TicTacToeBoardInput.cellIndexAt(25f, 350f, 350f, 350f, 7))

        assertEquals(0, TicTacToeBoardInput.cellIndexAt(46.5f, 20f, 328f, 328f, 7))
        assertEquals(1, TicTacToeBoardInput.cellIndexAt(47.2f, 20f, 328f, 328f, 7))
        assertEquals(48, TicTacToeBoardInput.cellIndexAt(327.99f, 327.99f, 328f, 328f, 7))
        assertNull(TicTacToeBoardInput.cellIndexAt(328f, 20f, 328f, 328f, 7))
    }

    @Test
    fun tapAtDoesNotBleedIntoAdjacentEmptyCellsOnSmall7x7Cells() {
        var state = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(3L, Pack.HARD))
        assertEquals(7, state.match.boardSize)
        state = TicTacToeEngine.applyAction(state, TicTacToePosition(0, 0))
        val computerTurn = state
        assertNull(TicTacToeBoardInput.tapAt(computerTurn, 47.2f, 20f, 328f, 328f, enabled = true))

        state = TicTacToeEngine.applyAction(state, TicTacToePosition(1, 0))
        assertNull(TicTacToeBoardInput.tapAt(state, 46.5f, 20f, 328f, 328f, enabled = true))
        assertNull(TicTacToeBoardInput.tapAt(state, 46.5f, 70f, 328f, 328f, enabled = true))
        assertEquals(
            TicTacToePosition(0, 1),
            TicTacToeBoardInput.tapAt(state, 47.2f, 20f, 328f, 328f, enabled = true),
        )
        assertNull(TicTacToeBoardInput.tapAt(state, 47.2f, 20f, 328f, 328f, enabled = false))
        assertNull(TicTacToeBoardInput.tapAt(state, -1f, 20f, 328f, 328f, enabled = true))
        assertNull(TicTacToeBoardInput.tapAt(state, 328f, 20f, 328f, 328f, enabled = true))
    }
}
