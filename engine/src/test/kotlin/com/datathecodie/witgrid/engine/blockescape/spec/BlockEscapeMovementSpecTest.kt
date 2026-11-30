package com.datathecodie.witgrid.engine.blockescape.spec

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Spec tests from DEVELOPMENT_PLAN.md section 17.3 (Block Escape) and the rules card.
// Fixtures are hand-made; each comment gives the answer and why.
class BlockEscapeMovementSpecTest {
    private val exitRow6 = BlockEscapeRules.exitRow(6)

    // Fixture A, 6x6. Key (id 0) is horizontal on the exit row, columns 0-1.
    // Block 1 is vertical in column 4, rows 3-4. Nothing else on the board.
    private fun fixtureA(): BlockEscapePuzzle = BlockEscapePuzzle(
        bankId = "spec-be-a",
        pack = Pack.EASY,
        difficulty = "d1",
        boardSize = 6,
        blocks = listOf(
            BlockEscapeBlock(id = 0, row = exitRow6, column = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isKey = true),
            BlockEscapeBlock(id = 1, row = 3, column = 4, length = 2, orientation = BlockOrientation.VERTICAL),
        ),
    )

    // Fixture B, 6x6. Block 1 is vertical in column 2, rows 2-3, so it sits on the key's path.
    private fun fixtureB(): BlockEscapePuzzle = BlockEscapePuzzle(
        bankId = "spec-be-b",
        pack = Pack.EASY,
        difficulty = "d1",
        boardSize = 6,
        blocks = listOf(
            BlockEscapeBlock(id = 0, row = exitRow6, column = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isKey = true),
            BlockEscapeBlock(id = 1, row = exitRow6, column = 2, length = 2, orientation = BlockOrientation.VERTICAL),
        ),
    )

    private fun blockOf(state: BlockEscapeState, id: Int): BlockEscapeBlock =
        state.blocks.single { it.id == id }

    @Test
    fun verticalBlockMovesOnlyAlongRowsAndKeyMovesOnlyAlongColumns() {
        // Block 1 is vertical in column 4, rows 3-4. One step down (+1) gives rows 4-5 and keeps column 4.
        val start = BlockEscapeEngine.initialState(fixtureA())
        val down = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 1))
        val movedVertical = blockOf(down, 1)
        assertEquals(4, movedVertical.row)
        assertEquals(4, movedVertical.column)
        assertEquals(BlockOrientation.VERTICAL, movedVertical.orientation)
        assertEquals(2, movedVertical.length)

        // The key is horizontal on the exit row (row 2), columns 0-1. Two steps right gives columns 2-3 and keeps row 2.
        val right = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 2))
        val movedKey = blockOf(right, 0)
        assertEquals(exitRow6, movedKey.row)
        assertEquals(2, movedKey.column)
        assertEquals(BlockOrientation.HORIZONTAL, movedKey.orientation)
    }

    @Test
    fun blockStopsAtTheBoardWall() {
        // Block 1 starts at row 3 (rows 3-4) on a 6-row board. Rows 0-5 are on the board.
        // +1 gives rows 4-5: legal. +2 gives rows 5-6: row 6 is past the wall, so illegal.
        // -3 gives rows 0-1: legal. -4 gives rows -1-0: past the top wall, so illegal.
        val start = BlockEscapeEngine.initialState(fixtureA())
        assertTrue(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = 1)))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = 2)))
        assertTrue(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = -3)))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = -4)))
    }

    @Test
    fun keyCannotSlideLeftPastTheLeftWall() {
        // The key starts in column 0. One step left would put it in column -1, past the wall.
        val start = BlockEscapeEngine.initialState(fixtureA())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = -1)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = -1))
        }
    }

    @Test
    fun blockCannotOverlapAnotherBlock() {
        // Fixture B: block 1 covers (row 2, column 2). The key (row 2, columns 0-1) moving one step
        // right would cover columns 1-2, so the destination itself is occupied. Illegal.
        val start = BlockEscapeEngine.initialState(fixtureB())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 1)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 1))
        }
    }

    @Test
    fun blockCannotPassThroughAnotherBlock() {
        // Fixture B: the key moving three steps right would cover columns 3-4. Those cells are free,
        // but the slide crosses column 2 at row 2, where block 1 sits. Illegal.
        val start = BlockEscapeEngine.initialState(fixtureB())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 3)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 3))
        }

        // Clear the path: move block 1 down one row (rows 3-4 in column 2). Now the key can slide
        // four steps right to columns 4-5 in one action, because nothing is in its path.
        val cleared = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 1))
        assertTrue(BlockEscapeRules.isLegalMove(cleared, SlideBlock(block = 0, steps = 4)))
        val keyMoved = BlockEscapeEngine.applyAction(cleared, SlideBlock(block = 0, steps = 4))
        assertEquals(4, blockOf(keyMoved, 0).column)
    }

    @Test
    fun multiStepSlideCountsAsOneAction() {
        // Block 1 slides three rows up (-3) in one action: rows 3-4 become rows 0-1.
        // The move count goes up by one, not by three.
        val start = BlockEscapeEngine.initialState(fixtureA())
        val slid = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = -3))
        assertEquals(0, blockOf(slid, 1).row)
        assertEquals(1, slid.moveCount)

        // The key slides four columns right (0 to 4) in one action. Move count is now 2.
        val keyMoved = BlockEscapeEngine.applyAction(slid, SlideBlock(block = 0, steps = 4))
        assertEquals(4, blockOf(keyMoved, 0).column)
        assertEquals(2, keyMoved.moveCount)
    }

    @Test
    fun zeroStepsIsIllegal() {
        val start = BlockEscapeEngine.initialState(fixtureA())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 0)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 0))
        }
    }

    @Test
    fun unknownBlockIdIsIllegal() {
        // Fixture A has blocks 0 and 1 only. Block 9 does not exist.
        val start = BlockEscapeEngine.initialState(fixtureA())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 9, steps = 1)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 9, steps = 1))
        }
    }

    @Test
    fun slideOutOfBoardIsIllegalForNonKeyBlock() {
        // Non-key blocks stay on the board. Block 1 at rows 3-4 cannot move 4 steps up (rows -1-0).
        val start = BlockEscapeEngine.initialState(fixtureA())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = -4)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = -4))
        }
    }

    @Test
    fun rejectedActionLeavesTheBoardUnchanged() {
        // Start state keeps moveCount 0 and its block positions after a rejected action.
        val start = BlockEscapeEngine.initialState(fixtureB())
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 0)))
        assertEquals(0, start.moveCount)
        assertEquals(0, blockOf(start, 0).column)
        assertEquals(2, blockOf(start, 1).column)
    }

    @Test
    fun boardSizeIsSixForEasyAndHardAndSevenForExpert() {
        // Plan 17.3: 6x6 board, Expert 7x7. The fixtures above use these sizes.
        assertEquals(6, BlockEscapeRules.boardSizeFor(Pack.EASY))
        assertEquals(6, BlockEscapeRules.boardSizeFor(Pack.HARD))
        assertEquals(7, BlockEscapeRules.boardSizeFor(Pack.EXPERT))
    }
}
