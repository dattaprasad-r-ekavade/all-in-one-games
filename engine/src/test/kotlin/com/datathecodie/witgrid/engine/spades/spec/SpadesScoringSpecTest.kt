package com.datathecodie.witgrid.engine.spades.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.engine.spades.SpadesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Seats 0 and 2 are one partnership (the human and the seat opposite); seats 1 and 3 are the other.
 *
 * Plan 17.4 specifies a match to 200 points with bags: made contracts score 10 per bid trick plus
 * 1 per overtrick (1 bag each), sets score -10 per bid trick, 10 accumulated bags penalise -100,
 * Nil tricks do not count toward the partner's contract and count as bags with -100 for a failed
 * nil (+100 made), a team at -200 or below loses, and a tie at the target plays another hand.
 */
class SpadesScoringSpecTest {
    @Test
    fun firstHandBelowTargetCarriesScoresAndBagsIntoNextSeededDeal() {
        // Bids: seat0 5, seat1 3, seat2 4, seat3 1. Human side bid 9, takes 10 (91 pts, 1 bag).
        // Opponent side bid 4, takes 3 (-40 pts, 0 bags). Below 200, so hand 1 is dealt.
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
        val nextHand = lastTrick(state)
        assertEquals(listOf(91, -40), nextHand.teamScores)
        assertEquals(listOf(1, 0), nextHand.teamBags)
        assertEquals(1, nextHand.handNumber)
        assertEquals(0, nextHand.completedTricks)
        assertTrue(nextHand.hands.all { it.size == 13 })
        assertTrue(nextHand.bids.all { it == null })
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(nextHand))
    }

    @Test
    fun humanPartnershipWinsMatchWhenReachingTwoHundredPoints() {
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
            teamScores = listOf(150, 20),
        )
        val finished = lastTrick(state)
        assertEquals(listOf(6, 2, 4, 1), finished.tricksWon)
        assertEquals(listOf(241, -20), finished.teamScores)
        assertEquals(listOf(1, 0), finished.teamBags)
        assertEquals(MatchOutcome.WIN, SpadesEngine.outcome(finished))
        assertTrue(SpadesEngine.legalActions(finished).isEmpty())
        assertNull(SpadesEngine.sideToMove(finished))
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.applyAction(finished, SpadesAction.Bid(0)) }
    }

    @Test
    fun humanPartnershipLosesWhenSetToMinusTwoHundredOrBelow() {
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
            teamScores = listOf(-120, 50),
        )
        val finished = lastTrick(state)
        assertEquals(listOf(2, 6, 2, 3), finished.tricksWon)
        assertEquals(listOf(-210, 95), finished.teamScores)
        assertEquals(MatchOutcome.LOSS, SpadesEngine.outcome(finished))
        assertTrue(SpadesEngine.legalActions(finished).isEmpty())
        assertNull(SpadesEngine.sideToMove(finished))
    }

    @Test
    fun tieAtTwoHundredOrHigherPlaysOneMoreHandAndHigherScoreWinsOtherwise() {
        val tieState = playState(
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
            teamScores = listOf(109, 240),
        )
        val afterTie = lastTrick(tieState)
        assertEquals(listOf(200, 200), afterTie.teamScores)
        assertEquals(1, afterTie.handNumber)
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(afterTie))

        val bothOverTwoHundred = tieState.copy(teamScores = listOf(120, 260))
        val afterBothOver = lastTrick(bothOverTwoHundred)
        assertEquals(listOf(211, 220), afterBothOver.teamScores)
        assertEquals(MatchOutcome.LOSS, SpadesEngine.outcome(afterBothOver))
    }

    @Test
    fun tieAtTwoHundredReachedFromBelowContinuesMatchUntilHandLeavesUnequalScores() {
        // Bids: seat0 5, seat1 2, seat2 4, seat3 2. Human side bids 9, takes 9 (+90 pts, 0 bags);
        // opponent side bids 4, takes 4 (+40 pts, 0 bags). From 110-160 (both below 200), both reach 200.
        val state = playState(
            hands = listOf(
                listOf(card(13, Suit.HEARTS)),
                listOf(card(2, Suit.HEARTS)),
                listOf(card(3, Suit.HEARTS)),
                listOf(card(4, Suit.HEARTS)),
            ),
            leader = 0,
            completedTricks = 12,
            tricksWon = listOf(5, 2, 3, 2),
            bids = listOf(5, 2, 4, 2),
            teamScores = listOf(110, 160),
        )
        val afterTie = lastTrick(state)
        assertEquals(listOf(200, 200), afterTie.teamScores)
        assertEquals(listOf(0, 0), afterTie.teamBags)
        assertEquals(1, afterTie.handNumber)
        assertEquals(0, afterTie.completedTricks)
        assertTrue(afterTie.hands.all { it.size == 13 })
        assertTrue(afterTie.bids.all { it == null })
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(afterTie))

        // Bidding 2 each keeps both teams under 10 bags and 13 tricks guarantees unequal scores.
        var current = afterTie
        repeat(SpadesRules.SEAT_COUNT) {
            current = SpadesEngine.applyAction(current, SpadesAction.Bid(2))
        }
        repeat(SpadesRules.TRICKS_PER_HAND * SpadesRules.SEAT_COUNT) {
            current = SpadesEngine.applyAction(current, SpadesEngine.legalActions(current).first())
        }

        assertEquals(1, current.handNumber)
        assertEquals(SpadesRules.TRICKS_PER_HAND, current.completedTricks)
        assertTrue(current.teamScores[0] != current.teamScores[1])
        assertTrue(current.teamScores.any { it >= SpadesRules.TARGET_SCORE })
        val expectedOutcome = if (current.teamScores[0] > current.teamScores[1]) MatchOutcome.WIN else MatchOutcome.LOSS
        assertEquals(expectedOutcome, SpadesEngine.outcome(current))
        assertTrue(SpadesEngine.legalActions(current).isEmpty())
    }

    @Test
    fun tenAccumulatedBagsPenaliseOneHundredPoints() {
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
            teamScores = listOf(150, 0),
            teamBags = listOf(9, 0),
        )
        val afterBags = lastTrick(state)
        // 9 carried bags + 1 overtrick = 10 bags -> -100 penalty, leaving 150 + 91 - 100 = 141 and 0 bags.
        assertEquals(listOf(141, -40), afterBags.teamScores)
        assertEquals(listOf(0, 0), afterBags.teamBags)
        assertEquals(1, afterBags.handNumber)
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(afterBags))
    }

    @Test
    fun failedNilTricksDoNotHelpPartnerContractAndCountAsBags() {
        assertEquals(listOf(-139, 72), SpadesRules.scoreHand(listOf(0, 3, 4, 4), listOf(1, 4, 3, 5)))
        assertEquals(listOf(60, 73), SpadesRules.scoreHand(listOf(0, 3, 4, 4), listOf(0, 4, 3, 6)))
        assertEquals(listOf(-57, -70), SpadesRules.scoreHand(listOf(0, 3, 4, 4), listOf(2, 4, 5, 2)))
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
