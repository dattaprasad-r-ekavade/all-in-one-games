package com.datathecodie.witgrid.engine.sliding.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingPuzzle
import com.datathecodie.witgrid.engine.sliding.SlidingRules
import com.datathecodie.witgrid.engine.sliding.SlidingState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Hand-made boards from the plan 17.3 rule: a tile slides into the blank only when it
// shares an edge with the blank. Cells are numbered row by row from 0, the blank is 0.
class SlidingBoardSpecTest {
    private val goal3 = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)

    // Blank in the centre (cell 4). Cells 1, 3, 5, 7 share an edge with it.
    // Cells 0, 2, 6, 8 touch it only at a corner (diagonal).
    private val centreGap3 = listOf(1, 2, 3, 4, 0, 5, 6, 7, 8)

    // Blank in the top-left corner (cell 0). Only cells 1 and 3 share an edge with it.
    private val cornerGap3 = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8)

    // One slide from goal: tile 8 at cell 8 slides left into the blank at cell 7.
    private val oneSlide3 = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8)

    // Goal with tiles 7 and 8 swapped. Two tiles swapped is never solvable.
    private val swappedPair3 = listOf(1, 2, 3, 4, 5, 6, 8, 7, 0)

    private fun puzzle3(tiles: List<Int>): SlidingPuzzle = SlidingPuzzle(
        bankId = "sl-spec-board",
        pack = Pack.EASY,
        difficulty = "d1",
        size = 3,
        initialTiles = tiles,
    )

    @Test
    fun tilesNextToTheBlankSlideIntoIt() {
        // Expected: the tile moves into the blank, and the blank moves to the tile's old cell.
        assertEquals(listOf(1, 0, 3, 4, 2, 5, 6, 7, 8), SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 1)))
        assertEquals(listOf(1, 2, 3, 0, 4, 5, 6, 7, 8), SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 3)))
        assertEquals(listOf(1, 2, 3, 4, 5, 0, 6, 7, 8), SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 5)))
        assertEquals(listOf(1, 2, 3, 4, 7, 5, 6, 0, 8), SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 7)))
    }

    @Test
    fun cornerBlankHasOnlyTwoMovableTiles() {
        // Expected: from corner cell 0 only the tiles at cells 1 and 3 can move.
        assertEquals(listOf(1, 0, 2, 3, 4, 5, 6, 7, 8), SlidingRules.applySlide(cornerGap3, 3, SlideTile(cell = 1)))
        assertEquals(listOf(3, 1, 2, 0, 4, 5, 6, 7, 8), SlidingRules.applySlide(cornerGap3, 3, SlideTile(cell = 3)))
    }

    @Test
    fun diagonalTileCannotSlide() {
        // Expected: cell 0 touches the centre blank only diagonally, so the slide is rejected.
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.applyAction(
                SlidingState(puzzle3(centreGap3), centreGap3, moveCount = 0),
                SlideTile(cell = 8),
            )
        }
    }

    @Test
    fun tileTwoCellsAwayCannotSlide() {
        // Expected: cell 2 is in the same row as the corner blank but not next to it.
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(cornerGap3, 3, SlideTile(cell = 2))
        }
    }

    @Test
    fun blankCellCannotSlide() {
        // Expected: the blank itself is not a tile, so it cannot be chosen.
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 4))
        }
    }

    @Test
    fun cellOutsideTheBoardCannotSlide() {
        // Expected: cells -1 and 9 do not exist on a 3x3 board.
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = -1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(centreGap3, 3, SlideTile(cell = 9))
        }
    }

    @Test
    fun goalOrderIsWonAtEverySize() {
        // Expected: tiles in order with the blank last is the win, for 3x3 and the 6x6 Expert size.
        assertTrue(SlidingRules.isWon(3, goal3))
        assertTrue(SlidingRules.isWon(6, goalBoard(6)))
    }

    @Test
    fun solvedOrderIsWonThroughTheEngine() {
        // Expected: one legal slide from the one-slide fixture reaches the goal, and the level is won.
        val puzzle = puzzle3(oneSlide3)
        val started = SlidingEngine.initialState(puzzle)
        val won = SlidingEngine.applyAction(started, SlideTile(cell = 8))
        assertTrue(SlidingEngine.isWon(puzzle, won))
        assertTrue(SlidingRules.isWon(3, won.tiles))
    }

    @Test
    fun boardsOtherThanGoalAreNotWon() {
        // Expected: one slide short of the goal is not a win; neither is a blank in a corner or a swapped pair.
        assertFalse(SlidingRules.isWon(3, oneSlide3))
        assertFalse(SlidingRules.isWon(3, cornerGap3))
        assertFalse(SlidingRules.isWon(3, swappedPair3))
        assertFalse(SlidingEngine.isWon(puzzle3(oneSlide3), SlidingEngine.initialState(puzzle3(oneSlide3))))
    }

    @Test
    fun levelDoesNotReportLostAtDealStart() {
        // Expected: a freshly dealt level is never lost, because there is no fail state in this game.
        for (tiles in listOf(oneSlide3, centreGap3, cornerGap3)) {
            val puzzle = puzzle3(tiles)
            assertFalse(SlidingEngine.isLost(puzzle, SlidingEngine.initialState(puzzle)))
        }
    }

    @Test
    fun swappedPairIsNeverSolvable() {
        // Expected: swapping two tiles of the goal is an odd permutation with the blank in place, so no solution.
        assertFalse(SlidingRules.isSolvable(3, swappedPair3))
        assertFalse(isWinnableByParity(3, swappedPair3))
    }

    @Test
    fun swappedPairIsNeverSolvableAtSizeSix() {
        // Expected: at 6x6 the two last tiles swapped, blank in the bottom row, is unsolvable.
        val swapped6 = (1..33).toList() + listOf(35, 34, 0)
        assertFalse(SlidingRules.isSolvable(6, swapped6))
        assertFalse(isWinnableByParity(6, swapped6))
    }

    @Test
    fun oneSlideFromGoalIsSolvable() {
        // Expected: a single legal slide away from the goal is always solvable.
        assertTrue(SlidingRules.isSolvable(3, oneSlide3))
        assertTrue(isWinnableByParity(3, oneSlide3))
    }

    @Test
    fun sixBySixEdgeBlankInCornerFollowsTheSameRules() {
        // Expected: the 6x6 blank at the bottom-right corner (cell 35) moves only the tiles at cells 34 and 29.
        val goal6 = goalBoard(6)
        assertEquals(
            (1..34).toList() + listOf(0, 35),
            SlidingRules.applySlide(goal6, 6, SlideTile(cell = 34)),
        )
        assertEquals(
            (1..29).toList() + listOf(0) + (31..35).toList() + listOf(30),
            SlidingRules.applySlide(goal6, 6, SlideTile(cell = 29)),
        )
    }

    @Test
    fun sixBySixIllegalSlidesAreRejected() {
        // Expected: cell 28 is diagonal to the corner blank, cell 33 is two cells away,
        // cell 35 is the blank, and cell 36 is off the board. All are rejected.
        val goal6 = goalBoard(6)
        for (illegalCell in listOf(28, 33, 35, 36)) {
            assertThrows(IllegalArgumentException::class.java) {
                SlidingRules.applySlide(goal6, 6, SlideTile(cell = illegalCell))
            }
        }
    }
}
