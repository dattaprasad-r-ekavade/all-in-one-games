package com.datathecodie.witgrid.engine.hearts.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Standard Hearts from plan 17.4. Where the plan is silent, the rules here are the usual ones. */
class HeartsRulesSpecTest {
    @Test
    fun engineIdAndSeatsAreStable() {
        val players = HeartsEngine.players(HeartsEngine.newMatch(1L, Pack.EASY))
        assertEquals("hearts", HeartsEngine.id)
        assertEquals(listOf(0, 1, 2, 3), players.map { it.id })
        assertEquals(1, players.count { it.isHuman })
    }

    @Test
    fun sameSeedGivesSameFullDealAndAnotherSeedGivesAnotherDeal() {
        val first = HeartsEngine.initialState(HeartsEngine.newMatch(77L, Pack.EASY))
        val again = HeartsEngine.initialState(HeartsEngine.newMatch(77L, Pack.EASY))
        val other = HeartsEngine.initialState(HeartsEngine.newMatch(78L, Pack.EASY))

        assertEquals(first.hands, again.hands)
        assertNotEquals(first.hands, other.hands)
        assertTrue(first.hands.all { it.size == 13 })
        assertEquals(52, first.hands.flatten().map { it.rank to it.suit }.toSet().size)
        assertEquals(HeartsPhase.PASSING, first.phase)
    }

    @Test
    fun passTargetsAreNeighboursForLeftAndRightAndOppositeForAcross() {
        for (seat in 0 until 4) {
            val left = HeartsRules.passingTarget(seat, 0)
            val right = HeartsRules.passingTarget(seat, 1)
            assertTrue((left - seat + 4) % 4 == 1 || (left - seat + 4) % 4 == 3, "Left must be a neighbour")
            assertNotEquals(left, right)
            assertEquals(seat, HeartsRules.passingTarget(left, 1), "Right must undo left")
            assertEquals(seat, HeartsRules.passingTarget(right, 0), "Left must undo right")
            assertEquals((seat + 2) % 4, HeartsRules.passingTarget(seat, 2), "Across is two seats away")
        }
    }

    @Test
    fun threeCardsPassLeftThenRightThenAcross() {
        val leftOffsets = specPassThrough(0).second.values.toSet()
        val rightOffsets = specPassThrough(1).second.values.toSet()
        val acrossOffsets = specPassThrough(2).second.values.toSet()

        assertTrue(leftOffsets == setOf(1) || leftOffsets == setOf(3), "Every seat passes to a neighbour")
        assertEquals(setOf(4 - leftOffsets.single()), rightOffsets, "Right is the reverse of left")
        assertEquals(setOf(2), acrossOffsets)
    }

    @Test
    fun twoOfClubsLeadsTheFirstTrickAfterPassing() {
        val (state, _) = specPassThrough(0)

        assertTrue(state.hands[state.turn].contains(specCard("2C")), "The 2 of clubs holder leads")
        assertEquals(listOf(HeartsAction.Play(specCard("2C"))), HeartsEngine.legalActions(state))
    }

