package com.datathecodie.witgrid.engine.tictactoe

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TicTacToeAiTest {
    @Test
    fun expertTakesAnImmediateWinAndHintsUseTheExpertMove() {
        val match = TicTacToeEngine.newMatch(42L, Pack.EASY)
        val state = TicTacToeState(
            match = match,
            board = listOf(
                TicTacToeMark.O, TicTacToeMark.O, null,
                TicTacToeMark.X, TicTacToeMark.X, null,
                TicTacToeMark.X, null, null,
            ),
            turn = 1,
        )

        val action = TicTacToeEngine.computerAction(state, Pack.EXPERT)
        assertEquals(TicTacToePosition(0, 2), action)
        assertEquals(action, TicTacToeEngine.hintAction(state))
        assertEquals(MatchOutcome.LOSS, TicTacToeEngine.outcome(
            TicTacToeEngine.applyAction(state, checkNotNull(action)),
        ))
    }

    @Test
    fun computerMovesAreLegalAndReproducibleAndSeedsIncludePosition() {
        val match = TicTacToeEngine.newMatch(9L, Pack.HARD)
        val start = TicTacToeEngine.initialState(match)
        val afterMove = TicTacToeEngine.applyAction(start, TicTacToePosition(3, 3))
        val first = checkNotNull(TicTacToeEngine.computerAction(afterMove, Pack.MEDIUM))

        assertTrue(first in TicTacToeEngine.legalActions(afterMove))
        assertEquals(first, TicTacToeEngine.computerAction(afterMove, Pack.MEDIUM))
        assertTrue(TicTacToeAi.seed(start) != TicTacToeAi.seed(afterMove))
        val hint = checkNotNull(TicTacToeEngine.hintAction(start))
        assertTrue(hint in TicTacToeEngine.legalActions(start))
        assertNull(TicTacToeEngine.hintAction(afterMove))
    }

    @Test
    fun eachStrengthWinsMoreThanSixtyOfOneHundredGamesAgainstThePreviousStrength() {
        for ((weaker, stronger) in Pack.values().zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(
                engine = TicTacToeEngine,
                first = stronger,
                second = weaker,
                games = 100,
                seed = 42L,
                printLine = report::add,
            )

            assertEquals(100, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > 60) { report.single() }
        }
    }
}
