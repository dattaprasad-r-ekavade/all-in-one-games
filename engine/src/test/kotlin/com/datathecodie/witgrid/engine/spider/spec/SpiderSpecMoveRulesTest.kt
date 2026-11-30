package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Independent spec tests for plan 17.3 (Spider Solitaire) move rules.
 * Every layout is hand-made; expected results follow the plan text, not the implementation.
 */
class SpiderSpecMoveRulesTest {
    private val puzzle = SpiderPuzzle(
        bankId = "sp-spec-moves",
        pack = Pack.HARD,
        difficulty = "d3",
        seed = 11L,
    )

    /** Builds a 10-column tableau; the columns not given are empty. */
    private fun stateWith(vararg columns: List<Card>): SpiderState {
        val tableau: List<List<Card>> = columns.toList() + List(10 - columns.size) { emptyList<Card>() }
        return SpiderState(
            puzzle = puzzle,
            tableau = tableau,
            completedRuns = emptyList(),
            stock = emptyList(),
        )
    }

    private fun ranksOf(column: List<Card>): List<Int> = column.map { it.rank }

    @Test
    fun sameSuitDescendingFaceUpRunMovesOntoOneHigherCard() {
        // Fixture: column 0 holds a face-down 4C, then the run 9H 8H 7H (all face up).
        // Column 1 holds 10S. The run starts at index 1 and is same-suit, descending, face up,
        // and its top card 9H is one rank below 10S, so the whole run moves.
        val state = stateWith(
            listOf(Card(4, Suit.CLUBS, false), Card(9, Suit.HEARTS, true), Card(8, Suit.HEARTS, true), Card(7, Suit.HEARTS, true)),
            listOf(Card(10, Suit.SPADES, true)),
        )

        val after = SpiderEngine.applyAction(
            state,
            SpiderAction.CardMove(fromColumn = 0, cardIndex = 1, toColumn = 1),
        )

        assertEquals(listOf(10, 9, 8, 7), ranksOf(after.tableau[1]))
        assertEquals(listOf(Suit.SPADES, Suit.HEARTS, Suit.HEARTS, Suit.HEARTS), after.tableau[1].map { it.suit })
        assertEquals(listOf(4), ranksOf(after.tableau[0]))
    }

    @Test
    fun singleCardOntoOneHigherCardOfAnySuitIsLegal() {
        // Fixture: 9H on column 0. For each suit, a single 10 of that suit sits on column 1.
        // Plan: a card goes onto a card one rank higher, whatever the suit.
        for (targetSuit in Suit.entries) {
            val state = stateWith(
                listOf(Card(9, Suit.HEARTS, true)),
                listOf(Card(10, targetSuit, true)),
            )

            val after = SpiderEngine.applyAction(
                state,
                SpiderAction.CardMove(fromColumn = 0, toColumn = 1),
            )

            assertEquals(listOf(10, 9), ranksOf(after.tableau[1]), "9H onto 10$targetSuit")
            assertEquals(emptyList<Card>(), after.tableau[0])
        }
    }

    @Test
    fun anySingleCardOrSameSuitRunMovesOntoEmptyColumn() {
        // Fixture A: a single 6S (top of column 0) moves to empty column 1. Any rank is allowed.
        val singleState = stateWith(
            listOf(Card(3, Suit.CLUBS, true), Card(6, Suit.SPADES, true)),
        )
        val singleAfter = SpiderEngine.applyAction(
            singleState,
            SpiderAction.CardMove(fromColumn = 0, toColumn = 1),
        )
        assertEquals(listOf(6), ranksOf(singleAfter.tableau[1]))
        assertEquals(listOf(3), ranksOf(singleAfter.tableau[0]))

        // Fixture B: the same-suit run 9H 8H moves to empty column 1. A run may move to an empty column.
        val runState = stateWith(
            listOf(Card(9, Suit.HEARTS, true), Card(8, Suit.HEARTS, true)),
        )
        val runAfter = SpiderEngine.applyAction(
            runState,
            SpiderAction.CardMove(fromColumn = 0, cardIndex = 0, toColumn = 1),
        )
        assertEquals(listOf(9, 8), ranksOf(runAfter.tableau[1]))
        assertEquals(emptyList<Card>(), runAfter.tableau[0])
    }

