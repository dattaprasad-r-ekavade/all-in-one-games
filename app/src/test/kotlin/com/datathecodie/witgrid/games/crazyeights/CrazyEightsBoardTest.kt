package com.datathecodie.witgrid.games.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsMatch
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsBoardTest {
    @Test
    fun legalCardActionsPlayHandBuiltFixtureToTheEnd() {
        val match = CrazyEightsMatch(seed = 42L, strength = Pack.EASY)
        val hands = listOf(
            listOf(
                CrazyEightsCard(id = 0, suit = Suit.HEARTS, rank = 2),
                CrazyEightsCard(id = 5, suit = Suit.HEARTS, rank = 3),
            ),
            listOf(
                CrazyEightsCard(id = 1, suit = Suit.HEARTS, rank = 3),
                CrazyEightsCard(id = 6, suit = Suit.HEARTS, rank = 4),
            ),
            listOf(
                CrazyEightsCard(id = 2, suit = Suit.HEARTS, rank = 4),
                CrazyEightsCard(id = 7, suit = Suit.HEARTS, rank = 5),
            ),
            listOf(
                CrazyEightsCard(id = 3, suit = Suit.HEARTS, rank = 6),
                CrazyEightsCard(id = 8, suit = Suit.HEARTS, rank = 7),
            ),
        )
        var state = CrazyEightsState(
            match = match,
            hands = hands,
            stock = emptyList(),
            discard = listOf(CrazyEightsCard(id = 4, suit = Suit.HEARTS, rank = 5)),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )

        repeat(hands.size * 2) {
            val currentPlayer = state.currentPlayer
            val card = state.hands[currentPlayer].first()
            val action = CrazyEightsBoardInput.playAction(state, card.id)
            assertNotNull(action)
            state = CrazyEightsRules.applyAction(state, requireNotNull(action))
        }

        assertEquals(3, state.winner)
        assertTrue(CrazyEightsRules.isFinished(state))
        assertTrue(state.hands.all { it.isEmpty() })
        assertTrue(CrazyEightsRules.legalActions(state).isEmpty())
    }

    @Test
    fun wildCardRequiresAChosenSuitAndDrawIsAvailableOnlyWithoutAPlayableCard() {
        val state = CrazyEightsState(
            match = CrazyEightsMatch(seed = 7L, strength = Pack.EASY),
            hands = listOf(
                listOf(CrazyEightsCard(id = 8, suit = Suit.CLUBS, rank = 8)),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
            stock = emptyList(),
            discard = listOf(CrazyEightsCard(id = 5, suit = Suit.HEARTS, rank = 3)),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )

        assertFalse(CrazyEightsBoardInput.canDraw(state))
        assertEquals(
            CrazyEightsAction.Play(cardId = 8, chosenSuit = Suit.SPADES),
            CrazyEightsBoardInput.playAction(state, cardId = 8, chosenSuit = Suit.SPADES),
        )
        assertEquals(null, CrazyEightsBoardInput.playAction(state, cardId = 8))

        val noPlayState = state.copy(
            hands = listOf(
                listOf(CrazyEightsCard(id = 2, suit = Suit.CLUBS, rank = 2)),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
        )
        assertTrue(CrazyEightsBoardInput.canDraw(noPlayState))
    }
}
