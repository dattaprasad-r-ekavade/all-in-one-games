package com.datathecodie.witgrid.games.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsMatch
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsPlayedCard
import com.datathecodie.witgrid.engine.hearts.HeartsRules
import com.datathecodie.witgrid.engine.hearts.HeartsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartsBoardInputTest {
    @Test
    fun passSelectionNeverExceedsThreeCardsAndRemovesSelectedCards() {
        val hand = listOf(
            Card(2, Suit.CLUBS),
            Card(3, Suit.CLUBS),
            Card(4, Suit.CLUBS),
            Card(5, Suit.CLUBS),
        )
        val selected = hand.take(3).fold(emptyList<Card>()) { current, card ->
            HeartsBoardInput.toggleSelection(current, card)
        }

        assertEquals(hand.take(3), selected)
        assertEquals(selected.dropLast(1), HeartsBoardInput.toggleSelection(selected, selected.last()))
        assertEquals(selected, HeartsBoardInput.toggleSelection(selected, hand.last()))
    }

    @Test
    fun playActionIsProducedOnlyForLegalCards() {
        val legalCard = Card(2, Suit.CLUBS)
        val state = HeartsState(
            match = HeartsMatch(4L, Pack.EASY),
            hands = listOf(listOf(legalCard), emptyList(), emptyList(), emptyList()),
            scores = List(4) { 0 },
            roundStartScores = List(4) { 0 },
            phase = HeartsPhase.PLAYING,
            round = 0,
            turn = 0,
            passSelections = List(4) { null },
            trick = emptyList(),
            tricksPlayed = 0,
            heartsBroken = false,
        )

        assertEquals(HeartsAction.Play(legalCard), HeartsBoardInput.actionForCard(state, legalCard, emptyList()))
        assertNull(HeartsBoardInput.actionForCard(state, Card(3, Suit.HEARTS), emptyList()))
    }

    @Test
    fun reversePassSelectionOrderProducesALegalAction() {
        val hand = listOf(
            Card(2, Suit.CLUBS),
            Card(3, Suit.CLUBS),
            Card(4, Suit.DIAMONDS),
            Card(5, Suit.DIAMONDS),
        )
        val state = HeartsState(
            match = HeartsMatch(5L, Pack.EASY),
            hands = listOf(hand, emptyList(), emptyList(), emptyList()),
            scores = List(4) { 0 },
            roundStartScores = List(4) { 0 },
            phase = HeartsPhase.PASSING,
            round = 0,
            turn = 0,
            passSelections = List(4) { null },
            trick = emptyList(),
            tricksPlayed = 0,
            heartsBroken = false,
        )
        var selected = emptyList<Card>()
        var action: HeartsAction? = null
        listOf(hand[1], hand[0], hand[2]).forEach { card ->
            action = HeartsBoardInput.actionForCard(state, card, selected)
            selected = HeartsBoardInput.toggleSelection(selected, card)
        }

        val passAction = checkNotNull(action)
        assertEquals(HeartsAction.Pass(listOf(hand[0], hand[1], hand[2])), passAction)
        assertTrue(passAction in HeartsRules.legalActions(state))
    }

    @Test
    fun displaysTheCompletedTrickUntilTheNextLead() {
        var state = HeartsEngine.initialState(HeartsMatch(247L, Pack.EASY))
        while (state.phase == HeartsPhase.PASSING) {
            state = HeartsEngine.applyAction(state, HeartsEngine.legalActions(state).first())
        }
        assertTrue(HeartsBoardInput.displayedTrick(state).isEmpty())
        val plays = List(HeartsRules.PLAYER_COUNT) {
            val action = HeartsEngine.legalActions(state).first() as HeartsAction.Play
            val play = HeartsPlayedCard(state.turn, action.card)
            state = HeartsEngine.applyAction(state, action)
            play
        }
        assertTrue(state.trick.isEmpty())
        assertEquals(plays, HeartsBoardInput.displayedTrick(state))

        val lead = HeartsEngine.legalActions(state).first() as HeartsAction.Play
        val newTrick = listOf(HeartsPlayedCard(state.turn, lead.card))
        state = HeartsEngine.applyAction(state, lead)
        assertEquals(newTrick, HeartsBoardInput.displayedTrick(state))
    }

    @Test
    fun passDirectionRotatesLeftRightAcrossHoldAcrossRounds() {
        assertEquals(HeartsPassDirection.LEFT, HeartsBoardInput.passDirection(0))
        assertEquals(HeartsPassDirection.RIGHT, HeartsBoardInput.passDirection(1))
        assertEquals(HeartsPassDirection.ACROSS, HeartsBoardInput.passDirection(2))
        assertEquals(HeartsPassDirection.HOLD, HeartsBoardInput.passDirection(3))
        assertEquals(HeartsPassDirection.LEFT, HeartsBoardInput.passDirection(4))
    }

    @Test
    fun seatIdsMapToNamedTablePositions() {
        assertEquals(HeartsSeat.YOU, HeartsBoardInput.seat(0))
        assertEquals(HeartsSeat.LEFT, HeartsBoardInput.seat(1))
        assertEquals(HeartsSeat.ACROSS, HeartsBoardInput.seat(2))
        assertEquals(HeartsSeat.RIGHT, HeartsBoardInput.seat(3))
    }
}
