package com.datathecodie.witgrid.engine.dotsboxes.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DotsBoxesSpecRulesTest {
    @Test
    fun undrawnEdgeIsLegalAndDrawnEdgeIsNot() {
        // Expected: every edge of a 4x4 board starts undrawn, so H(0,0) is legal; 40 edges in total.
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY))
        assertTrue(DotsBoxesEngine.legalActions(initial).contains(horizontal(0, 0)))
        assertEquals(40, DotsBoxesEngine.legalActions(initial).size)

        // Expected: after H(0,0) is drawn it is no longer legal (39 left), and drawing it again throws.
        val afterFirst = DotsBoxesEngine.applyAction(initial, horizontal(0, 0))
        assertFalse(DotsBoxesEngine.legalActions(afterFirst).contains(horizontal(0, 0)))
        assertEquals(39, DotsBoxesEngine.legalActions(afterFirst).size)
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(afterFirst, horizontal(0, 0))
        }
    }

    @Test
    fun edgesOutsideTheBoardAreIllegal() {
        // Expected: a 4x4 board has columns 0..3 on horizontal rows and rows 0..3 on vertical columns.
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY))
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(initial, horizontal(0, 4))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(initial, vertical(4, 0))
        }
    }

    @Test
    fun lineThatCompletesNoBoxPassesTheTurn() {
        // Expected: the human's first line completes nothing, so the computer (id 1) is to move and no box is owned.
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY))
        assertEquals(0, DotsBoxesEngine.sideToMove(initial)?.id)
        val afterFirst = DotsBoxesEngine.applyAction(initial, horizontal(0, 0))
        assertEquals(1, DotsBoxesEngine.sideToMove(afterFirst)?.id)
        assertTrue(afterFirst.boxOwners.all { it == 0 })
    }

    @Test
    fun threeSidesDoNotScoreAndPassTheTurn() {
        // Expected: after H(0,0), H(1,0) and V(0,0) box 0 has three sides; it is not complete, so no owner and the turn passes.
        val state = playLines(
            DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY)),
            horizontal(0, 0),
            horizontal(1, 0),
            vertical(0, 0),
        )
        assertTrue(state.boxOwners.all { it == 0 })
        assertEquals(1, DotsBoxesEngine.sideToMove(state)?.id)
    }

    @Test
    fun completingABoxScoresForTheMoverAndTheMoverMovesAgain() {
        // Expected: the human draws the fourth side of box 0 (seventh line), so box 0 goes to the human
        // (owner 1) and the human is still to move. Earlier lines complete no box.
        val beforeLast = playLines(
            DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY)),
            horizontal(0, 0),
            horizontal(1, 0),
            vertical(0, 0),
            horizontal(0, 3),
            vertical(0, 4),
            horizontal(4, 0),
        )
        assertEquals(0, DotsBoxesEngine.sideToMove(beforeLast)?.id)
        val completed = DotsBoxesEngine.applyAction(beforeLast, vertical(0, 1))
        assertEquals(1, completed.boxOwners[0])
        assertEquals(1, completed.boxOwners.count { it == 1 })
        assertEquals(0, DotsBoxesEngine.sideToMove(completed)?.id)
    }

    @Test
    fun computerCompletingABoxAlsoMovesAgain() {
        // Expected: the computer completes box 0 with V(0,1) and keeps the move (id 1); the box is owned by the computer (owner 2).
        val beforeLast = playLines(
            DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY)),
            horizontal(0, 0),
            horizontal(1, 0),
            vertical(0, 0),
        )
        assertEquals(1, DotsBoxesEngine.sideToMove(beforeLast)?.id)
        val completed = DotsBoxesEngine.applyAction(beforeLast, vertical(0, 1))
        assertEquals(2, completed.boxOwners[0])
        assertEquals(1, DotsBoxesEngine.sideToMove(completed)?.id)
    }

    @Test
    fun oneLineCompletingTwoBoxesScoresBoth() {
        // Expected: box 0 is top, bottom and left; box 1 is top, bottom and right. The human draws the
        // shared edge V(0,1) (seventh line), completing both boxes, so both go to the human and the human moves again.
        val beforeShared = playLines(
            DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY)),
            horizontal(0, 0),
            horizontal(1, 0),
            vertical(0, 0),
            horizontal(0, 1),
            horizontal(1, 1),
            vertical(0, 2),
        )
        assertTrue(beforeShared.boxOwners.all { it == 0 })
        val completed = DotsBoxesEngine.applyAction(beforeShared, vertical(0, 1))
        assertEquals(1, completed.boxOwners[0])
        assertEquals(1, completed.boxOwners[1])
        assertEquals(2, completed.boxOwners.count { it == 1 })
        assertEquals(0, DotsBoxesEngine.sideToMove(completed)?.id)
    }

    @Test
    fun gameEndsWhenEveryEdgeIsDrawnOnAFourByFourBoard() {
        // Expected: 40 lines are drawn (2 * 4 * 5), every one of the 16 boxes is owned, no legal action remains
        // and no one is to move.
        val start = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(3L, Pack.EASY))
        val (end, decisions) = playFirstLegalUntilEnd(start, limit = 40)
        assertEquals(40, decisions)
        assertTrue(end.boxOwners.none { it == 0 })
        assertTrue(DotsBoxesEngine.legalActions(end).isEmpty())
        assertNull(DotsBoxesEngine.sideToMove(end))
    }

    @Test
    fun gameEndsWhenEveryEdgeIsDrawnOnAFiveByFiveBoard() {
        // Expected: 60 lines (2 * 5 * 6), all 25 boxes owned at the end.
        val start = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(3L, Pack.MEDIUM))
        val (end, decisions) = playFirstLegalUntilEnd(start, limit = 60)
        assertEquals(60, decisions)
        assertTrue(end.boxOwners.none { it == 0 })
        assertNull(DotsBoxesEngine.sideToMove(end))
    }

    @Test
    fun gameEndsWhenEveryEdgeIsDrawnOnASixBySixBoard() {
        // Expected: all 84 edges (2 * 6 * 7) are drawn once, every box is owned, and no one is to move.
        val start = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(3L, Pack.EXPERT))
        val (end, decisions) = playFirstLegalUntilEnd(start, limit = 84)
        assertEquals(84, decisions)
        assertEquals(84, end.turnCount)
        assertEquals(84, end.drawnEdges.count())
        assertTrue(end.boxOwners.all { it in 1..2 })
        assertTrue(DotsBoxesEngine.legalActions(end).isEmpty())
        assertNull(DotsBoxesEngine.sideToMove(end))
    }

    @Test
    fun boardSizePerPackAndBoundsOfTheMatchDefinition() {
        // Expected per plan 17.4 and the code's pack table: Easy 4x4, Medium 5x5, Hard 5x5, Expert 6x6.
        assertEquals(4, DotsBoxesEngine.newMatch(1L, Pack.EASY).boxRows)
        assertEquals(5, DotsBoxesEngine.newMatch(1L, Pack.MEDIUM).boxRows)
        assertEquals(5, DotsBoxesEngine.newMatch(1L, Pack.HARD).boxRows)
        assertEquals(6, DotsBoxesEngine.newMatch(1L, Pack.EXPERT).boxRows)

        // Expected: boards from 4x4 to 6x6 boxes are accepted; 3x3 and 7x7 are not.
        assertEquals(4, DotsBoxesMatch(1L, Pack.EASY, 4).boxRows)
        assertEquals(6, DotsBoxesMatch(1L, Pack.EASY, 6).boxRows)
        assertThrows(IllegalArgumentException::class.java) { DotsBoxesMatch(1L, Pack.EASY, 3) }
        assertThrows(IllegalArgumentException::class.java) { DotsBoxesMatch(1L, Pack.EASY, 7) }
    }

    @Test
    fun initialLineCountMatchesTheBoardSize() {
        // Expected: 2 * n * (n + 1) lines on an n x n board: 40 for 4x4, 60 for 5x5, 84 for 6x6.
        for ((pack, lines) in listOf(Pack.EASY to 40, Pack.MEDIUM to 60, Pack.EXPERT to 84)) {
            val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, pack))
            assertEquals(lines, DotsBoxesEngine.legalActions(state).size)
        }
    }

    @Test
    fun illegalActionsAreRejectedAfterTheGameEnds() {
        // Expected: once every edge is drawn, any line (even one that was never drawn before) throws.
        val start = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(3L, Pack.EASY))
        val (end, _) = playFirstLegalUntilEnd(start, limit = 40)
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(end, horizontal(0, 0))
        }
    }
}