    @Test
    fun openingLeadMustBeTwoOfClubsAndIllegalActionsThrow() {
        val opening = specState()

        assertEquals(listOf(HeartsAction.Play(specCard("2C"))), HeartsEngine.legalActions(opening))
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.applyAction(opening, HeartsAction.Play(specCard("5C")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.applyAction(opening, HeartsAction.Play(specCard("3S")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.applyAction(opening, HeartsAction.Pass(specHand("5C 9C QC")))
        }
    }

    @Test
    fun passingPhaseRejectsPlaysAndShortPasses() {
        val passing = specState(phase = HeartsPhase.PASSING)

        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.applyAction(passing, HeartsAction.Play(specCard("2C")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.applyAction(passing, HeartsAction.Pass(specHand("2C 5C")))
        }
    }

    @Test
    fun followSuitIsRequiredAndTheHighestCardOfTheLedSuitWins() {
        var state = specState()
        state = specPlay(state, "2C")
        assertEquals(1, HeartsEngine.sideToMove(state)?.id)

        // Seat 1 holds clubs, so it must follow with a club and nothing else.
        assertEquals(specHand("3C 4C 6C 7C 10C JC").toSet(), specLegalCards(state).toSet())
        state = specPlay(state, "4C")

        // Seat 2 holds one club, the 8.
        assertEquals(listOf(specCard("8C")), specLegalCards(state))
        state = specPlay(state, "8C")

        // Seat 3 is void in clubs, so any card is legal, including the spades it holds.
        assertTrue(specLegalCards(state).containsAll(specHand("10S JS KS AS")))
        state = specPlay(state, "KS")

        // The 8 of clubs is the highest club on the table, so seat 2 takes the trick and leads.
        assertEquals(2, HeartsEngine.sideToMove(state)?.id)

        // Hearts are not broken, and seat 2 can lead a spade, so no heart is offered.
        assertTrue(specLegalCards(state).none { it.suit == Suit.HEARTS })
        state = specPlay(state, "2S")

        // Seat 3 holds spades, so it must follow spades.
        assertEquals(specHand("10S JS AS").toSet(), specLegalCards(state).toSet())
    }

    @Test
    fun heartsCannotBeLedUntilBrokenButMayBeLedWhenOnlyHeartsRemain() {
        val unbroken = specState(turn = 2, tricksPlayed = 5, heartsBroken = false)
        assertTrue(specLegalCards(unbroken).none { it.suit == Suit.HEARTS })
        assertTrue(specLegalCards(unbroken).contains(specCard("2S")))

        val broken = specState(turn = 2, tricksPlayed = 5, heartsBroken = true)
        assertTrue(specLegalCards(broken).any { it.suit == Suit.HEARTS })

        val onlyHearts = specState(
            hands = listOf(
                specSuitHand(Suit.HEARTS),
                specSuitHand(Suit.CLUBS),
                specSuitHand(Suit.SPADES),
                specSuitHand(Suit.DIAMONDS),
            ),
            turn = 0,
            tricksPlayed = 5,
            heartsBroken = false,
        )
        assertEquals(specSuitHand(Suit.HEARTS).toSet(), specLegalCards(onlyHearts).toSet())
    }

    @Test
    fun heartsScoreOneEachAndTheQueenOfSpadesThirteen() {
        val hearts = specSuitHand(Suit.HEARTS)

        assertEquals(13, HeartsRules.points(hearts))
        assertEquals(13, HeartsRules.points(listOf(specCard("QS"))))
        assertEquals(26, HeartsRules.points(hearts + specCard("QS")))
        assertEquals(0, HeartsRules.points(specHand("2C 5D KS AD 9C")))
        assertTrue(HeartsRules.isPointCard(specCard("QS")))
        assertTrue(HeartsRules.isPointCard(specCard("AH")))
        assertFalse(HeartsRules.isPointCard(specCard("KS")))
        assertFalse(HeartsRules.isPointCard(specCard("QC")))
    }

    @Test
    fun trickZeroForbidsPointCardsWhenNonPointLegalCardsExist() {
        val canAvoidPoints = specState(
            hands = listOf(
                emptyList(),
                specHand("3D 5H QS 4S"),
                emptyList(),
                emptyList(),
            ),
            turn = 1,
            trick = listOf(com.datathecodie.witgrid.engine.hearts.HeartsPlayedCard(0, specCard("2C"))),
            tricksPlayed = 0,
        )
        assertEquals(setOf(specCard("3D"), specCard("4S")), specLegalCards(canAvoidPoints).toSet())

        val onlyPointsRemain = specState(
            hands = listOf(
                emptyList(),
                specHand("5H QS AH"),
                emptyList(),
                emptyList(),
            ),
            turn = 1,
            trick = listOf(com.datathecodie.witgrid.engine.hearts.HeartsPlayedCard(0, specCard("2C"))),
            tricksPlayed = 0,
        )
        assertEquals(specHand("5H QS AH").toSet(), specLegalCards(onlyPointsRemain).toSet())
    }

    @Test
    fun fourthRoundSkipsPassingAndBeginsWithTwoOfClubs() {
        var state = specState(
            phase = HeartsPhase.PLAYING,
            hands = listOf(
                listOf(specCard("2C")),
                listOf(specCard("3C")),
                listOf(specCard("4C")),
                listOf(specCard("5C")),
            ),
            tricksPlayed = 12,
            round = 2,
        )
        repeat(4) { state = HeartsEngine.applyAction(state, HeartsEngine.legalActions(state).first()) }

        assertEquals(3, state.round)
        assertEquals(HeartsPhase.PLAYING, state.phase)
        assertEquals(listOf(HeartsAction.Play(specCard("2C"))), HeartsEngine.legalActions(state))
    }
}
