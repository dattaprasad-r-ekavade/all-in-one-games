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

        val blockerMove = BlockEscapeBoardInput.actionForDrag(state, 1, 0f, -cellPx, cellPx)
        assertEquals(SlideBlock(1, -1), blockerMove)
        state = BlockEscapeEngine.applyAction(state, blockerMove!!)

        repeat(4) {
            val step = BlockEscapeBoardInput.accessibilityAction(state, 0)
            assertEquals(SlideBlock(0, 1), step)
            state = BlockEscapeEngine.applyAction(state, step!!)
        }
        val exitMove = BlockEscapeBoardInput.accessibilityAction(state, 0)
        assertEquals(SlideBlock(0, 2), exitMove)
        state = BlockEscapeEngine.applyAction(state, exitMove!!)

        assertTrue(BlockEscapeEngine.isWon(puzzle, state))
        assertNull(BlockEscapeBoardInput.accessibilityAction(state, 0))
        assertNull(BlockEscapeBoardInput.actionForDrag(state, 0, cellPx, 0f, cellPx))
    }

    @Test
    fun keyBlockExitsWithOneCellDragAtTheExit() {
        val cleared = BlockEscapeEngine.applyAction(
            BlockEscapeEngine.initialState(puzzle),
            SlideBlock(1, -1),
        )
        val atExit = BlockEscapeEngine.applyAction(cleared, SlideBlock(0, 4))
        val cellPx = 50f

        val exitMove = BlockEscapeBoardInput.actionForDrag(atExit, 0, cellPx, 0f, cellPx)
        assertEquals(SlideBlock(0, 2), exitMove)
        val won = BlockEscapeEngine.applyAction(atExit, exitMove!!)
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
    }

    @Test
    fun accessibilityActionStepsOneCellAndFallsBackToReverse() {
        val start = BlockEscapeEngine.initialState(puzzle)
        assertNull(BlockEscapeBoardInput.accessibilityAction(start, 0))

        val cleared = BlockEscapeEngine.applyAction(start, SlideBlock(1, -1))
        assertEquals(SlideBlock(0, 1), BlockEscapeBoardInput.accessibilityAction(cleared, 0))

        val movedDown = BlockEscapeEngine.applyAction(start, SlideBlock(1, 3))
        assertEquals(SlideBlock(1, -1), BlockEscapeBoardInput.accessibilityAction(movedDown, 1))
    }

    @Test
    fun accessibilityMovesListsOnlyLegalDirectionsAndMovesBackTwoSteps() {
        val start = BlockEscapeEngine.initialState(puzzle)
        assertTrue(BlockEscapeBoardInput.accessibilityMoves(start, 0).isEmpty())
        assertEquals(
            listOf(
                BlockAccessibilityMove(BlockMoveDirection.UP, SlideBlock(1, -1)),
                BlockAccessibilityMove(BlockMoveDirection.DOWN, SlideBlock(1, 1)),
            ),
            BlockEscapeBoardInput.accessibilityMoves(start, 1),
        )

        val cleared = BlockEscapeEngine.applyAction(start, SlideBlock(1, -1))
        assertEquals(
            listOf(BlockAccessibilityMove(BlockMoveDirection.DOWN, SlideBlock(1, 1))),
            BlockEscapeBoardInput.accessibilityMoves(cleared, 1),
        )

        var state = BlockEscapeEngine.applyAction(cleared, SlideBlock(0, 3))
        assertEquals(
            listOf(
                BlockAccessibilityMove(BlockMoveDirection.LEFT, SlideBlock(0, -1)),
                BlockAccessibilityMove(BlockMoveDirection.RIGHT, SlideBlock(0, 1)),
            ),
            BlockEscapeBoardInput.accessibilityMoves(state, 0),
        )

        repeat(2) {
            val leftMove = BlockEscapeBoardInput.accessibilityMoves(state, 0)
                .single { it.direction == BlockMoveDirection.LEFT }
            state = BlockEscapeEngine.applyAction(state, leftMove.action)
        }
        assertEquals(1, state.blocks.first { it.id == 0 }.column)
    }

    @Test
    fun accessibilityMovesExitsAtEdgeAndListsNothingAfterEscape() {
        val cleared = BlockEscapeEngine.applyAction(
            BlockEscapeEngine.initialState(puzzle),
            SlideBlock(1, -1),
        )
        val atEdge = BlockEscapeEngine.applyAction(cleared, SlideBlock(0, 4))
        assertEquals(
            listOf(
                BlockAccessibilityMove(BlockMoveDirection.LEFT, SlideBlock(0, -1)),
                BlockAccessibilityMove(BlockMoveDirection.RIGHT, SlideBlock(0, 2)),
            ),
            BlockEscapeBoardInput.accessibilityMoves(atEdge, 0),
        )

        val exitMove = BlockEscapeBoardInput.accessibilityMoves(atEdge, 0)
            .single { it.direction == BlockMoveDirection.RIGHT }
        val won = BlockEscapeEngine.applyAction(atEdge, exitMove.action)
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
        assertTrue(BlockEscapeBoardInput.accessibilityMoves(won, 0).isEmpty())
        assertTrue(BlockEscapeBoardInput.accessibilityMoves(won, 1).isEmpty())
    }

    @Test
    fun dragSnapsToFurthestLegalStepAndIgnoresTheOtherAxis() {
        val state = BlockEscapeEngine.initialState(puzzle)
        assertEquals(SlideBlock(1, 3), BlockEscapeBoardInput.actionForDrag(state, 1, 0f, 160f, 50f))
        assertNull(BlockEscapeBoardInput.actionForDrag(state, 0, 0f, 120f, 50f))
    }

    @Test
    fun quickSwipeSlidesUntilBlockWallOrExit() {
        val start = BlockEscapeEngine.initialState(puzzle)
        assertNull(BlockEscapeBoardInput.actionForSwipe(start, 0, 1f, 0f))
        assertEquals(SlideBlock(1, -1), BlockEscapeBoardInput.actionForSwipe(start, 1, 0f, -1f))
        assertEquals(SlideBlock(1, 3), BlockEscapeBoardInput.actionForSwipe(start, 1, 0f, 1f))

        val cleared = BlockEscapeEngine.applyAction(start, SlideBlock(1, -1))
        assertEquals(SlideBlock(0, 6), BlockEscapeBoardInput.actionForSwipe(cleared, 0, 1f, 0f))
        val won = BlockEscapeEngine.applyAction(cleared, BlockEscapeBoardInput.actionForSwipe(cleared, 0, 1f, 0f)!!)
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
    }

    @Test
    fun layoutFitsTheSmallerAvailableDimension() {
        val metrics = BlockEscapeBoardLayout.calculate(7, 328f, 440f)
        assertEquals(328f, metrics.boardSizeDp)
        assertEquals(328f / 7, metrics.cellSizeDp)
    }
}
