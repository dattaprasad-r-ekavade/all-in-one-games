package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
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
        assertFalse(BlockEscapeEngine.isLost(puzzle, start))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 1, steps = -1)))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = -1)))
        assertFalse(BlockEscapeRules.isLegalMove(start, SlideBlock(block = 0, steps = 5)))
        val moved = BlockEscapeEngine.applyAction(start, SlideBlock(block = 1, steps = 4))
        assertEquals(4, moved.blocks.single { it.id == 1 }.row)
        assertEquals(1, moved.moveCount)
        assertFalse(BlockEscapeEngine.isWon(puzzle, moved))
        assertFalse(BlockEscapeEngine.isLost(puzzle, moved))
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.applyAction(moved, SlideBlock(block = 1, steps = 4))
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

    @Test
    fun stateCodecRejectsCorruptTruncatedWrongMagicAndInvalidCoordinates() {
        val state = BlockEscapeEngine.applyAction(
            BlockEscapeEngine.initialState(puzzle),
            SlideBlock(block = 1, steps = 4),
        )
        val encoded = BlockEscapeEngine.encodeState(state)

        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.decodeState(byteArrayOf())
        }
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.decodeState(encoded.copyOf(encoded.size - 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.decodeState(encoded + byteArrayOf(0))
        }

        val wrongMagic = encoded.copyOf()
        wrongMagic[0] = (wrongMagic[0].toInt() xor 1).toByte()
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.decodeState(wrongMagic)
        }

        val outOfBoundsBlock = encoded.copyOf()
        outOfBoundsBlock[outOfBoundsBlock.lastIndex] = 5
        assertThrows(IllegalArgumentException::class.java) {
            BlockEscapeEngine.decodeState(outOfBoundsBlock)
        }
    }

    @Test
    fun shortestPathAndHintClearOneBlockerBeforeTheKeyExits() {
        val blockedPuzzle = puzzle.copy(
            blocks = listOf(
                BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true),
                BlockEscapeBlock(1, 1, 2, 2, BlockOrientation.VERTICAL),
            ),
        )
        val start = BlockEscapeEngine.initialState(blockedPuzzle)
        val solution = BlockEscapeSolver.shortestSolution(start)

        assertNotNull(solution)
        val shortestPath = requireNotNull(solution)
        assertEquals(2, shortestPath.size)
        assertEquals(shortestPath.first(), BlockEscapeEngine.hintAction(blockedPuzzle, start))
        var state = start
        for (action in shortestPath) state = BlockEscapeEngine.applyAction(state, action)
        assertTrue(BlockEscapeEngine.isWon(blockedPuzzle, state))
        assertNull(BlockEscapeEngine.hintAction(blockedPuzzle, state))
        assertEquals(emptyList<SlideBlock>(), BlockEscapeSolver.shortestSolution(state))
        assertThrows(IllegalArgumentException::class.java) { BlockEscapeEngine.applyContinue(start) }
    }

    @Test
    fun solverReturnsNullWhenTheExitBlockerCannotMove() {
        val blockedPuzzle = puzzle.copy(
            blocks = listOf(
                BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true),
                BlockEscapeBlock(1, 1, 2, 2, BlockOrientation.VERTICAL),
                BlockEscapeBlock(2, 0, 0, 2, BlockOrientation.HORIZONTAL),
                BlockEscapeBlock(3, 0, 2, 2, BlockOrientation.HORIZONTAL),
                BlockEscapeBlock(4, 0, 4, 2, BlockOrientation.HORIZONTAL),
                BlockEscapeBlock(5, 4, 2, 2, BlockOrientation.VERTICAL),
            ),
        )
        val state = BlockEscapeEngine.initialState(blockedPuzzle)

        assertNull(BlockEscapeSolver.shortestSolution(state))
        assertNull(BlockEscapeEngine.hintAction(blockedPuzzle, state))
        assertFalse(BlockEscapeEngine.isLost(blockedPuzzle, state))
    }

    @Test
    fun seedOneGeneratesTenWinnableLevelsPerPackAndHintsReachTheExit() {
        for (pack in Pack.entries) {
            val config = BlockEscapeGenerator.configFor(pack)
            val firstRng = SplitMix64(1)
            val firstBatch = (1..10).map { BlockEscapeEngine.generate(firstRng, pack) }
            val secondRng = SplitMix64(1)
            val secondBatch = (1..10).map { BlockEscapeEngine.generate(secondRng, pack) }

            assertEquals(firstBatch, secondBatch)
            assertEquals(config.boardSize, BlockEscapeRules.boardSizeFor(pack))
            assertEquals(10, firstBatch.size)

            for (generatedPuzzle in firstBatch) {
                assertEquals(pack, generatedPuzzle.pack)
                assertEquals(config.difficulty, generatedPuzzle.difficulty)
                assertEquals(generatedPuzzle, BlockEscapeEngine.decodePuzzle(BlockEscapeEngine.encodePuzzle(generatedPuzzle)))
                val shortestPath = BlockEscapeSolver.shortestSolution(BlockEscapeEngine.initialState(generatedPuzzle))
                assertNotNull(shortestPath)
                assertTrue(shortestPath!!.size in config.minMoves..config.maxMoves)

                var state = BlockEscapeEngine.initialState(generatedPuzzle)
                var hintMoves = 0
                while (!BlockEscapeEngine.isWon(generatedPuzzle, state) && hintMoves < 10) {
                    val hint = BlockEscapeEngine.hintAction(generatedPuzzle, state)
                    assertNotNull(hint, "Expected a hint for ${generatedPuzzle.bankId}")
                    val action = requireNotNull(hint)
                    assertTrue(BlockEscapeRules.isLegalMove(state, action))
                    state = BlockEscapeEngine.applyAction(state, action)
                    hintMoves++
                }
                assertTrue(BlockEscapeEngine.isWon(generatedPuzzle, state), "Hints should win ${generatedPuzzle.bankId}")
            }
        }
    }

    @Test
    fun generatorPackDifficultyUsesIncreasingMinimumMoveCounts() {
        assertEquals(2..2, BlockEscapeGenerator.configFor(Pack.EASY).let { it.minMoves..it.maxMoves })
        assertEquals(3..3, BlockEscapeGenerator.configFor(Pack.MEDIUM).let { it.minMoves..it.maxMoves })
        assertEquals(4..4, BlockEscapeGenerator.configFor(Pack.HARD).let { it.minMoves..it.maxMoves })
        assertEquals(5..6, BlockEscapeGenerator.configFor(Pack.EXPERT).let { it.minMoves..it.maxMoves })
    }

    @Test
    fun generatedMediumLayoutRequiresMovingAnInterlockingBlockFirst() {
        val puzzle = BlockEscapeEngine.generate(SplitMix64(1), Pack.MEDIUM)
        val hasInterlock = puzzle.blocks
            .filter { it.orientation == BlockOrientation.VERTICAL }
            .any { verticalBlock ->
                val capRows = puzzle.blocks
                    .filter { it.orientation == BlockOrientation.HORIZONTAL && it.column == verticalBlock.column }
                    .map { it.row }
                0 in capRows && BlockEscapeRules.exitRow(puzzle.boardSize) + 1 in capRows
            }

        assertTrue(hasInterlock)
    }
}
