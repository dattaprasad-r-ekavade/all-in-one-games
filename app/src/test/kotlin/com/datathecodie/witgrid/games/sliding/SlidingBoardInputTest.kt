package com.datathecodie.witgrid.games.sliding

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlidingBoardInputTest {
    private val oneMovePuzzle = SlidingPuzzle(
        bankId = "sliding-board-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        size = 3,
        initialTiles = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8),
    )

    @Test
    fun tappingLegalTilesPlaysFixtureToTheEnd() {
        var state = SlidingEngine.initialState(oneMovePuzzle)
        assertFalse(SlidingEngine.isWon(oneMovePuzzle, state))

        assertNull(SlidingBoardInput.tapCell(state, 0))
        assertEquals(SlideTile(cell = 8), SlidingBoardInput.tapCell(state, 8))
        state = SlidingEngine.applyAction(state, SlidingBoardInput.tapCell(state, 8)!!)

        assertTrue(SlidingEngine.isWon(oneMovePuzzle, state))
        assertNull(SlidingBoardInput.tapCell(state, 7))
    }

    @Test
    fun rejectsCellsOutsideBoard() {
        val state = SlidingEngine.initialState(oneMovePuzzle)
        assertThrows(IllegalArgumentException::class.java) {
            SlidingBoardInput.tapCell(state, 9)
        }
    }

    @Test
    fun cellLabelsIncludeRowColumnTileAndWhetherItCanMove() {
        val state = SlidingEngine.initialState(oneMovePuzzle)
        val blank = slidingCellAccessibility(state, 7)
        assertEquals(3, blank.row)
        assertEquals(2, blank.column)
        assertTrue(blank.blank)
        assertFalse(blank.movable)
        assertEquals(R.string.sliding_cell_blank, slidingContentLabel(blank))
        assertEquals(R.string.sliding_cell_not_movable, slidingMovementLabel(blank))

        val tile = slidingCellAccessibility(state, 8)
        assertEquals(3, tile.row)
        assertEquals(3, tile.column)
        assertEquals(8, tile.tile)
        assertTrue(tile.movable)
        assertEquals(R.string.sliding_cell_tile, slidingContentLabel(tile))
        assertEquals(R.string.sliding_cell_movable, slidingMovementLabel(tile))
        assertEquals(R.string.board_undo_action, slidingUndoLabel())
    }

    @Test
    fun hintHighlightMatchesOnlyItsTargetCell() {
        assertTrue(SlidingBoardInput.isHinted(8, 8))
        assertFalse(SlidingBoardInput.isHinted(7, 8))
    }
}
