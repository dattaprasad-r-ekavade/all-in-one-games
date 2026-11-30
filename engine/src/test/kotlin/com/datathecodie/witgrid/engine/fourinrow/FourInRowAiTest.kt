package com.datathecodie.witgrid.engine.fourinrow

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FourInRowAiTest {
    @Test
    fun expertTakesAWinAndBlocksTheHumanThreat() {
        val winningPosition = stateAfter(listOf(6, 0, 6, 1, 5, 2, 4))
        assertEquals(FourInRowAction.Drop(3), FourInRowEngine.computerAction(winningPosition, Pack.EXPERT))

        val blockingPosition = stateAfter(listOf(3, 6, 2, 6, 1, 5, 4))
        assertEquals(FourInRowAction.Drop(0), FourInRowEngine.computerAction(blockingPosition, Pack.EXPERT))
    }

    @Test
    fun hintIsAnExpertMoveOnlyOnTheHumanTurn() {
        val humanTurn = FourInRowEngine.initialState(FourInRowMatch(819L, Pack.EASY))
        val computerTurn = FourInRowEngine.applyAction(humanTurn, FourInRowAction.Drop(3))

        assertTrue(FourInRowEngine.hintAction(humanTurn) in FourInRowEngine.legalActions(humanTurn))
        assertNull(FourInRowEngine.hintAction(computerTurn))
    }

    @Test
    fun everyStrengthBeatsTheStrengthBelowInOneHundredHarnessGames() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val results = compareStrengths(
                engine = FourInRowEngine,
                first = stronger,
                second = weaker,
                games = 100,
                seed = 4_100L + stronger.ordinal,
            )

            assertEquals(100, results.firstWins + results.secondWins + results.draws)
            assertTrue(results.firstWins > 60) {
                "$stronger must win more than 60 of 100 games against $weaker; got $results"
            }
        }
    }

    @Test
    fun searchDoesNotChangeTheMatchRulesOrTerminalOutcome() {
        val state = stateAfter(listOf(0, 6, 1, 6, 2, 5, 3))
        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(state))
        assertNull(FourInRowEngine.computerAction(state, Pack.EXPERT))
    }

    private fun stateAfter(columns: List<Int>): FourInRowState {
        var state = FourInRowEngine.initialState(FourInRowMatch(7L, Pack.MEDIUM))
        columns.forEach { column ->
            state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column))
        }
        return state
    }
}
