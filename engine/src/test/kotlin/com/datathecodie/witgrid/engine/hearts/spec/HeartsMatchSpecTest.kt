package com.datathecodie.witgrid.engine.hearts.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Match end, computer play, hints, determinism and codec for Hearts (plan 17.4). */
class HeartsMatchSpecTest {
    @Test
    fun wholeRoundsFollowTheRulesAndScoreTheTwentySixPoints() {
        for (seed in listOf(41L, 42L)) {
            val start = HeartsEngine.initialState(HeartsEngine.newMatch(seed, Pack.EASY))
            val end = specPlayRound(start) { state, _ -> specComputer(state, Pack.EASY) }

            assertEquals(HeartsPhase.PASSING, end.phase)
            assertEquals(1, end.round)
            // Standard Hearts: 13 hearts plus the queen of spades is 26. The plan does not
            // mention shooting the moon, so 78 (shooter scores 0, others 26) is also accepted.
            val total = end.scores.sum()
            assertTrue(total == 26 || total == 78, "Round points were $total")
        }
    }

    @Test
    fun computerSeatsNeverPlayIllegalCards() {
        val seatsThatActed = mutableSetOf<Int>()
        for (seed in listOf(61L, 62L)) {
            val start = HeartsEngine.initialState(HeartsEngine.newMatch(seed, Pack.MEDIUM))
            specPlayRound(start) { state, seat ->
                seatsThatActed.add(seat)
                if (seat == 0) HeartsEngine.legalActions(state).first() else specComputer(state, Pack.MEDIUM)
            }
        }
        assertEquals(setOf(0, 1, 2, 3), seatsThatActed)
    }

    @Test
    fun hintIsALegalActionOnTheHumanTurnAndNullOtherwise() {
        val opening = specState()
        assertEquals(HeartsAction.Play(specCard("2C")), HeartsEngine.hintAction(opening))

        val (playing, _) = specPassThrough(0)
        val hint = HeartsEngine.hintAction(playing)
        if (HeartsEngine.sideToMove(playing)?.isHuman == true) {
            assertTrue(hint != null && HeartsEngine.legalActions(playing).contains(hint))
        } else {
            assertNull(hint)
        }
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        val opening = specState()
        val first = HeartsEngine.computerAction(opening, Pack.MEDIUM)
        assertNotNull(first)
        assertEquals(first, HeartsEngine.computerAction(specState(), Pack.MEDIUM))

        val seeded = HeartsEngine.initialState(HeartsEngine.newMatch(91L, Pack.MEDIUM))
        val sameSeed = HeartsEngine.initialState(HeartsEngine.newMatch(91L, Pack.MEDIUM))
        assertEquals(
            HeartsEngine.computerAction(seeded, Pack.MEDIUM),
            HeartsEngine.computerAction(sameSeed, Pack.MEDIUM),
        )
    }

    @Test
    fun outcomeUsesTheLowestScoreFromTheHumanView() {
        assertEquals(MatchOutcome.WIN, HeartsEngine.outcome(completed(listOf(20, 35, 45, 51))))
        assertEquals(MatchOutcome.LOSS, HeartsEngine.outcome(completed(listOf(40, 20, 35, 51))))
        assertEquals(MatchOutcome.LOSS, HeartsEngine.outcome(completed(listOf(90, 80, 80, 114))))
        assertEquals(MatchOutcome.DRAW, HeartsEngine.outcome(completed(listOf(20, 20, 35, 51))))
    }

    @Test
    fun shootingTheMoonGivesZeroToShooterAndTwentySixToEveryOtherSeat() {
        val state = specState(
            phase = HeartsPhase.PLAYING,
            hands = listOf(
                listOf(specCard("AC")),
                listOf(specCard("2C")),
                listOf(specCard("3C")),
                listOf(specCard("AH")),
            ),
            scores = listOf(35, 10, 20, 5),
            round = 0,
            tricksPlayed = 12,
            heartsBroken = true,
        ).copy(roundStartScores = listOf(10, 10, 20, 5))

        var current = state
        repeat(4) { current = HeartsEngine.applyAction(current, HeartsEngine.legalActions(current).first()) }

        assertEquals(1, current.round)
        assertEquals(listOf(10, 36, 46, 31), current.scores)
    }

    @Test
    fun simulatedMatchEndsOnceAScoreReachesOneHundred() {
        var state = HeartsEngine.initialState(HeartsEngine.newMatch(51L, Pack.EASY))
        var rounds = 0
        while (state.phase != HeartsPhase.COMPLETE) {
            check(rounds++ < MATCH_ROUND_LIMIT) { "Match did not end within $MATCH_ROUND_LIMIT rounds" }
            state = specPlayRound(state) { current, _ -> specComputer(current, Pack.EASY) }
            if (state.phase != HeartsPhase.COMPLETE) {
                assertTrue(state.scores.maxOrNull()!! < 100, "The match continued after a score reached 100")
            }
        }

        assertTrue(state.scores.maxOrNull()!! >= 100, "The match ended before any score reached 100")
        assertEquals(expectedHumanOutcome(state.scores), HeartsEngine.outcome(state))
        assertTrue(HeartsEngine.legalActions(state).isEmpty())
    }

    @Test
    fun endedMatchHasNoLegalActionsOrComputerMove() {
        val ended = completed(listOf(20, 35, 45, 51))

        assertTrue(HeartsEngine.legalActions(ended).isEmpty())
        assertNull(HeartsEngine.sideToMove(ended))
        assertNull(HeartsEngine.computerAction(ended, Pack.EASY))
        assertNull(HeartsEngine.hintAction(ended))
    }

    @Test
    fun codecRoundTripKeepsEveryHiddenHandAndPassSelections() {
        val start = specState(phase = HeartsPhase.PASSING)
        val pass = specComputer(start, Pack.EASY) as HeartsAction.Pass
        val afterPass = HeartsEngine.applyAction(start, pass)
        assertEquals(pass.cards, afterPass.passSelections[start.turn])
        assertEquals(afterPass, HeartsEngine.applyAction(start, HeartsAction.Pass(pass.cards.reversed())))
        assertRoundTrip(afterPass)

        val (playing, _) = specPassThrough(0)
        assertRoundTrip(playing)

        var midTrick = playing
        repeat(2) { midTrick = HeartsEngine.applyAction(midTrick, HeartsEngine.legalActions(midTrick).first()) }
        assertRoundTrip(midTrick)

        val bytes = HeartsEngine.encodeState(midTrick)
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.decodeState(bytes.copyOf(bytes.size - 1))
        }
    }

    private fun assertRoundTrip(state: HeartsState) {
        val decoded = HeartsEngine.decodeState(HeartsEngine.encodeState(state))
        assertEquals(state, decoded)
        assertEquals(state.hands, decoded.hands, "Hidden hands must survive the codec")
        assertEquals(state.passSelections, decoded.passSelections)
        assertEquals(state.trick, decoded.trick)
    }

    private fun completed(scores: List<Int>): HeartsState = specState(
        phase = HeartsPhase.COMPLETE,
        hands = List(4) { emptyList() },
        scores = scores,
        round = 4,
    )

    private fun expectedHumanOutcome(scores: List<Int>): MatchOutcome {
        val lowest = scores.minOrNull() ?: error("Scores are missing")
        return when {
            scores[0] > lowest -> MatchOutcome.LOSS
            scores.count { it == lowest } > 1 -> MatchOutcome.DRAW
            else -> MatchOutcome.WIN
        }
    }
}
