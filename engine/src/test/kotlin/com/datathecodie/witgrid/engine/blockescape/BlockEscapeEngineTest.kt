package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BlockEscapeEngineTest {
    private val puzzle = BlockEscapePuzzle(
        bankId = "be-fixture-1",
        pack = Pack.EASY,
        difficulty = "d1",
        boardSize = 6,
        blocks = listOf(
            BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true),
            BlockEscapeBlock(1, 0, 3, 2, BlockOrientation.VERTICAL),
            BlockEscapeBlock(2, 5, 0, 2, BlockOrientation.HORIZONTAL),
        ),
    )

    @Test
    fun packSizeAndExitRowAreStable() {
        assertEquals(6, BlockEscapeRules.boardSizeFor(Pack.EASY))
        assertEquals(6, BlockEscapeRules.boardSizeFor(Pack.HARD))
        assertEquals(7, BlockEscapeRules.boardSizeFor(Pack.EXPERT))
        assertEquals(2, BlockEscapeRules.exitRow(6))
        assertThrows(IllegalArgumentException::class.java) { BlockEscapeRules.exitRow(1) }
    }

    @Test
    fun puzzleLineRoundTripsAndRejectsInvalidLayout() {
        val line = BlockEscapeCodec.encodePuzzle(puzzle)
        assertEquals(puzzle, BlockEscapeCodec.decodeLine(line))
        assertEquals("blockescape", BlockEscapeEngine.id)
        assertEquals(puzzle, BlockEscapeEngine.decodePuzzle(BlockEscapeEngine.encodePuzzle(puzzle)))
        assertEquals(puzzle.blocks, BlockEscapeCodec.decodePayload(6, BlockEscapeCodec.encodePayload(6, puzzle.blocks)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeCodec.decodePayload(6, "0,2,0,2,HORIZONTAL,1;1,2,1,2,VERTICAL,0")
        }
    }

    @Test
    fun blocksSlideAlongTheirAxisAndCannotOverlap() {
        val start = BlockEscapeEngine.initialState(puzzle)
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = -1)))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 2)))
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 4))
        assertEquals(4, moved.blocks.single { it.id == 1 }.row)
        assertEquals(1, moved.moveCount)
        assertFalse(BlockEscapeEngine.isWon(puzzle, moved))
        assertFalse(BlockEscapeEngine.isLost(puzzle, moved))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 4))
        }
    }

    @Test
    fun keyBlockCanExitAndStateSaveRoundTrips() {
        val start = BlockEscapeEngine.initialState(puzzle)
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 4))
        val won = BlockEscapeEngine.applyAction(moved, SlideBlock(block = 0, steps = 6))
        assertTrue(BlockEscapeEngine.isWon(puzzle, won))
        assertFalse(BlockEscapeEngine.isLost(puzzle, won))
        assertEquals(6, won.blocks.single { it.isKey }.column)
        assertEquals(won, BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(won)))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(won, SlideBlock(block = 2, steps = -1))
        }
    }

    @Test
    fun ordinaryStateSaveRoundTrips() {
        val state = BlockEscapeEngine.applyAction(
            BlockEscapeEngine.initialState(puzzle),
            SlideBlock(block = 1, steps = 4),
        )
        assertEquals(state, BlockEscapeEngine.decodeState(BlockEscapeEngine.encodeState(state)))
    }
}
