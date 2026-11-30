package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DeterminisedMonteCarloTest {
    @Test
    fun samplesUnknownStonesAndDiceWithARepeatableStreamAndExactNodeLimit() {
        val pile = NimPile(0, Pack.HARD, 3)
        val initial = NimMatch.initialState(pile).copy(turn = NimMatch.players(pile).last())
        val trace = mutableListOf<Pair<Int, Int>>()
        var nodes = 0
        val search = DeterminisedMonteCarlo(
            NimMatch,
            determinise = { state, player, rng ->
                assertEquals(initial, state)
                assertEquals(initial.turn, player)
                val hidden = rng.nextInt(2)
                trace += hidden to 0
                state.copy(remaining = 2 + hidden)
            },
            terminalOutcome = NimMatch::outcomeFor,
            stepCap = { _, _ -> 50 },
            estimate = { _, _ -> 0 },
            applyAction = { state, action, rng ->
                nodes++
                val next = NimMatch.applyAction(state, action)
                // If two visible stones are taken, a die can remove the hidden third stone.
                if (state.remaining == 3 && action == 2) {
                    val roll = 1 + rng.nextInt(4)
                    trace += 1 to roll
                    if (roll > 1) next.copy(remaining = 0) else next
                } else {
                    next
                }
            },
        )

        val strength = AiStrength(nodeBudget = 400, weakerMovePercent = 0, playoutStepBudget = 400)
        assertEquals(2, search.chooseAction(initial, strength, 42))
        assertEquals(400, nodes)
        assertTrue(trace.contains(0 to 0) && trace.contains(1 to 0))
        assertTrue(trace.any { (_, roll) -> roll > 1 })
        val expectedTrace = trace.toList()
        trace.clear()
        nodes = 0
        assertEquals(2, search.chooseAction(initial, strength, 42))
        assertEquals(expectedTrace, trace)
        assertEquals(400, nodes)
    }

    @Test
    fun unfinishedBudgetShareIsScoredAndTheNextRootActionGetsItsVisit() {
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 2))
        val visited = mutableListOf<Int>()
        var estimates = 0
        val search = DeterminisedMonteCarlo(
            NimMatch,
            determinise = { state, _, _ -> state },
            terminalOutcome = NimMatch::outcomeFor,
            stepCap = { _, _ -> 10 },
            estimate = { _, _ ->
                estimates++
                -100
            },
            applyAction = { state, action, _ ->
                visited += action
                if (action == 1) state else NimMatch.applyAction(state, action)
            },
        )
        assertEquals(2, search.chooseAction(initial, AiStrength(2, 0, playoutStepBudget = 2), 0))
        assertEquals(listOf(1, 2), visited.sorted())
        assertEquals(1, estimates)
        visited.clear()
        assertEquals(2, search.chooseAction(initial, AiStrength(1, 0, playoutStepBudget = 1), 0))
        assertEquals(listOf(2), visited)
    }

    @Test
    fun playoutStepCapScoresEveryRootActionWithACommonDeterminisationPerRound() {
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 2))
        var determinizations = 0
        val sampledSeeds = mutableListOf<Long>()
        var estimates = 0
        val search = DeterminisedMonteCarlo(
            NimMatch,
            determinise = { state, _, _ ->
                determinizations++
                state.copy(pile = state.pile.copy(seed = determinizations.toLong()))
            },
            terminalOutcome = NimMatch::outcomeFor,
            stepCap = { _, _ -> 3 },
            estimate = { _, _ ->
                estimates++
                0
            },
            applyAction = { state, _, _ ->
                sampledSeeds += state.pile.seed
                state
            },
        )

        assertEquals(1, search.chooseAction(initial, AiStrength(12, 0, playoutStepBudget = 12), 0))
        assertEquals(2, determinizations)
        assertEquals(12, sampledSeeds.size)
        assertTrue(sampledSeeds.chunked(6).all { round -> round.distinct().size == 1 })
        assertEquals(4, estimates)
    }

    @Test
    fun selectsLowerMeanWhenWeakeningAndHandlesFinishedOrForcedPositions() {
        val search = DeterminisedMonteCarlo(
            NimMatch,
            determinise = { state, _, _ -> state },
            terminalOutcome = NimMatch::outcomeFor,
            stepCap = { _, _ -> 10 },
            estimate = { _, _ -> 0 },
        )
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 2))
        assertEquals(2, search.chooseAction(initial, AiStrength(8, 0, playoutStepBudget = 8), 0))
        assertEquals(1, search.chooseAction(initial, AiStrength(8, 100, playoutStepBudget = 8), 0))
        assertEquals(1, search.chooseAction(NimMatch.applyAction(initial, 1), AiStrength(1, 0), 0))
        assertNull(search.chooseAction(NimMatch.applyAction(initial, 2), AiStrength(1, 0), 0))
    }
}
