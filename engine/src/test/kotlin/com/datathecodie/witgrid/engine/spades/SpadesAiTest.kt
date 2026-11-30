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

    @Test
    fun determiniseRespectsPubliclyKnownVoidSuitsAndResistsHiddenHandSwaps() {
        val stateWithCurrentTrickVoid = SpadesState(
            match = SpadesMatch(seed = 88L, strength = Pack.HARD),
            hands = listOf(
                listOf(Card(5, Suit.CLUBS, true), Card(6, Suit.HEARTS, true)),
                listOf(Card(7, Suit.DIAMONDS, true)),
                listOf(Card(8, Suit.CLUBS, true), Card(9, Suit.SPADES, true)),
                listOf(Card(10, Suit.CLUBS, true)),
            ),
            bids = listOf(2, 1, 2, 1),
            tricksWon = listOf(3, 3, 3, 2),
            currentTrick = listOf(
                SpadesPlay(0, Card(2, Suit.CLUBS, true)),
                SpadesPlay(1, Card(2, Suit.DIAMONDS, true)),
                SpadesPlay(2, Card(3, Suit.CLUBS, true)),
            ),
            leader = 0,
            turn = 3,
            completedTricks = 11,
            spadesBroken = false,
        )
        // Seat 3 acts; seat 1 discarded a diamond on a club lead so seat 1 cannot receive any club.
        val actor = MatchPlayer(3, isHuman = false)
        for (sampleSeed in 1L..20L) {
            val sampled = SpadesAi.determinise(stateWithCurrentTrickVoid, actor, SplitMix64(sampleSeed))
            assertTrue(sampled.hands[1].none { it.suit == Suit.CLUBS })
        }

        // Drive an off-suit discard through the engine, finish the trick, and round-trip the save.
        val beforeTrickVoid = SpadesState(
            match = SpadesMatch(seed = 89L, strength = Pack.EXPERT),
            hands = listOf(
                listOf(Card(10, Suit.CLUBS, true), Card(5, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true), Card(7, Suit.DIAMONDS, true)),
                listOf(Card(3, Suit.CLUBS, true), Card(8, Suit.CLUBS, true)),
                listOf(Card(4, Suit.CLUBS, true), Card(9, Suit.CLUBS, true)),
            ),
            bids = listOf(2, 1, 2, 1),
            tricksWon = listOf(3, 3, 3, 2),
            currentTrick = emptyList(),
            leader = 0,
            turn = 0,
            completedTricks = 11,
        )
        var afterTrickVoid = beforeTrickVoid
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(10, Suit.CLUBS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(2, Suit.DIAMONDS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(3, Suit.CLUBS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(4, Suit.CLUBS, true)))
        assertEquals(12, afterTrickVoid.completedTricks)
        assertEquals(0, afterTrickVoid.turn)
        assertEquals(setOf(Suit.CLUBS), afterTrickVoid.voidSuits[1])

        val restored = SpadesEngine.decodeState(SpadesEngine.encodeState(afterTrickVoid))
        assertEquals(afterTrickVoid, restored)
        val human = MatchPlayer(0, isHuman = true)
        for (sampleSeed in 1L..20L) {
            val sampled = SpadesAi.determinise(restored, human, SplitMix64(sampleSeed))
            assertTrue(sampled.hands[1].none { it.suit == Suit.CLUBS })
        }

        val swapped = restored.copy(
            hands = listOf(
                restored.hands[0],
                restored.hands[1],
                restored.hands[3],
                restored.hands[2],
            ),
        )
        assertEquals(
            SpadesAi.determinise(restored, human, SplitMix64(99L)),
            SpadesAi.determinise(swapped, human, SplitMix64(99L)),
        )
    }

    @Test
    fun playoutStopsAtHandBoundaryAndSeedDiffersAcrossHands() {
        val state = SpadesState(
            match = SpadesMatch(seed = 70L, strength = Pack.EXPERT),
            hands = listOf(
                emptyList(),
                emptyList(),
                emptyList(),
                listOf(Card(5, Suit.HEARTS, true)),
            ),
            bids = listOf(4, 3, 3, 3),
            tricksWon = listOf(5, 3, 5, 0),
            currentTrick = listOf(
                SpadesPlay(0, Card(2, Suit.HEARTS, true)),
                SpadesPlay(1, Card(3, Suit.HEARTS, true)),
                SpadesPlay(2, Card(4, Suit.HEARTS, true)),
            ),
            leader = 0,
            turn = 3,
            completedTricks = 12,
            teamScores = listOf(20, 10),
            teamBags = listOf(9, 1),
        )
        val boundary = SpadesAi.applyPlayoutAction(state, SpadesAction.Play(Card(5, Suit.HEARTS, true)), SplitMix64(1L))
        assertEquals(1, boundary.handNumber)
        assertTrue(boundary.hands.all { it.isEmpty() })
        assertEquals(listOf(-7, -50), boundary.teamScores)
        assertEquals(listOf(2, 1), boundary.teamBags)

        val handZero = SpadesEngine.initialState(SpadesEngine.newMatch(70L, Pack.EASY))
        val handOne = handZero.copy(handNumber = 1)
        assertNotEquals(SpadesAi.seedFor(handZero), SpadesAi.seedFor(handOne))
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
