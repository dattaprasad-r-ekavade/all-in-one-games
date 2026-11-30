package com.datathecodie.witgrid.games.tictactoe

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TicTacToeBoardInputTest {
    @Test
    fun fixtureCanBePlayedThroughBoardTapsToAWin() {
        var state = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(1L, Pack.EASY))
        val fixture = listOf(0, 3, 1, 4, 2)
        fixture.forEach { cell ->
            val action = requireNotNull(TicTacToeBoardInput.tapCell(state, cell))
            state = TicTacToeEngine.applyAction(state, action)
        }

        assertEquals(MatchOutcome.WIN, TicTacToeEngine.outcome(state))
        assertNull(TicTacToeBoardInput.tapCell(state, 8))
    }

    @Test
    fun occupiedAndOutOfRangeCellsAreHandled() {
        val initial = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(2L, Pack.EASY))
        val afterMove = TicTacToeEngine.applyAction(initial, requireNotNull(TicTacToeBoardInput.tapCell(initial, 4)))

        assertNull(TicTacToeBoardInput.tapCell(afterMove, 4))
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeBoardInput.tapCell(initial, -1)
        }
    }
}
