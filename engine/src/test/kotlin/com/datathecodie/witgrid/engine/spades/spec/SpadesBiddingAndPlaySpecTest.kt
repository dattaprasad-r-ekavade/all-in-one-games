package com.datathecodie.witgrid.engine.spades.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Bidding, follow-suit, spade-breaking, trick winning and illegal-action rules from plan 17.4
 * ("partners and bidding") and the card rules of the SD3 task. Hands are hand-made and short
 * where a single trick is being checked; the engine does not check hand size in play rules.
 */
class SpadesBiddingAndPlaySpecTest {
    @Test
    fun biddingRunsOnceInSeatOrderBeforePlayStarts() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(5L, Pack.EASY))
        assertEquals(0, state.turn)
        val bids = listOf(2, 3, 1, 0)
        for ((seat, tricks) in bids.withIndex()) {
            assertEquals(seat, SpadesEngine.sideToMove(state)?.id)
            assertTrue(SpadesEngine.legalActions(state).all { it is SpadesAction.Bid })
            state = SpadesEngine.applyAction(state, SpadesAction.Bid(tricks))
            assertEquals(seat + 1, state.bids.count { it != null })
            assertEquals(tricks, state.bids[seat])
        }
        assertEquals(listOf<Int?>(2, 3, 1, 0), state.bids)
        // Bidding is over once: the leader plays, and no bid is offered again in this hand.
        assertEquals(state.leader, state.turn)
        assertEquals(0, state.completedTricks)
        assertTrue(SpadesEngine.legalActions(state).all { it is SpadesAction.Play })
    }

    @Test
    fun bidsAreLimitedToZeroThroughThirteenTricks() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(5L, Pack.EASY))
        assertEquals((0..13).map { SpadesAction.Bid(it) }, SpadesEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(state, SpadesAction.Bid(14)) }
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(state, SpadesAction.Bid(-1)) }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.applyAction(state, SpadesAction.Play(state.hands[0].first()))
        }
        val afterBid = SpadesEngine.applyAction(state, SpadesAction.Bid(13))
        assertEquals(listOf<Int?>(13, null, null, null), afterBid.bids)
    }

    @Test
    fun followingTheLedSuitIsRequiredWhenThePlayerHoldsIt() {
        val hands = listOf(
            listOf(card(2, Suit.CLUBS)),
            listOf(card(9, Suit.HEARTS), card(2, Suit.SPADES), card(4, Suit.CLUBS)),
            listOf(card(3, Suit.CLUBS), card(7, Suit.DIAMONDS)),
            listOf(card(8, Suit.SPADES)),
        )
        val afterLeadHearts = listOf(play(0, 5, Suit.HEARTS))
        val state = playState(hands = hands, leader = 0, turn = 1, currentTrick = afterLeadHearts)
        // Seat 1 holds a heart, so only the heart is legal even though spades and clubs are in hand.
        assertEquals(listOf<SpadesAction>(playAction(9, Suit.HEARTS)), SpadesEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(state, playAction(2, Suit.SPADES)) }

        // Seat 2 holds no heart, so any card is legal (a discard).
        val stateForSeatTwo = playState(
            hands = hands,
            leader = 0,
            turn = 2,
            currentTrick = afterLeadHearts + play(1, 9, Suit.HEARTS),
        )
        assertEquals(
            setOf<SpadesAction>(playAction(3, Suit.CLUBS), playAction(7, Suit.DIAMONDS)),
            SpadesEngine.legalActions(stateForSeatTwo).toSet(),
        )
    }

    @Test
    fun spadesCannotBeLedUntilBrokenUnlessTheLeaderHasOnlySpades() {
        val others = listOf(listOf(card(2, Suit.HEARTS)), listOf(card(3, Suit.HEARTS)), listOf(card(4, Suit.HEARTS)))
        val mixedHand = listOf(card(10, Suit.SPADES), card(4, Suit.DIAMONDS), card(6, Suit.CLUBS))
        val unbroken = playState(
            hands = listOf(mixedHand) + others,
            leader = 0,
            completedTricks = 1,
            tricksWon = listOf(1, 0, 0, 0),
        )
        assertEquals(
            setOf<SpadesAction>(playAction(4, Suit.DIAMONDS), playAction(6, Suit.CLUBS)),
            SpadesEngine.legalActions(unbroken).toSet(),
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(unbroken, playAction(10, Suit.SPADES)) }

        val broken = unbroken.copy(spadesBroken = true)
        assertEquals(
            setOf<SpadesAction>(playAction(10, Suit.SPADES), playAction(4, Suit.DIAMONDS), playAction(6, Suit.CLUBS)),
            SpadesEngine.legalActions(broken).toSet(),
        )

        val onlySpades = unbroken.copy(hands = listOf(listOf(card(10, Suit.SPADES), card(3, Suit.SPADES))) + others)
        assertEquals(
            setOf<SpadesAction>(playAction(10, Suit.SPADES), playAction(3, Suit.SPADES)),
            SpadesEngine.legalActions(onlySpades).toSet(),
        )
    }

    @Test
    fun leadingSpadesOnTheFirstTrickWithoutTheTwoOfClubsIsStillBlocked() {
        // Rule under test: spades cannot be led until broken. This hand has no two of clubs,
        // so the opening-lead rule does not apply and the spade lead must still be refused.
        // Expected to fail if the engine lets an unbroken first-trick hand lead spades.
        val state = playState(
            hands = listOf(
                listOf(card(10, Suit.SPADES), card(4, Suit.DIAMONDS)),
                listOf(card(2, Suit.HEARTS)),
                listOf(card(3, Suit.HEARTS)),
                listOf(card(4, Suit.HEARTS)),
            ),
            leader = 0,
        )
        assertEquals(listOf<SpadesAction>(playAction(4, Suit.DIAMONDS)), SpadesEngine.legalActions(state))
    }

    @Test
    fun playingASpadeOnATrickBreaksSpades() {
        val trickSoFar = listOf(play(0, 5, Suit.HEARTS))
        val spadePlayed = playState(
            hands = listOf(
                listOf(card(2, Suit.CLUBS)),
                listOf(card(2, Suit.SPADES), card(4, Suit.CLUBS)),
                listOf(card(3, Suit.CLUBS)),
                listOf(card(5, Suit.DIAMONDS)),
            ),
            leader = 0,
            turn = 1,
            currentTrick = trickSoFar,
            completedTricks = 1,
            tricksWon = listOf(1, 0, 0, 0),
        )
        assertFalse(spadePlayed.spadesBroken)
        val afterSpade = SpadesEngine.applyAction(spadePlayed, playAction(2, Suit.SPADES))
        assertTrue(afterSpade.spadesBroken)
        assertEquals(2, afterSpade.turn)

        val clubPlayed = SpadesEngine.applyAction(spadePlayed, playAction(4, Suit.CLUBS))
        assertFalse(clubPlayed.spadesBroken)
    }

    @Test
    fun highestSpadeWinsTheTrickAndLeadsNext() {
        val state = playState(
            hands = listOf(
                listOf(card(5, Suit.DIAMONDS)),
                listOf(card(9, Suit.SPADES)),
                listOf(card(13, Suit.SPADES)),
                listOf(card(3, Suit.SPADES)),
            ),
            leader = 0,
        )
        val finished = listOf(
            playAction(5, Suit.DIAMONDS),
            playAction(9, Suit.SPADES),
            playAction(13, Suit.SPADES),
            playAction(3, Suit.SPADES),
        ).fold(state) { current, action -> SpadesEngine.applyAction(current, action) }
        assertEquals(listOf(0, 0, 1, 0), finished.tricksWon)
        assertEquals(2, finished.leader)
        assertEquals(2, finished.turn)
        assertEquals(1, finished.completedTricks)
        assertTrue(finished.currentTrick.isEmpty())
        assertTrue(finished.spadesBroken)
    }

    @Test
    fun highestCardOfTheLedSuitWinsWhenNoSpadeIsPlayed() {
        // The club king is an off-suit discard and cannot win; the heart ten is the highest heart.
        val state = playState(
            hands = listOf(
                listOf(card(10, Suit.HEARTS)),
                listOf(card(13, Suit.CLUBS)),
                listOf(card(9, Suit.HEARTS)),
                listOf(card(8, Suit.HEARTS)),
            ),
            leader = 0,
        )
        val finished = listOf(
            playAction(10, Suit.HEARTS),
            playAction(13, Suit.CLUBS),
            playAction(9, Suit.HEARTS),
            playAction(8, Suit.HEARTS),
        ).fold(state) { current, action -> SpadesEngine.applyAction(current, action) }
        assertEquals(listOf(1, 0, 0, 0), finished.tricksWon)
        assertEquals(0, finished.leader)
        assertEquals(0, finished.turn)
    }

    @Test
    fun aceIsTheHighestCardOfItsSuit() {
        // Standard Spades ranks Ace above King even though the stored rank value is 1.
        val state = playState(
            hands = listOf(
                listOf(card(10, Suit.HEARTS)),
                listOf(card(1, Suit.HEARTS)),
                listOf(card(13, Suit.HEARTS)),
                listOf(card(2, Suit.HEARTS)),
            ),
            leader = 0,
        )
        val finished = listOf(
            playAction(10, Suit.HEARTS),
            playAction(1, Suit.HEARTS),
            playAction(13, Suit.HEARTS),
            playAction(2, Suit.HEARTS),
        ).fold(state) { current, action -> SpadesEngine.applyAction(current, action) }
        assertEquals(listOf(0, 1, 0, 0), finished.tricksWon)
        assertEquals(1, finished.leader)
    }

    @Test
    fun playingACardNotInHandIsRejected() {
        val state = playState(
            hands = listOf(listOf(card(2, Suit.CLUBS)), listOf(card(4, Suit.CLUBS)), listOf(card(5, Suit.CLUBS)), listOf(card(6, Suit.CLUBS))),
            leader = 0,
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(state, playAction(3, Suit.CLUBS)) }
    }

    @Test
    fun seededHandPlaysThirteenTricksWithThirteenCardsPerSeat() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(19L, Pack.EASY))
        assertTrue(state.hands.all { it.size == 13 })
        repeat(4) { state = SpadesEngine.applyAction(state, SpadesAction.Bid(3)) }
        var plays = 0
        var cardsInHands = state.hands.sumOf { it.size }
        while (state.handNumber == 0 && SpadesEngine.legalActions(state).isNotEmpty()) {
            val tricksBefore = state.completedTricks
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
            plays++
            cardsInHands--
            if (state.handNumber == 0 && SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
                assertEquals(cardsInHands, state.hands.sumOf { it.size })
                if (state.completedTricks > tricksBefore) {
                    assertTrue(state.currentTrick.isEmpty())
                    assertEquals(state.leader, state.turn)
                }
            }
        }
        assertEquals(52, plays)
        assertEquals(1, state.handNumber)
        assertEquals(0, state.completedTricks)
        assertTrue(state.hands.all { it.size == 13 })
        assertTrue(state.bids.all { it == null })
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(state))
        assertEquals(0, SpadesEngine.sideToMove(state)?.id)
    }
}
