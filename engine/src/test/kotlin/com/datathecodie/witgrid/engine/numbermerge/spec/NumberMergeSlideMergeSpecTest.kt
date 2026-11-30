package com.datathecodie.witgrid.engine.numbermerge.spec

import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Hand-checked slide and merge rules from plan 17.3 (Number Merge): a swipe slides tiles to the wall,
 * two equal tiles merge into their sum, and a tile merges at most once per swipe.
 * Every expected row below was worked out by hand from those rules.
 */
class NumberMergeSlideMergeSpecTest {
    @Test
    fun tileSlidesToLeftWallWhenNothingIsEqual() {
        // One tile with no equal neighbour: it travels to column 0 and stays a 2.
        val board = rowBoard(0, 0, 2, 0)
        assertEquals(listOf(2, 0, 0, 0), NumberMergeRules.swipe(board, NumberMergeAction.LEFT)[0])
    }

    @Test
    fun tileSlidesToRightWallWhenNothingIsEqual() {
        val board = rowBoard(2, 0, 0, 0)
        assertEquals(listOf(0, 0, 0, 2), NumberMergeRules.swipe(board, NumberMergeAction.RIGHT)[0])
    }

    @Test
    fun equalTilesMergeIntoTheirSum() {
        // 2 + 2 = 4 and 4 + 4 = 8. The gaps between the two tiles do not stop the merge.
        assertEquals(listOf(4, 0, 0, 0), NumberMergeRules.swipe(rowBoard(2, 2, 0, 0), NumberMergeAction.LEFT)[0])
        assertEquals(listOf(8, 0, 0, 0), NumberMergeRules.swipe(rowBoard(0, 4, 0, 4), NumberMergeAction.LEFT)[0])
    }

    @Test
    fun differentNeighboursNeverMerge() {
        // 2 and 4 are not equal, so nothing merges and the swipe changes nothing in this row.
        val board = rowBoard(2, 4, 0, 0)
        assertEquals(board, NumberMergeRules.swipe(board, NumberMergeAction.LEFT))
        assertEquals(listOf(4, 2, 4, 2), NumberMergeRules.swipe(rowBoard(4, 2, 4, 2), NumberMergeAction.LEFT)[0])
    }

    @Test
    fun tileMergesAtMostOncePerSwipe() {
        // Four 2s: the first pair merges, the second pair merges, and no 4 merges again into an 8.
        assertEquals(listOf(4, 4, 0, 0), NumberMergeRules.swipe(rowBoard(2, 2, 2, 2), NumberMergeAction.LEFT)[0])
        assertEquals(listOf(0, 0, 4, 4), NumberMergeRules.swipe(rowBoard(2, 2, 2, 2), NumberMergeAction.RIGHT)[0])
        // The 8 made by 4 + 4 must not merge again with the 8 already in the row.
        assertEquals(listOf(8, 8, 0, 0), NumberMergeRules.swipe(rowBoard(4, 4, 8, 0), NumberMergeAction.LEFT)[0])
    }

    @Test
    fun mergeOrderStartsAtTheSwipeSide() {
        // Swiping left merges the two tiles nearest the left wall first: 2,2,2 -> 4,2.
        assertEquals(listOf(4, 2, 0, 0), NumberMergeRules.swipe(rowBoard(2, 2, 2, 0), NumberMergeAction.LEFT)[0])
        assertEquals(listOf(4, 2, 0, 0), NumberMergeRules.swipe(rowBoard(0, 2, 2, 2), NumberMergeAction.LEFT)[0])
        // Swiping right merges the two tiles nearest the right wall first: 2,2,2 -> 2,4.
        assertEquals(listOf(0, 0, 2, 4), NumberMergeRules.swipe(rowBoard(2, 2, 2, 0), NumberMergeAction.RIGHT)[0])
    }

    @Test
    fun allFourDirectionsSlideATileToItsWall() {
        // One 2 at row 1, column 2 of a 4x4 board.
        val board = listOf(
            listOf(0, 0, 0, 0),
            listOf(0, 0, 2, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0),
        )
        assertEquals(listOf(2, 0, 0, 0), NumberMergeRules.swipe(board, NumberMergeAction.LEFT)[1])
        assertEquals(listOf(0, 0, 0, 2), NumberMergeRules.swipe(board, NumberMergeAction.RIGHT)[1])
        // UP: the tile reaches row 0 in column 2.
        val up = NumberMergeRules.swipe(board, NumberMergeAction.UP)
        assertEquals(2, up[0][2])
        assertEquals(0, up[1][2])
        // DOWN: the tile reaches row 3 in column 2.
        val down = NumberMergeRules.swipe(board, NumberMergeAction.DOWN)
        assertEquals(2, down[3][2])
        assertEquals(0, down[1][2])
    }

    @Test
    fun verticalMergesFollowTheSameSwipeSideRules() {
        // Column 0 read top to bottom is 2,2,2,0.
        val column = columnBoard(2, 2, 2, 0)
        assertEquals(listOf(4, 2, 0, 0), NumberMergeRules.swipe(column, NumberMergeAction.UP).map { it[0] })
        assertEquals(listOf(0, 0, 2, 4), NumberMergeRules.swipe(column, NumberMergeAction.DOWN).map { it[0] })
    }

    @Test
    fun fiveWideEasyBoardSlidesAndMergesAcrossFiveColumns() {
        // Easy packs use a 5x5 board, so the wall is at column 4.
        assertEquals(listOf(0, 0, 0, 0, 2), NumberMergeRules.swipe(rowBoard(2, 0, 0, 0, 0), NumberMergeAction.RIGHT)[0])
        // Five 2s: pairs merge from the left, leaving the last 2 alone.
        assertEquals(listOf(4, 4, 2, 0, 0), NumberMergeRules.swipe(rowBoard(2, 2, 2, 2, 2), NumberMergeAction.LEFT)[0])
    }

    /** A square board whose first row is [values] and whose other rows are empty. */
    private fun rowBoard(vararg values: Int): List<List<Int>> {
        val size = values.size
        return listOf(values.toList()) + List(size - 1) { List(size) { 0 } }
    }

    /** A 4x4 board whose first column is [values] (top to bottom) and whose other cells are empty. */
    private fun columnBoard(vararg values: Int): List<List<Int>> = values.map { listOf(it, 0, 0, 0) }
}
