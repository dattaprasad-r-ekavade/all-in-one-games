package com.datathecodie.witgrid.engine.crazyeights.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsMatchSpecTest {
    // Plan 17.4 gives no seat count, hand size or deck size. These tests assume the values the
    // task card names: four seats, one human on seat 0, seven cards each, and 52 standard plus
    // 16 original action cards.

    @Test
    fun fourSeatsWithOneHumanOnSeatZero() {
        val match = CrazyEightsEngine.newMatch(seed = 1001L, strength = Pack.MEDIUM)
        val players = CrazyEightsEngine.players(match)

        assertEquals(listOf(0, 1, 2, 3), players.map { it.id })
        assertEquals(listOf(true, false, false, false), players.map { it.isHuman })
    }

    @Test
    fun dealGivesSevenCardsToEachSeatAndNoCardTwice() {
        val match = CrazyEightsEngine.newMatch(seed = 1001L, strength = Pack.MEDIUM)
        val state = CrazyEightsEngine.initialState(match)
        val everyCard = state.hands.flatten() + state.stock + state.discard

        assertEquals(listOf(7, 7, 7, 7), state.hands.map { it.size })
        assertEquals(1, state.discard.size)
        assertEquals(68, everyCard.size)
        assertEquals(68, everyCard.map { it.id }.toSet().size)
        assertNull(state.winner)
        assertEquals(MatchOutcome.ONGOING, CrazyEightsEngine.outcome(state))
    }

    @Test
    fun sameSeedGivesTheSameDealAndDifferentSeedsDoNot() {
        val first = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(77L, Pack.EASY))
        val again = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(77L, Pack.EASY))
        val other = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(78L, Pack.EASY))

        assertEquals(first, again)
        assertNotEquals(first.hands, other.hands)
    }

    @Test
    fun firstPlayerToEmptyTheHandWinsForTheHuman() {
        val sixHearts = standardCard(Suit.HEARTS, 6)
        val state = crazyEightsState(listOf(sixHearts), standardCard(Suit.HEARTS, 7), Suit.HEARTS)

        val won = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixHearts.id))

        assertEquals(0, won.winner)
        assertEquals(MatchOutcome.WIN, CrazyEightsEngine.outcome(won))
    }

    @Test
    fun aComputerSeatEmptyingItsHandIsALossForTheHuman() {
        val sixHearts = standardCard(Suit.HEARTS, 6)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(
            humanHand = listOf(fourClubs),
            top = standardCard(Suit.HEARTS, 7),
            activeSuit = Suit.HEARTS,
            seatOneHand = listOf(sixHearts),
            currentPlayer = 1,
        )

        val lost = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixHearts.id))

        assertEquals(1, lost.winner)
        assertEquals(MatchOutcome.LOSS, CrazyEightsEngine.outcome(lost))
    }

    @Test
    fun noLegalActionsAndNoComputerMoveAfterTheMatchEnds() {
        val sixHearts = standardCard(Suit.HEARTS, 6)
        val state = crazyEightsState(listOf(sixHearts), standardCard(Suit.HEARTS, 7), Suit.HEARTS)
        val won = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixHearts.id))

        assertNull(CrazyEightsEngine.sideToMove(won))
        assertTrue(CrazyEightsEngine.legalActions(won).isEmpty())
        assertNull(CrazyEightsEngine.computerAction(won, Pack.EXPERT))
        assertNull(CrazyEightsEngine.hintAction(won))
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val sixSpades = standardCard(Suit.SPADES, 6)
        val state = crazyEightsState(
            humanHand = listOf(fourClubs),
            top = standardCard(Suit.HEARTS, 9),
            activeSuit = Suit.HEARTS,
            seatOneHand = listOf(sixSpades),
        )

        // A card held by another seat is not in the human's hand.
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixSpades.id))
        }
        // Drawing is not allowed while the human holds a playable card.
        val playable = crazyEightsState(
            listOf(standardCard(Suit.HEARTS, 2), fourClubs),
            standardCard(Suit.HEARTS, 9),
            Suit.HEARTS,
        )
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.applyAction(playable, CrazyEightsAction.Draw)
        }
    }

    @Test
    fun anyActionAfterTheMatchEndsThrowsIllegalArgumentException() {
        val sixHearts = standardCard(Suit.HEARTS, 6)
        val state = crazyEightsState(listOf(sixHearts), standardCard(Suit.HEARTS, 7), Suit.HEARTS)
        val won = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixHearts.id))

        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.applyAction(won, CrazyEightsAction.Draw)
        }
    }

    @Test
    fun emptyDrawPileRebuildsFromTheDiscardExceptTheTopCard() {
        // Draw pile is empty. Discard holds three recyclable cards under the top card.
        val clubsFive = standardCard(Suit.CLUBS, 5)
        val diamondsSix = standardCard(Suit.DIAMONDS, 6)
        val spadesTwo = standardCard(Suit.SPADES, 2)
        val top = standardCard(Suit.HEARTS, 2)
        val state = crazyEightsState(
            humanHand = listOf(standardCard(Suit.CLUBS, 4)),
            top = top,
            activeSuit = Suit.HEARTS,
            earlierDiscard = listOf(clubsFive, diamondsSix, spadesTwo),
            stockEmpty = true,
        )
        assertEquals(listOf(CrazyEightsAction.Draw), CrazyEightsEngine.legalActions(state))

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Draw)

        assertEquals(listOf(top), after.discard)
        assertEquals(2, after.hands[0].size)
        assertEquals(2, after.stock.size)
        val everyRecycledCard = (after.hands[0] + after.stock).filterNot { it.id == standardCard(Suit.CLUBS, 4).id }
        assertEquals(
            setOf(clubsFive.id, diamondsSix.id, spadesTwo.id),
            everyRecycledCard.map { it.id }.toSet(),
        )
        assertEquals(after, CrazyEightsEngine.applyAction(state, CrazyEightsAction.Draw))
    }
}