    @Test
    fun mixedSuitRunCannotMove() {
        // Fixture: 9H then 8S is a run only by rank, not by suit. 10H would accept 9H on top,
        // so only the suit rule stops the move.
        val state = stateWith(
            listOf(Card(9, Suit.HEARTS, true), Card(8, Suit.SPADES, true)),
            listOf(Card(10, Suit.HEARTS, true)),
        )

        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(state, SpiderAction.CardMove(fromColumn = 0, cardIndex = 0, toColumn = 1))
        }
    }

    @Test
    fun cardOfWrongRankCannotMove() {
        // Fixture A: 8H onto 10H. Two ranks apart, so illegal.
        val twoApart = stateWith(
            listOf(Card(8, Suit.HEARTS, true)),
            listOf(Card(10, Suit.HEARTS, true)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(twoApart, SpiderAction.CardMove(fromColumn = 0, toColumn = 1))
        }

        // Fixture B: 9S onto 9H. Same rank is not one higher, so illegal.
        val sameRank = stateWith(
            listOf(Card(9, Suit.SPADES, true)),
            listOf(Card(9, Suit.HEARTS, true)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(sameRank, SpiderAction.CardMove(fromColumn = 0, toColumn = 1))
        }
    }

    @Test
    fun faceDownCardCannotMove() {
        // Fixture: 7H is face down and would fit on 8H. Only face-up cards may move.
        val faceDownSingle = stateWith(
            listOf(Card(7, Suit.HEARTS, false)),
            listOf(Card(8, Suit.HEARTS, true)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(faceDownSingle, SpiderAction.CardMove(fromColumn = 0, toColumn = 1))
        }

        // Fixture B: the run starts on a face-down 8H, so the run is not a face-up run.
        val faceDownStart = stateWith(
            listOf(Card(8, Suit.HEARTS, false), Card(7, Suit.HEARTS, true)),
            listOf(Card(9, Suit.HEARTS, true)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(faceDownStart, SpiderAction.CardMove(fromColumn = 0, cardIndex = 0, toColumn = 1))
        }
    }

    @Test
    fun emptySourceAndSameColumnMovesAreRejected() {
        // Fixture: column 0 is empty, so there is no card to move. Column 1 holds 9H.
        val state = stateWith(
            emptyList(),
            listOf(Card(9, Suit.HEARTS, true)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(state, SpiderAction.CardMove(fromColumn = 0, toColumn = 1))
        }
        // Moving 9H onto its own column is not a move.
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(state, SpiderAction.CardMove(fromColumn = 1, toColumn = 1))
        }
    }

    @Test
    fun completingKToAceSameSuitRunRemovesItAndTurnsNewTopFaceUp() {
        // Fixture: column 0 is a face-down 9H with K..2 of spades (face up) on top.
        // Column 1 holds AS alone. Moving AS onto 2S finishes a K..A spade run.
        val kToTwo = (13 downTo 2).map { Card(it, Suit.SPADES, true) }
        val state = stateWith(
            listOf(Card(9, Suit.HEARTS, false)) + kToTwo,
            listOf(Card(1, Suit.SPADES, true)),
        )

        val after = SpiderEngine.applyAction(state, SpiderAction.CardMove(fromColumn = 1, toColumn = 0))

        // The run leaves the tableau; the 9H under it is now the top card and is face up.
        assertEquals(listOf(9), ranksOf(after.tableau[0]))
        assertEquals(true, after.tableau[0].last().faceUp)
        assertEquals(emptyList<Card>(), after.tableau[1])
        assertEquals(listOf(Suit.SPADES), after.completedRuns)
    }
}
