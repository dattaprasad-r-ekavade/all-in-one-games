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
    fun hintFindsTheHumanImmediateWinAndAppliesIt() {
        val match = TicTacToeEngine.newMatch(42L, Pack.EASY)
        val state = TicTacToeState(
            match = match,
            board = listOf(
                TicTacToeMark.X, TicTacToeMark.X, null,
                TicTacToeMark.O, TicTacToeMark.O, null,
                null, null, null,
            ),
            turn = 0,
        )

        val hint = TicTacToeEngine.hintAction(state)
        assertEquals(TicTacToePosition(0, 2), hint)
        assertEquals(MatchOutcome.WIN, TicTacToeEngine.outcome(
            TicTacToeEngine.applyAction(state, checkNotNull(hint)),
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
    fun lowerStrengthsWinMoreThanSixtyOfOneHundredGamesAndExpertWinsMoreThanHard() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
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
            // Good 7x7 play often ends in a draw, so the owner set a separate Expert rule (30 Nov 2026).
            // TicTacToeSpecComputerTest proves that Expert never loses on 3x3.
            if (stronger == Pack.EXPERT) {
                assertTrue(result.firstWins > result.secondWins) { report.single() }
            } else {
                assertTrue(result.firstWins > 60) { report.single() }
            }
        }
    }
}
