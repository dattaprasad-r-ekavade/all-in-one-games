package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesAiTest {
    @Test
    fun everyStrengthReturnsARepeatableLegalMove() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(914L, Pack.EASY))
        val legal = DominoesEngine.legalActions(state)

        for (strength in Pack.entries) {
            val first = DominoesEngine.computerAction(state, strength)
            val second = DominoesEngine.computerAction(state, strength)

            assertEquals(first, second)
            assertTrue(first != null && first in legal)
        }
    }

    @Test
    fun humanHintUsesTheExpertMove() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(271L, Pack.EASY)).copy(turn = 0)
        DominoesRules.validate(state)

        assertEquals(
            DominoesEngine.computerAction(state, Pack.EXPERT),
            DominoesEngine.hintAction(state),
        )
    }

    @Test
    fun determinisationKeepsTheViewersHandAndSamplesTheUnseenTiles() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(518L, Pack.MEDIUM))

        for (viewerSeat in state.hands.indices) {
            val sampled = DominoesAi.determinise(
                state,
                DominoesEngine.players(state.match)[viewerSeat],
                SplitMix64(700L + viewerSeat),
            )

            assertEquals(state.hands[viewerSeat], sampled.hands[viewerSeat])
            assertEquals(state.chain, sampled.chain)
            assertEquals(state.hands[1 - viewerSeat].size, sampled.hands[1 - viewerSeat].size)
            assertEquals(state.boneyard.size, sampled.boneyard.size)
            assertEquals(DominoesRules.fullSet.toSet(), allTiles(sampled).toSet())
            assertEquals(DominoesRules.fullSet.size, allTiles(sampled).size)
        }
    }

    @Test
    fun eachStrengthBeatsThePreviousStrengthInOneHundredHarnessGames() {
        var slowestExpertMoveNanos = 0L
        val measuredEngine = object : MatchEngine<DominoesMatch, DominoesState, DominoesAction> by DominoesEngine {
            override fun computerAction(state: DominoesState, strength: Pack): DominoesAction? {
                val startedAt = System.nanoTime()
                val action = DominoesEngine.computerAction(state, strength)
                if (strength == Pack.EXPERT) {
                    slowestExpertMoveNanos = maxOf(slowestExpertMoveNanos, System.nanoTime() - startedAt)
                }
                return action
            }
        }

        for ((index, pair) in Pack.entries.zipWithNext().withIndex()) {
            val (weaker, stronger) = pair
            val report = mutableListOf<String>()
            val result = compareStrengths(
                measuredEngine,
                first = stronger,
                second = weaker,
                games = 100,
                seed = HARNESS_SEED + index.toLong(),
                printLine = report::add,
            )

            assertEquals(100, result.firstWins + result.secondWins + result.draws)
            println(report.single())
            assertTrue(result.firstWins > 60) { report.single() }
        }

        println("Dominoes slowest Expert move: ${slowestExpertMoveNanos / NANOS_PER_MILLISECOND} ms")
        assertTrue(slowestExpertMoveNanos < NANOSECONDS_PER_SECOND) {
            "Slowest Expert move was ${slowestExpertMoveNanos / NANOS_PER_MILLISECOND} ms"
        }
    }

    private fun allTiles(state: DominoesState): List<DominoTile> =
        state.hands.flatten() + state.chain.map(DominoPlacement::tile) + state.boneyard

    private companion object {
        const val HARNESS_SEED = 61L
        const val NANOS_PER_MILLISECOND = 1_000_000L
        const val NANOSECONDS_PER_SECOND = 1_000_000_000L
    }
}
