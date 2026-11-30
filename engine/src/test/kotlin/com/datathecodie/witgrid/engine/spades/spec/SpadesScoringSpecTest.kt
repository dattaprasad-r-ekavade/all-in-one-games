package com.datathecodie.witgrid.engine.spades.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Seats 0 and 2 are one partnership (the human and the seat opposite); seats 1 and 3 are the other.
 *
 * Plan 17.4 says only "Partners and bidding; 3 computer players". It names no target score, no bags
 * and no nil rule, so the scoring tests below use standard partnership Spades: a made contract scores
 * 10 per bid trick plus 1 per overtrick, and a set scores minus 10 per bid trick. The owner must
 * confirm these numbers, and must add the target score and bag rules, before the card is closed.
 * The match in this engine is one hand, so "match end" here means the hand is finished.
 */
class SpadesScoringSpecTest {
    @Test
    fun humanPartnershipScoresMadeContractWithOvertrickAndWinsTheHand() {
        // Bids: seat0 5, seat1 3, seat2 4, seat3 1. Human side (seats 0 and 2) bid 9; the other side bid 4.
        // Tricks before the last: seat0 5, seat1 2, seat2 4, seat3 1 (12 total). Seat 0 takes the last trick.
        // Human side takes 6 + 4 = 10 tricks: made 9, one overtrick, score 9 * 10 + 1 = 91.
        // Other side takes 2 + 1 = 3 tricks against a bid of 4: set, score -40. Human side wins.
        // The human partner (seat 2) must count toward the human side, or the contract is set.
        val state = playState(
            hands = listOf(
                listOf(card(13, Suit.HEARTS)),
                listOf(card(2, Suit.HEARTS)),
                listOf(card(3, Suit.HEARTS)),
                listOf(card(4, Suit.HEARTS)),
            ),
            leader = 0,
            completedTricks = 12,
            tricksWon = listOf(5, 2, 4, 1),
            bids = listOf(5, 3, 4, 1),
        )
        val finished = lastTrick(state)
        assertEquals(listOf(6, 2, 4, 1), finished.tricksWon)
        assertEquals(listOf(91, -40), finished.teamScores)
        assertEquals(MatchOutcome.WIN, SpadesEngine.outcome(finished))
        assertTrue(SpadesEngine.legalActions(finished).isEmpty())
        assertNull(SpadesEngine.sideToMove(finished))
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(finished, SpadesAction.Bid(0)) }
    }

    @Test
    fun humanPartnershipIsSetWhenItTakesFewerTricksThanItBid() {
        // Same bids as above. Human side takes 2 + 2 = 4 tricks against 9 bid: set, -90.
        // Other side takes 6 + 3 = 9 tricks against 4 bid: made, 4 * 10 + 5 overtricks = 45. Human side loses.
        val state = playState(
            hands = listOf(
                listOf(card(4, Suit.HEARTS)),
                listOf(card(13, Suit.HEARTS)),
                listOf(card(2, Suit.HEARTS)),
                listOf(card(3, Suit.HEARTS)),
            ),
            leader = 1,
            turn = 1,
            completedTricks = 12,
            tricksWon = listOf(2, 5, 2, 3),
            bids = listOf(5, 3, 4, 1),
        )
        val finished = lastTrick(state)
        assertEquals(listOf(2, 6, 2, 3), finished.tricksWon)
        assertEquals(listOf(-90, 45), finished.teamScores)
        assertEquals(MatchOutcome.LOSS, SpadesEngine.outcome(finished))
        assertTrue(SpadesEngine.legalActions(finished).isEmpty())
        assertNull(SpadesEngine.sideToMove(finished))
    }

    @Test
    fun outcomeStaysOngoingUntilTheThirteenthTrick() {
        val state = playState(
            hands = listOf(
                listOf(card(13, Suit.HEARTS), card(2, Suit.CLUBS)),
                listOf(card(2, Suit.HEARTS), card(3, Suit.CLUBS)),
                listOf(card(3, Suit.HEARTS), card(4, Suit.CLUBS)),
                listOf(card(4, Suit.HEARTS), card(5, Suit.CLUBS)),
            ),
            leader = 0,
            completedTricks = 11,
            tricksWon = listOf(5, 2, 4, 0),
            bids = listOf(5, 3, 4, 1),
        )
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(state))
        assertTrue(SpadesEngine.legalActions(state).isNotEmpty())
    }

    @Test
    fun fourSeatsWithOneHumanSeatZeroAndItsPartnerIsSeatTwo() {
        val players = SpadesEngine.players(SpadesEngine.newMatch(3L, Pack.EASY))
        assertEquals(listOf(0, 1, 2, 3), players.map { it.id })
        assertEquals(listOf(true, false, false, false), players.map { it.isHuman })
    }

    /** Plays the single card held by each seat, in turn order from the leader, to finish the hand. */
    private fun lastTrick(state: SpadesState): SpadesState {
        var current = state
        repeat(4) {
            val seat = current.turn
            current = SpadesEngine.applyAction(current, SpadesAction.Play(current.hands[seat].single()))
        }
        return current
    }
}
