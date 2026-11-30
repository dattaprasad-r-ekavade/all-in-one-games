package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AiMatchHarnessTest {
    @Test
    fun eachStrengthWinsMoreThanSixtyOfOneHundredGamesAgainstThePreviousStrength() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(NimMatch, stronger, weaker, games = 100, seed = 42, printLine = report::add)
            assertEquals(100, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > 60) { report.single() }
            val expected = "${stronger.name} vs ${weaker.name} (100 games) — " +
                "first wins ${result.firstWins} (${result.firstWins}.0%), " +
                "second wins ${result.secondWins} (${result.secondWins}.0%), draws 0 (0.0%)"
            assertEquals(expected, report.single())
        }
    }

    @Test
    fun replaysEachSeedWithSwappedSeatsAndSupportsAnOddGameCount() {
        val setups = mutableListOf<NimPile>()
        val openingStrengths = mutableListOf<Pack>()
        val tracked = object : MatchEngine<NimPile, NimPosition, Int> by NimMatch {
            override fun initialState(match: NimPile): NimPosition {
                setups += match
                return NimMatch.initialState(match)
            }

            override fun computerAction(state: NimPosition, strength: Pack): Int? {
                if (state.remaining == state.pile.stones) openingStrengths += strength
                return NimMatch.computerAction(state, strength)
            }
        }
        val report = mutableListOf<String>()
        val result = compareStrengths(tracked, Pack.HARD, Pack.EASY, 3, 42, moveLimit = 1, printLine = report::add)
        assertEquals(setups[0], setups[1])
        assertTrue(setups[0].seed != setups[2].seed)
        assertEquals(listOf(Pack.HARD, Pack.EASY, Pack.HARD), openingStrengths)
        assertEquals(3, result.firstWins + result.secondWins + result.draws)
        assertTrue(result.draws >= 1)
        assertTrue(report.single().contains("draws ${result.draws} ("))
    }

    @Test
    fun presetsIncreaseBudgetAndReduceWeakeningAndRejectInvalidSettings() {
        val strengths = Pack.entries.map(AiStrength::forPack)
        for ((weaker, stronger) in strengths.zipWithNext()) {
            assertTrue(stronger.nodeBudget > weaker.nodeBudget)
            assertTrue(stronger.playoutStepBudget > weaker.playoutStepBudget)
            assertTrue(stronger.weakerMovePercent < weaker.weakerMovePercent)
        }
        assertEquals(0, strengths.last().weakerMovePercent)
        assertThrows(IllegalArgumentException::class.java) { AiStrength(0, 0) }
        assertThrows(IllegalArgumentException::class.java) { AiStrength(1, 101) }
        assertThrows(IllegalArgumentException::class.java) { AiStrength(1, 0, playoutStepBudget = 0) }
    }

    @Test
    fun weakerChoiceStaysWithinTheNextTwoRankedCandidates() {
        val selected = selectScoredAction(
            candidates = listOf(0, 1, 2, 3),
            scores = compareBy { it },
            strength = AiStrength(nodeBudget = 1, weakerMovePercent = 100),
            rng = SplitMix64(0),
        )

        assertTrue(selected == 1 || selected == 2)
    }

    @Test
    fun eachMonteCarloStrengthBeatsThePreviousStrengthOnHiddenTargets() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(
                HiddenCardGame,
                stronger,
                weaker,
                games = 100,
                seed = 42,
                printLine = report::add,
            )

            assertEquals(100, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > 60) { report.single() }
        }
    }

    @Test
    fun hiddenTargetMatchStateRoundTrips() {
        val match = HiddenCardGame.newMatch(seed = 42, strength = Pack.HARD)
        val initial = HiddenCardGame.initialState(match)
        val afterTwoGuesses = HiddenCardGame.applyAction(
            HiddenCardGame.applyAction(initial, 0),
            1,
        )

        assertEquals(afterTwoGuesses, HiddenCardGame.decodeState(HiddenCardGame.encodeState(afterTwoGuesses)))
    }
}
