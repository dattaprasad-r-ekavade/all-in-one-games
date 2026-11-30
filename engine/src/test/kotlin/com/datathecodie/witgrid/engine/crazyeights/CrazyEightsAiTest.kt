package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class CrazyEightsAiTest {
    @Test
    fun everyPackChoosesARepeatableLegalActionAndExpertProvidesTheHint() {
        val match = CrazyEightsEngine.newMatch(seed = 824L, strength = Pack.EASY)
        val state = CrazyEightsEngine.initialState(match)
        val legalActions = CrazyEightsEngine.legalActions(state)

        for (pack in Pack.entries) {
            val first = requireNotNull(CrazyEightsEngine.computerAction(state, pack))
            val second = requireNotNull(CrazyEightsEngine.computerAction(state, pack))

            assertTrue(first in legalActions)
            assertEquals(first, second)
        }

        assertEquals(
            CrazyEightsEngine.computerAction(state, Pack.EXPERT),
            CrazyEightsEngine.hintAction(state),
        )
    }

    @Test
    fun determinisationPreservesVisibleCardsAndPileSizesAndReplaysBySeed() {
        val state = CrazyEightsEngine.initialState(
            CrazyEightsEngine.newMatch(seed = 97L, strength = Pack.MEDIUM),
        )
        val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
        val first = CrazyEightsAi.determinise(state, player, SplitMix64(441L))
        val second = CrazyEightsAi.determinise(state, player, SplitMix64(441L))
        val allIds = first.hands.flatten().map { it.id } + first.stock.map { it.id } + first.discard.map { it.id }

        assertEquals(first, second)
        assertEquals(state.hands[player.id], first.hands[player.id])
        assertEquals(state.discard, first.discard)
        assertEquals(state.hands.map { it.size }, first.hands.map { it.size })
        assertEquals(state.stock.size, first.stock.size)
        assertEquals(CrazyEightsRules.TOTAL_CARDS, allIds.size)
        assertEquals(CrazyEightsRules.TOTAL_CARDS, allIds.toSet().size)
    }

    @Test
    fun easyAndHardCompleteFourLegalMatches() {
        repeat(4) { gameIndex ->
            val strongerSeats = if (gameIndex % 2 == 0) setOf(0, 2) else setOf(1, 3)
            var state = CrazyEightsEngine.initialState(
                CrazyEightsEngine.newMatch(seed = 31_700L + gameIndex, strength = Pack.EASY),
            )
            var moves = 0
            while (CrazyEightsEngine.sideToMove(state) != null && moves < MOVE_LIMIT) {
                val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
                val strength = if (player.id in strongerSeats) Pack.HARD else Pack.EASY
                val action = requireNotNull(CrazyEightsEngine.computerAction(state, strength))
                assertTrue(action in CrazyEightsEngine.legalActions(state))
                state = CrazyEightsEngine.applyAction(state, action)
                moves++
            }
            assertTrue(moves < MOVE_LIMIT, "game $gameIndex did not end")
            assertTrue(CrazyEightsEngine.outcome(state) != MatchOutcome.ONGOING)
        }
    }

    @Test
    fun strengthHarnessComparesAdjacentPacksInOneHundredBalancedMatches() {
        assumeTrue(System.getenv("WITGRID_CRAZYEIGHTS_AI_HARNESS") == "1")
        for (index in 1 until Pack.entries.size) {
            val stronger = Pack.entries[index]
            val weaker = Pack.entries[index - 1]
            val result = runBalancedHarness(stronger, weaker, seed = 31_700L + index)
            val line = "${stronger.name} vs ${weaker.name}: " +
                "strong wins ${result.strongWins}/100, weak wins ${result.weakWins}/100, " +
                "draws ${result.draws}/100"
            println(line)

            assertEquals(100, result.strongWins + result.weakWins + result.draws)
            assertTrue(result.strongWins > 60) { line }
        }
    }
}

private data class HarnessResult(
    val strongWins: Int,
    val weakWins: Int,
    val draws: Int,
)

private fun runBalancedHarness(stronger: Pack, weaker: Pack, seed: Long): HarnessResult {
    var strongWins = 0
    var weakWins = 0
    var draws = 0

    repeat(HARNESS_GAMES) { gameIndex ->
        val strongerSeats = if (gameIndex % 2 == 0) setOf(0, 2) else setOf(1, 3)
        val match = CrazyEightsEngine.newMatch(seed = seed + gameIndex, strength = stronger)
        var state = CrazyEightsEngine.initialState(match)
        var moves = 0

        while (CrazyEightsEngine.sideToMove(state) != null && moves < MOVE_LIMIT) {
            val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
            val strength = if (player.id in strongerSeats) stronger else weaker
            val action = requireNotNull(CrazyEightsEngine.computerAction(state, strength))
            state = CrazyEightsEngine.applyAction(state, action)
            moves++
        }

        val winner = state.winner
        if (winner == null) {
            draws++
        } else if (winner in strongerSeats) {
            strongWins++
        } else {
            weakWins++
        }
    }

    return HarnessResult(
        strongWins = strongWins,
        weakWins = weakWins,
        draws = draws,
    )
}

private const val HARNESS_GAMES = 100
private const val MOVE_LIMIT = 300
