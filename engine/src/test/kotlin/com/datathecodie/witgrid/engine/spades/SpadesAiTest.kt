package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesAiTest {
    @Test
    fun determinizationsKeepKnownCardsAndShuffleOnlyUnseenHands() {
        val state = stateDuringSecondTrick()
        val player = MatchPlayer(state.turn, isHuman = state.turn == SpadesRules.HUMAN_SEAT)
        val sampled = SpadesAi.determinise(state, player, SplitMix64(81L))
        val repeated = SpadesAi.determinise(state, player, SplitMix64(81L))

        assertEquals(sampled, repeated)
        assertEquals(state.hands[player.id], sampled.hands[player.id])
        assertEquals(state.currentTrick, sampled.currentTrick)
        assertEquals(state.hands.map { it.size }, sampled.hands.map { it.size })

        val sampledCards = sampled.hands.flatten() + sampled.currentTrick.map { it.card }
        assertEquals(sampledCards.size, sampledCards.map { it.suit to it.rank }.toSet().size)
        assertEquals(
            Deck.STANDARD_SIZE,
            sampledCards.size + state.completedTricks * SpadesRules.SEAT_COUNT,
        )
        assertTrue(sampled.hands.flatten().all { it.faceUp })
    }

    @Test
    fun everyPackProducesARepeatableLegalMoveFromTheMatchState() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(63L, Pack.EASY))

        for (pack in Pack.entries) {
            val first = SpadesEngine.computerAction(state, pack)
            val second = SpadesEngine.computerAction(state, pack)
            assertTrue(first != null && first in SpadesEngine.legalActions(state))
            assertEquals(first, second)
        }
    }

    @Test
    fun biddingUsesTheHandEstimateAndAceHasHighCardValue() {
        val hand = listOf(Card(1, Suit.HEARTS, true))
        assertEquals(9, SpadesAi.handStrength(hand))
        assertEquals(2, SpadesAi.estimatedBid(hand))

        val state = SpadesEngine.initialState(SpadesEngine.newMatch(63L, Pack.EXPERT))
        val firstBid = SpadesEngine.computerAction(state, Pack.EXPERT)
        val repeatedBid = SpadesEngine.computerAction(state, Pack.EXPERT)
        assertEquals(firstBid, repeatedBid)
        assertTrue(firstBid is SpadesAction.Bid)
        assertEquals(SpadesAi.estimatedBid(state.hands[state.turn]), (firstBid as SpadesAction.Bid).tricks)
    }

    @Test
    fun aiSeedUsesTheMatchSeedAndActionCount() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(9182L, Pack.MEDIUM))
        val afterBid = SpadesEngine.applyAction(state, SpadesAction.Bid(3))

        assertEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(state))
        assertNotEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(afterBid))
        assertNotEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(state.copy(match = state.match.copy(seed = 9183L))))
    }

    @Test
    fun terminalOutcomeUsesTheActingSeatTeam() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(12L, Pack.EASY))
        val teamZeroWin = state.copy(completedTricks = SpadesRules.TRICKS_PER_HAND, teamScores = listOf(40, 20))
        val teamOneWin = teamZeroWin.copy(teamScores = listOf(20, 40))
        val draw = teamZeroWin.copy(teamScores = listOf(40, 40))

        assertEquals(MatchOutcome.WIN, SpadesAi.outcomeFor(teamZeroWin, MatchPlayer(2, false)))
        assertEquals(MatchOutcome.LOSS, SpadesAi.outcomeFor(teamZeroWin, MatchPlayer(3, false)))
        assertEquals(MatchOutcome.WIN, SpadesAi.outcomeFor(teamOneWin, MatchPlayer(1, false)))
        assertEquals(MatchOutcome.DRAW, SpadesAi.outcomeFor(draw, MatchPlayer(0, true)))
    }

    private fun stateDuringSecondTrick(): SpadesState {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(211L, Pack.MEDIUM))
        repeat(SpadesRules.SEAT_COUNT) {
            state = SpadesEngine.applyAction(state, SpadesAction.Bid(2))
        }
        repeat(SpadesRules.SEAT_COUNT + 1) {
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
        }
        return state
    }
}
