package com.datathecodie.witgrid.engine.blockescape.spec

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeCodec
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Spec tests from DEVELOPMENT_PLAN.md section 17.3 (Block Escape): win rule, no fail state,
// and save/bank codec round trips. Fixtures are hand-made; each comment gives the answer and why.
class BlockEscapeWinLostCodecSpecTest {
    private val exitRow6 = BlockEscapeRules.exitRow(6)

    // Fixture A, 6x6. Key (id 0) on the exit row, columns 0-1. Block 1 vertical in column 4, rows 3-4.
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

    // Fixture C, 7x7 Expert. Only the key, on the exit row of a 7-wide board, columns 0-1.
    private fun fixtureExpert(): BlockEscapePuzzle {
        val exitRow7 = BlockEscapeRules.exitRow(7)
        return BlockEscapePuzzle(
            bankId = "spec-be-expert",
            pack = Pack.EXPERT,
            difficulty = "d4",
            boardSize = BlockEscapeRules.boardSizeFor(Pack.EXPERT),
            blocks = listOf(
                BlockEscapeBlock(id = 0, row = exitRow7, column = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isKey = true),
            ),
        )
    }

    @Test
    fun keyLeavingTheBoardWinsTheLevel() {
        // Fixture A: the key (length 2) slides six steps right, from columns 0-1 to columns 6-7.
        // Column 6 is past the 6-column board, so the key has fully left through the exit. Won.
        // Row 2 columns 2-5 are free, so the slide is legal.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        val won = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 6))
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
        assertTrue(BlockEscapeRules.isWon(won))
    }

    @Test
    fun keyStillOnBoardIsNotWon() {
        // Fixture A: the key slides four steps right, to columns 4-5. Still on the board. Not won.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 4))
        assertFalse(BlockEscapeEngine.isWon(puzzle, moved))
        assertFalse(BlockEscapeRules.isWon(moved))
    }

    @Test
    fun startingPositionIsNotWon() {
        // A deal never starts solved: the key is still in column 0 and is not on the exit.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        assertFalse(BlockEscapeEngine.isWon(puzzle, start))
        assertFalse(BlockEscapeRules.isWon(start))
    }

    @Test
    fun movingOtherBlocksDoesNotWin() {
        // Fixture A: block 1 (not the key) moves up three rows. The key is still in column 0. Not won.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = -3))
        assertFalse(BlockEscapeEngine.isWon(puzzle, moved))
        assertFalse(BlockEscapeRules.isWon(moved))
    }

    @Test
    fun expertSevenByOneBoardWinsOnlyWhenKeyLeavesThroughTheExit() {
        // Expert board is 7 wide. The key (length 2) starts in columns 0-1.
        // Six steps gives columns 6-7: column 6 is still on the board, so not won.
        // Seven steps gives columns 7-8: the key has fully left the board. Won.
        val puzzle = fixtureExpert()
        val start = BlockEscapeEngine.initialState(puzzle)
        val almost = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 6))
        assertFalse(BlockEscapeEngine.isWon(puzzle, almost))
        val won = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 7))
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
    }

    @Test
    fun blockEscapeHasNoFailState() {
        // Plan 17.3: "No fail state". isLost is false at the deal and after any legal move.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        assertFalse(BlockEscapeEngine.isLost(puzzle, start))
        assertFalse(BlockEscapeRules.isLost(start))

        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = -3))
        assertFalse(BlockEscapeEngine.isLost(puzzle, moved))

        val won = BlockEscapeEngine.applyAction(start, SlideBlock(block = 0, steps = 6))
        assertFalse(BlockEscapeEngine.isLost(puzzle, won))
        assertFalse(BlockEscapeRules.isLost(won))
    }

    @Test
    fun expertPuzzleLineRoundTrips() {
        // The 7x7 layout must survive the bank line: encode then decode gives the same puzzle.
        val puzzle = fixtureExpert()
        val line = BlockEscapeCodec.encodePuzzle(puzzle)
        assertEquals(puzzle, BlockEscapeCodec.decodeLine(line))
        assertEquals(puzzle, BlockEscapeEngine.decodePuzzle(BlockEscapeEngine.encodePuzzle(puzzle)))
    }

    @Test
    fun puzzleLineRoundTrips() {
        // Fixture A survives encode then decode unchanged.
        val puzzle = fixtureA()
        val line = BlockEscapeCodec.encodePuzzle(puzzle)
        assertEquals(puzzle, BlockEscapeCodec.decodeLine(line))
        assertEquals(puzzle, BlockEscapeEngine.decodePuzzle(BlockEscapeEngine.encodePuzzle(puzzle)))
    }

    @Test
    fun blockPayloadRoundTrips() {
        // The block list, encoded for a 6x6 board, decodes back to the same blocks in the same order.
        val blocks = fixtureA().blocks
        assertEquals(blocks, BlockEscapeCodec.decodePayload(6, BlockEscapeCodec.encodePayload(6, blocks)))
    }

    @Test
    fun stateSaveRoundTripsAtStartAfterMoveAndAfterWin() {
        // Save and restore keeps the same state at each stage: the deal, a mid-game move, and a win.
        val puzzle = fixtureA()
        val start = BlockEscapeEngine.initialState(puzzle)
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = -3))
        val won = BlockEscapeEngine.applyAction(moved, SlideBlock(block = 0, steps = 6))

        assertEquals(start, BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(start)))
        assertEquals(moved, BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(moved)))
        val restoredWin: BlockEscapeState = BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(won))
        assertEquals(won, restoredWin)
        assertTrue(BlockEscapeEngine.isWon(puzzle, restoredWin))
    }

    @Test
    fun expertStateSaveRoundTrips() {
        // The 7x7 state keeps its key position and move count through a save.
        val puzzle = fixtureExpert()
        val moved = BlockEscapeEngine.applyAction(
            BlockEscapeEngine.initialState(puzzle),
            SlideBlock(block = 0, steps = 3),
        )
        assertEquals(moved, BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(moved)))
    }
}
