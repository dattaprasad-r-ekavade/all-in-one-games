package com.datathecodie.witgrid.games.blockescape

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BlockEscapeBoardTest {
    private val puzzle = BlockEscapePuzzle(
        bankId = "be-board-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        boardSize = 6,
        blocks = listOf(
            BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true),
            BlockEscapeBlock(1, 1, 2, 2, BlockOrientation.VERTICAL),
        ),
    )

    @Test
    fun dragAndAccessibleMovePlayFixtureToTheEnd() {
        var state = BlockEscapeEngine.initialState(puzzle)
        assertEquals(1, BlockEscapeBoardInput.blockAt(state, 1, 2)?.id)
        assertNull(BlockEscapeBoardInput.blockAt(state, 0, 0))
        val cellPx = 50f

        val blockerMove = BlockEscapeBoardInput.actionForDrag(state, 1, -cellPx, 0f, cellPx)
        assertEquals(SlideBlock(1, -1), blockerMove)
        state = BlockEscapeEngine.applyAction(state, blockerMove!!)

        val keyMove = BlockEscapeBoardInput.accessibilityAction(state, 0)
        assertEquals(SlideBlock(0, 6), keyMove)
        state = BlockEscapeEngine.applyAction(state, keyMove!!)

        assertTrue(BlockEscapeEngine.isWon(puzzle, state))
    }

    @Test
    fun dragSnapsToFurthestLegalStepAndIgnoresTheOtherAxis() {
        val state = BlockEscapeEngine.initialState(puzzle)
        assertEquals(SlideBlock(1, 3), BlockEscapeBoardInput.actionForDrag(state, 1, 0f, 160f, 50f))
        assertNull(BlockEscapeBoardInput.actionForDrag(state, 0, 0f, 120f, 50f))
    }

    @Test
    fun layoutFitsTheSmallerAvailableDimension() {
        val metrics = BlockEscapeBoardLayout.calculate(7, 328f, 440f)
        assertEquals(328f, metrics.boardSizeDp)
        assertEquals(328f / 7, metrics.cellSizeDp)
    }
}
