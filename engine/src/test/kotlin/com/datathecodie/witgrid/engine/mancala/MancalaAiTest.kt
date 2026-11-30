package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MancalaAiTest {
    @Test
    fun evaluationIsFromTheRequestedSeatPerspective() {
        val state = MancalaEngine.initialState(MancalaMatch(seed = 8L, strength = Pack.HARD))

        assertEquals(
            -MancalaAi.evaluate(state, MatchPlayer(id = 0, isHuman = true)),
            MancalaAi.evaluate(state, MatchPlayer(id = 1, isHuman = false)),
        )
    }

    @Test
    fun extraTurnMovesAreOrderedAheadOfOrdinaryOpeningMoves() {
        val state = MancalaEngine.initialState(MancalaMatch(seed = 8L, strength = Pack.HARD))

        assertTrue(MancalaAi.movePriority(state, MancalaAction(2)) > MancalaAi.movePriority(state, MancalaAction(0)))
    }

    @Test
    fun searchSeedChangesWithPositionAndIsRepeatable() {
        val match = MancalaMatch(seed = 91L, strength = Pack.MEDIUM)
        val initial = MancalaEngine.initialState(match)
        val restored = MancalaState(match, initial.seeds, initial.sideToMove)
        val afterMove = MancalaEngine.applyAction(initial, MancalaAction(2))

        assertEquals(MancalaAi.searchSeed(initial), MancalaAi.searchSeed(restored))
        assertNotEquals(MancalaAi.searchSeed(initial), MancalaAi.searchSeed(afterMove))
    }

    @Test
    fun everyStrengthReturnsARepeatableLegalMoveAndHintMatchesExpert() {
        for (strength in Pack.entries) {
            val match = MancalaMatch(seed = 73L, strength = strength)
            val state = MancalaEngine.initialState(match)
            val legal = MancalaEngine.legalActions(state)

            val firstMove = MancalaEngine.computerAction(state, strength)
            val secondMove = MancalaEngine.computerAction(state, strength)
            assertTrue(firstMove != null && firstMove in legal)
            assertEquals(firstMove, secondMove)
            if (strength == Pack.EXPERT) assertEquals(firstMove, MancalaEngine.hintAction(state))
        }
    }

    @Test
    fun eachStrengthBeatsTheOneBelowInOneHundredHarnessMatches() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(
                engine = MancalaEngine,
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
