package com.datathecodie.witgrid.games.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellBoardInputTest {
    @Test
    fun foundationMovesFromTheBoardWinTheFixture() {
        val puzzle = FreeCellPuzzle("fc-board-test", Pack.EASY, "fixture", 1L)
        var state = nearlyWonState(puzzle)
        var selection: FreeCellSelection? = null

        for ((column, suit) in Suit.entries.withIndex()) {
            val select = FreeCellBoardInput.tap(state, selection, FreeCellHit.Tableau(column, 0))
            assertEquals(FreeCellTapFeedback.SELECTED, select.feedback)
            selection = select.selection
            assertNull(select.action)

            val send = FreeCellBoardInput.tap(state, selection, FreeCellHit.Foundation(suit))
            assertEquals(CardMove.TableauToFoundation(column), send.action)
            assertEquals(FreeCellTapFeedback.MOVED, send.feedback)
            state = FreeCellEngine.applyAction(state, send.action!!)
            selection = null
        }

        assertTrue(FreeCellEngine.isWon(puzzle, state))
        assertEquals(52, state.totalFoundationCards)
    }

    @Test
    fun tableauRunMovesIntoFreeCellAndThenOntoATableau() {
        val puzzle = FreeCellPuzzle("fc-run-test", Pack.EASY, "fixture", 2L)
        val run = listOf(Card(7, Suit.CLUBS, true), Card(6, Suit.HEARTS, true))
        val state = FreeCellState(
            puzzle = puzzle,
            tableau = listOf(run) + List(7) { emptyList<Card>() },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { emptyList() },
        )
        val chosen = FreeCellBoardInput.tap(state, null, FreeCellHit.Tableau(0, 0)).selection
        assertEquals(FreeCellSelection.Tableau(0, 0), chosen)
        assertNull(FreeCellBoardInput.dragMove(state, chosen, FreeCellHit.FreeCell(0)))

        val single = FreeCellBoardInput.tap(state, null, FreeCellHit.Tableau(0, 1)).selection
        val toFreeCell = FreeCellBoardInput.tap(state, single, FreeCellHit.FreeCell(0)).action
        assertEquals(CardMove.TableauToFreeCell(0, 0), toFreeCell)
        val afterFreeCell = FreeCellEngine.applyAction(state, toFreeCell!!)
        assertEquals(Card(6, Suit.HEARTS, true), afterFreeCell.freeCells[0])

        val freeCellSelection = FreeCellBoardInput.tap(afterFreeCell, null, FreeCellHit.FreeCell(0)).selection
        val toTableau = FreeCellBoardInput.tap(afterFreeCell, freeCellSelection, FreeCellHit.Tableau(1, null)).action
        assertEquals(CardMove.FreeCellToTableau(0, 1), toTableau)
        val next = FreeCellEngine.applyAction(afterFreeCell, toTableau!!)
        assertEquals(Card(6, Suit.HEARTS, true), next.tableau[1].single())
        assertFalse(FreeCellEngine.isWon(puzzle, next))
    }

    @Test
    fun eachRunSuffixCanBeSelectedAndTheTopCardCanReachItsFoundation() {
        val puzzle = FreeCellPuzzle("fc-suffix", Pack.EASY, "fixture", 4L)
        val pile = listOf(Card(2, Suit.CLUBS, true), Card(1, Suit.HEARTS, true))
        val state = FreeCellState(
            puzzle = puzzle,
            tableau = listOf(pile) + List(7) { emptyList() },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { emptyList() },
        )
        assertEquals(listOf(1, 0), FreeCellBoardInput.legalSuffixes(pile))

        val both = FreeCellSelection.Tableau(0, 0)
        assertNull(FreeCellBoardInput.tap(state, both, FreeCellHit.Foundation(Suit.HEARTS)).action)
        val ace = FreeCellSelection.Tableau(0, 1)
        assertEquals(
            CardMove.TableauToFoundation(0),
            FreeCellBoardInput.tap(state, ace, FreeCellHit.Foundation(Suit.HEARTS)).action,
        )
    }

    @Test
    fun faceDownFreeCellDoesNotEmitAFoundationMove() {
        val puzzle = FreeCellPuzzle("fc-facedown", Pack.EASY, "fixture", 5L)
        val state = FreeCellState(
            puzzle = puzzle,
            tableau = List(8) { emptyList() },
            freeCells = listOf(Card(1, Suit.HEARTS, false), null, null, null),
            foundations = Suit.entries.associateWith { emptyList() },
        )
        assertNull(FreeCellBoardInput.tap(state, null, FreeCellHit.FreeCell(0)).selection)
        val forced = FreeCellSelection.FreeCell(0)
        assertNull(FreeCellBoardInput.tap(state, forced, FreeCellHit.Foundation(Suit.HEARTS)).action)
    }

    private fun nearlyWonState(puzzle: FreeCellPuzzle): FreeCellState {
        val foundations = Suit.entries.associateWith { suit ->
            (1..12).map { rank -> Card(rank, suit, true) }
        }
        val tableau = Suit.entries.map { suit -> listOf(Card(13, suit, true)) } + List(4) { emptyList() }
        return FreeCellState(
            puzzle = puzzle,
            tableau = tableau,
            freeCells = List(4) { null },
            foundations = foundations,
        )
    }
}
