package com.datathecodie.witgrid.games.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.games.cards.cardIndicesDrawnDuringDrag
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderBoardInputTest {
    @Test
    fun draggingRunLeavesCardsUnderItDrawnInTheSourceColumn() {
        assertEquals(0 until 3, cardIndicesDrawnDuringDrag(cardCount = 7, draggedFromIndex = 3))
    }

    @Test
    fun tappingSourceAndDestinationCompletesFixtureAndWins() {
        val descendingRun = (13 downTo 1).map { Card(it, Suit.SPADES, faceUp = true) }
        val state = state(
            tableau = columns(descendingRun, emptyList()),
            completedRuns = List(7) { Suit.SPADES },
        )
        val selected = SpiderBoardInput.tap(state, null, SpiderHit.Tableau(0, 0))
        assertEquals(SpiderSelection(0, 0), selected.selection)
        assertEquals(SpiderTapFeedback.SELECTED, selected.feedback)
        assertTrue(SpiderBoardInput.isLegalDestination(state, selected.selection, SpiderHit.Tableau(1, null)))

        val moved = SpiderBoardInput.tap(state, selected.selection, SpiderHit.Tableau(1, null))
        assertEquals(SpiderAction.CardMove(0, 0, 1), moved.action)
        assertEquals(SpiderTapFeedback.MOVED, moved.feedback)
        val won = SpiderEngine.applyAction(state, moved.action!!)

        assertTrue(SpiderEngine.isWon(won.puzzle, won))
        assertFalse(SpiderEngine.isLost(won.puzzle, won))
        assertEquals(8, won.completedRunCount)
        assertNull(SpiderBoardInput.tap(won, null, SpiderHit.Stock).action)
    }

    @Test
    fun stockDealsOnlyWhenEveryColumnHasCards() {
        val deal = state(
            tableau = columns(*List(10) { listOf(Card(7, Suit.HEARTS, faceUp = true)) }.toTypedArray()),
            stock = List(10) { Card(6, Suit.HEARTS) },
        )
        val tap = SpiderBoardInput.tap(deal, null, SpiderHit.Stock)
        assertEquals(SpiderAction.DealRow, tap.action)

        val emptyColumn = deal.copy(tableau = columns(emptyList()))
        assertNull(SpiderBoardInput.tap(emptyColumn, null, SpiderHit.Stock).action)
    }

    @Test
    fun tappingTheLowerCardOfARunSelectsOnlyThatSuffix() {
        val state = state(
            tableau = columns(
                listOf(Card(13, Suit.SPADES, true), Card(12, Suit.SPADES, true)),
                listOf(Card(13, Suit.HEARTS, true)),
            ),
        )
        val queen = SpiderBoardInput.tap(state, null, SpiderHit.Tableau(0, 1))
        assertEquals(SpiderSelection(0, 1), queen.selection)
        assertEquals(
            SpiderAction.CardMove(0, 1, 1),
            SpiderBoardInput.dragMove(state, queen.selection, SpiderHit.Tableau(1, 0)),
        )

        val king = SpiderBoardInput.tap(state, null, SpiderHit.Tableau(0, 0))
        assertEquals(SpiderSelection(0, 0), king.selection)
        assertNull(SpiderBoardInput.dragMove(state, king.selection, SpiderHit.Tableau(1, 0)))
    }

    @Test
    fun accessibilityCanSelectEachMovableSuffixInAColumn() {
        val pile = listOf(
            Card(9, Suit.SPADES, true),
            Card(8, Suit.SPADES, true),
            Card(7, Suit.SPADES, true),
        )

        assertEquals(listOf(0, 1, 2), SpiderBoardInput.selectableRunBases(pile))
    }

    private fun columns(vararg piles: List<Card>): List<List<Card>> =
        List(10) { index -> piles.getOrNull(index) ?: emptyList() }

    private fun state(
        tableau: List<List<Card>> = columns(),
        completedRuns: List<Suit> = emptyList(),
        stock: List<Card> = emptyList(),
    ) = SpiderState(
        puzzle = SpiderPuzzle(bankId = "sp-test", pack = Pack.EASY, difficulty = "d1", seed = 1L),
        tableau = tableau,
        completedRuns = completedRuns,
        stock = stock,
    )
}
