package com.datathecodie.witgrid.engine.freecell.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellDeal
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellRules
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Deal shape, determinism, start-of-level flags, and codec round trips (plan 17.3, FreeCell).
 */
class FreeCellSpecDealCodecTest {
    private val puzzle = FreeCellPuzzle(
        bankId = "fc-spec-deal-1",
        pack = Pack.MEDIUM,
        difficulty = "d2",
        seed = 11L,
    )

    @Test
    fun dealIsEightColumnsOfSevenSevenSevenSevenSixSixSixSix() {
        // Plan: 8 columns, 52 cards. The first four columns get 7 cards, the last four get 6.
        for (seed in 1L..5L) {
            val state = FreeCellEngine.initialState(puzzle.copy(seed = seed))
            assertEquals(8, state.tableau.size, "seed $seed")
            assertEquals(listOf(7, 7, 7, 7, 6, 6, 6, 6), state.tableau.map { it.size }, "seed $seed")
        }
    }

    @Test
    fun everyDealtCardIsFaceUpAndAll52CardsAreDistinct() {
        for (seed in 1L..5L) {
            val state = FreeCellEngine.initialState(puzzle.copy(seed = seed))
            val allCards = state.tableau.flatten()
            assertEquals(52, allCards.size, "seed $seed")
            assertTrue(allCards.all { it.faceUp }, "seed $seed: every card must be face up")
            assertEquals(52, allCards.map { it.rank to it.suit }.toSet().size, "seed $seed: no duplicate cards")
            assertEquals(52, FreeCellRules.totalCardCount(state), "seed $seed")
        }
    }

    @Test
    fun dealStartsWithEmptyFreeCellsAndFoundations() {
        val state = FreeCellEngine.initialState(puzzle)
        assertEquals(4, state.freeCells.size)
        assertTrue(state.freeCells.all { it == null })
        assertEquals(0, state.totalFoundationCards)
        assertTrue(state.foundations.values.all { it.isEmpty() })
        assertEquals(0, state.emptyTableauColumnCount)
        assertEquals(0, state.moveCount)
        assertNull(state.previousState)
    }

    @Test
    fun levelStartIsNeitherWonNorLost() {
        // isLost must be false at deal start (PlayEngine contract). A fresh deal is not won either.
        val state = FreeCellEngine.initialState(puzzle)
        assertFalse(FreeCellEngine.isLost(puzzle, state))
        assertFalse(FreeCellEngine.isWon(puzzle, state))
        assertFalse(FreeCellEngine.isLost(puzzle, FreeCellDeal.deal(puzzle)))
    }

    @Test
    fun sameSeedGivesTheSameDeal() {
        val first = FreeCellEngine.initialState(puzzle)
        val second = FreeCellEngine.initialState(puzzle)
        assertEquals(first.tableau, second.tableau)
        assertEquals(first, second)

        // A different seed gives a different deal.
        val otherSeed = FreeCellEngine.initialState(puzzle.copy(seed = 12L))
        assertNotEquals(first.tableau, otherSeed.tableau)
    }

    @Test
    fun puzzleLineRoundTripsThroughTheEngine() {
        val line = FreeCellEngine.encodePuzzle(puzzle)
        assertEquals(puzzle, FreeCellEngine.decodePuzzle(line))
    }

    @Test
    fun stateRoundTripKeepsPreviousStateAfterOneMove() {
        // Hand-made start: column 0 = [9S, 4H], column 1 = [10H]. Moving 4H into free cell 0 is legal.
        val before = FreeCellState(
            puzzle = puzzle,
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(card(9, Suit.SPADES), card(4, Suit.HEARTS))
                    1 -> listOf(card(10, Suit.HEARTS))
                    else -> emptyList()
                }
            },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { emptyList<Card>() },
        )
        val after = FreeCellEngine.applyAction(before, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))

        val decoded = FreeCellEngine.decodeState(FreeCellEngine.encodeState(after))
        assertEquals(after, decoded)

        // equals ignores previousState, so assert it explicitly.
        val previous = decoded.previousState
        assertNotNull(previous)
        assertEquals(before.tableau, previous!!.tableau)
        assertEquals(before.freeCells, previous.freeCells)
        assertEquals(before.foundations, previous.foundations)
        assertEquals(before.moveCount, previous.moveCount)
    }

    @Test
    fun stateRoundTripKeepsThePreviousPositionAfterASecondMove() {
        // Second move: 4H from free cell 0 to free cell 1. The saved previous position must be the state after the first move.
        val before = FreeCellState(
            puzzle = puzzle,
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(card(9, Suit.SPADES), card(4, Suit.HEARTS))
                    1 -> listOf(card(10, Suit.HEARTS))
                    else -> emptyList()
                }
            },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { emptyList<Card>() },
        )
        val afterFirst = FreeCellEngine.applyAction(before, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))
        val afterSecond = FreeCellEngine.applyAction(afterFirst, CardMove.FreeCellToFreeCell(fromIndex = 0, toIndex = 1))
        assertEquals(listOf(null, card(4, Suit.HEARTS), null, null), afterSecond.freeCells)

        val decoded = FreeCellEngine.decodeState(FreeCellEngine.encodeState(afterSecond))
        assertEquals(afterSecond, decoded)

        val previous = decoded.previousState
        assertNotNull(previous)
        assertEquals(afterFirst.tableau, previous!!.tableau)
        assertEquals(afterFirst.freeCells, previous.freeCells)
        assertEquals(afterFirst.moveCount, previous.moveCount)
    }

    private fun card(rank: Int, suit: Suit): Card = Card(rank, suit, true)
}
