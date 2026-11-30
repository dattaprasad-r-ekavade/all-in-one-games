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
}
