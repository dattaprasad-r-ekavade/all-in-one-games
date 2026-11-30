package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesEngineTest {
    @Test
    fun seededDealHasFourCompleteHandsAndRoundTrips() {
        val match = SpadesEngine.newMatch(41L, Pack.HARD)
        assertEquals(match, SpadesEngine.newMatch(41L, Pack.HARD))
        assertNotEquals(SpadesEngine.initialState(match).hands, SpadesEngine.initialState(match.copy(seed = 42L)).hands)
        val state = SpadesEngine.initialState(match)
        assertEquals(4, SpadesEngine.players(match).size)
        assertEquals(13, state.hands.size)
        assertTrue(state.hands.all { it.size == 13 })
        assertEquals(Deck.standard().map { it.suit to it.rank }.toSet(), state.hands.flatten().map { it.suit to it.rank }.toSet())
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(state))
        assertEquals(0, SpadesEngine.sideToMove(state)?.id)
        assertTrue(requireNotNull(SpadesEngine.hintAction(state)) in SpadesEngine.legalActions(state))
        assertFalse(SpadesRules.isSpadesBroken(state))
        assertTrue(SpadesRules.isSpadesBroken(state.copy(spadesBroken = true)))

        val restored = SpadesEngine.decodeState(SpadesEngine.encodeState(state))
        assertEquals(state, restored)
        assertEquals(SpadesEngine.encodeState(state).toList(), SpadesEngine.encodeState(restored).toList())
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun biddingOpeningLeadAndFollowingSuitAreEnforced() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(7L, Pack.EASY))
        repeat(4) {
            assertEquals((0..13).toList(), SpadesEngine.legalActions(state).map { (it as SpadesAction.Bid).tricks })
            state = SpadesEngine.applyAction(state, SpadesAction.Bid(2))
        }
        assertTrue(state.bids.all { it == 2 })
        assertEquals(state.leader, state.turn)
        assertNull(SpadesEngine.hintAction(state))
        val opening = SpadesEngine.legalActions(state).single() as SpadesAction.Play
        assertEquals(Card(2, Suit.CLUBS, true), opening.card)
        state = SpadesEngine.applyAction(state, opening)
        repeat(3) {
            val action = SpadesEngine.legalActions(state).first()
            state = SpadesEngine.applyAction(state, action)
        }
        assertEquals(1, state.completedTricks)
        assertEquals(1, state.tricksWon.sum())
        assertEquals(state.leader, state.turn)
        assertTrue(state.currentTrick.isEmpty())

        val led = SpadesEngine.legalActions(state).first() as SpadesAction.Play
        state = SpadesEngine.applyAction(state, led)
        val nextActions = SpadesEngine.legalActions(state).filterIsInstance<SpadesAction.Play>()
        val matchingSuit = state.hands[state.turn].filter { it.suit == led.card.suit }
        if (matchingSuit.isNotEmpty()) assertTrue(nextActions.all { it.card.suit == led.card.suit })
        else assertEquals(state.hands[state.turn].toSet(), nextActions.map { it.card }.toSet())
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.applyAction(state, SpadesAction.Bid(3))
        }
    }

    @Test
    fun trickWinnerAndContractScoringUsePartnerships() {
        val trick = listOf(
            SpadesPlay(0, Card(13, Suit.HEARTS, true)),
            SpadesPlay(1, Card(2, Suit.SPADES, true)),
            SpadesPlay(2, Card(1, Suit.HEARTS, true)),
            SpadesPlay(3, Card(12, Suit.HEARTS, true)),
        )
        assertEquals(1, SpadesRules.trickWinner(trick))
        assertEquals(listOf(32, 71), SpadesRules.scoreHand(listOf(2, 4, 1, 3), listOf(3, 6, 2, 2)))
        assertEquals(listOf(-30, 76), SpadesRules.scoreHand(listOf(2, 4, 1, 3), listOf(1, 8, 1, 5)))
        assertEquals(listOf(200, 20), SpadesRules.scoreHand(listOf(0, 1, 0, 1), listOf(0, 0, 0, 2)))
        assertThrows(IllegalArgumentException::class.java) { SpadesRules.trickWinner(trick.take(3)) }
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(3L, Pack.MEDIUM))
        assertTrue(requireNotNull(SpadesEngine.computerAction(state, Pack.MEDIUM)) in SpadesEngine.legalActions(state))
    }

    @Test
    fun completeHandGetsTerminalOutcomeAndNoFurtherActions() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(19L, Pack.EXPERT))
        repeat(4) { state = SpadesEngine.applyAction(state, SpadesAction.Bid(0)) }
        while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
            state = SpadesEngine.applyAction(state, requireNotNull(SpadesEngine.computerAction(state, Pack.EXPERT)))
        }
        assertEquals(13, state.completedTricks)
        assertEquals(13, state.tricksWon.sum())
        assertEquals(SpadesRules.scoreHand(state.bids, state.tricksWon), state.teamScores)
        assertTrue(SpadesEngine.legalActions(state).isEmpty())
        assertNull(SpadesEngine.sideToMove(state))
        assertNull(SpadesEngine.computerAction(state, Pack.EXPERT))
        val decoded = SpadesEngine.decodeState(SpadesEngine.encodeState(state))
        assertEquals(state, decoded)
        assertEquals(SpadesEngine.outcome(state), SpadesEngine.outcome(decoded))
    }
}
