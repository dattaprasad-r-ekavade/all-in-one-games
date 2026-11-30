package com.datathecodie.witgrid.games.sliding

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
    fun hintHighlightMatchesOnlyItsTargetCell() {
        assertTrue(SlidingBoardInput.isHinted(8, 8))
        assertFalse(SlidingBoardInput.isHinted(7, 8))
    }
}
