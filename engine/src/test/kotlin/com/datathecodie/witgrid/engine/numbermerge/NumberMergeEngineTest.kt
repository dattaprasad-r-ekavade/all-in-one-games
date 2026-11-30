package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NumberMergeEngineTest {
    private val engine = NumberMergeEngine
    private val fixture = NumberMergePuzzle("nm-fixture", Pack.MEDIUM, "d2", 42L)

    @Test
    fun packBoardSizesAndTargetsMatchPlan() {
        assertEquals(5, NumberMergeCodec.boardSize(Pack.EASY))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.MEDIUM))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.HARD))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.EXPERT))
        assertEquals(256, NumberMergeCodec.targetTile(Pack.EASY))
        assertEquals(512, NumberMergeCodec.targetTile(Pack.MEDIUM))
        assertEquals(1024, NumberMergeCodec.targetTile(Pack.HARD))
        assertEquals(4096, NumberMergeCodec.targetTile(Pack.EXPERT))
    }

    @Test
    fun puzzleLineRoundTripsAndChecksPackSizeAndSeed() {
        val line = "nm-fixture|4|42|MEDIUM|d2"
        assertEquals(fixture, NumberMergeCodec.decodeLine(line))
        assertEquals(line, NumberMergeCodec.encodePuzzle(fixture))
        assertThrows(IllegalArgumentException::class.java) {
            NumberMergeCodec.decodeLine("nm-fixture|5|42|MEDIUM|d2")
        }
        assertThrows(IllegalArgumentException::class.java) {
            NumberMergeCodec.decodeLine("nm-fixture|4|not-a-seed|MEDIUM|d2")
        }
    }

    @Test
    fun initialBoardHasTwoSeededTilesAndIsNotLost() {
        val first = engine.initialState(fixture)
        val second = engine.initialState(fixture)
        assertEquals(first, second)
        assertEquals(2, first.tiles.flatten().count { it != 0 })
        assertEquals(4, first.randomDrawCount)
        assertEquals(0, first.moveCount)
        assertFalse(engine.isLost(fixture, first))
        assertFalse(engine.isWon(fixture, first))
    }

    @Test
    fun swipesCompressAndMergeEachPairOnlyOnce() {
        val row = listOf(2, 2, 2, 2)
        val board = listOf(row, List(4) { 0 }, List(4) { 0 }, List(4) { 0 })
        assertEquals(listOf(4, 4, 0, 0), NumberMergeRules.swipe(board, NumberMergeAction.LEFT)[0])
        assertEquals(listOf(0, 0, 4, 4), NumberMergeRules.swipe(board, NumberMergeAction.RIGHT)[0])

        val vertical = listOf(
            listOf(2, 0, 0, 0),
            listOf(2, 0, 0, 0),
            listOf(2, 0, 0, 0),
            listOf(2, 0, 0, 0),
        )
        assertEquals(listOf(4, 4, 0, 0), NumberMergeRules.swipe(vertical, NumberMergeAction.UP).map { it[0] })
        assertEquals(listOf(0, 0, 4, 4), NumberMergeRules.swipe(vertical, NumberMergeAction.DOWN).map { it[0] })
    }

    @Test
    fun successfulSwipeSpawnsDeterministicallyAndNoOpIsRejected() {
        val start = NumberMergeState(
            puzzle = fixture,
            tiles = listOf(
                listOf(2, 2, 0, 0),
                List(4) { 0 },
                List(4) { 0 },
                List(4) { 0 },
            ),
            moveCount = 0,
            randomDrawCount = 0,
        )
        val next = engine.applyAction(start, NumberMergeAction.LEFT)
        assertEquals(1, next.moveCount)
        assertEquals(2, next.tiles.flatten().count { it != 0 })
        assertEquals(2, next.randomDrawCount)
        assertEquals(next, engine.applyAction(start, NumberMergeAction.LEFT))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NumberMergeAction.UP)
        }
    }

    @Test
    fun winTargetAndFailedStateAreRecognized() {
        val won = NumberMergeState(fixture, boardWith(512), moveCount = 1, randomDrawCount = 4)
        assertTrue(engine.isWon(fixture, won))
        assertFalse(engine.isLost(fixture, won))
        assertNull(engine.hintAction(fixture, won))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(won, NumberMergeAction.LEFT)
        }

        val lockedBoard = listOf(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
        )
        val fresh = NumberMergeState(fixture, lockedBoard, moveCount = 0, randomDrawCount = 0)
        val afterPlay = fresh.copy(moveCount = 1)
        assertFalse(engine.isLost(fixture, fresh))
        assertTrue(engine.isLost(fixture, afterPlay))
        assertFalse(engine.isWon(fixture, afterPlay))
    }

    @Test
    fun continueRemovesTwoSmallestTilesFromFailedBoard() {
        val lockedBoard = listOf(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
        )
        val lost = NumberMergeState(fixture, lockedBoard, moveCount = 1, randomDrawCount = 0)
        val continued = engine.applyContinue(lost)
        assertEquals(2, continued.tiles.flatten().count { it == 0 })
        assertEquals(lost.moveCount, continued.moveCount)
        assertFalse(engine.isLost(fixture, continued))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(engine.initialState(fixture))
        }
    }

    @Test
    fun stateCodecPreservesBoardMoveCountAndSpawnStream() {
        val start = NumberMergeState(
            puzzle = fixture,
            tiles = listOf(
                listOf(0, 2, 0, 0),
                List(4) { 0 },
                List(4) { 0 },
                List(4) { 0 },
            ),
            moveCount = 0,
            randomDrawCount = 0,
        )
        val state = engine.applyAction(start, NumberMergeAction.LEFT)
        assertEquals(state, engine.decodeState(engine.encodeState(state)))
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun generatedSeededPuzzleUsesExpectedPackMetadata() {
        val first = engine.generate(SplitMix64(1), Pack.EASY)
        val second = engine.generate(SplitMix64(1), Pack.EASY)
        assertEquals(first, second)
        assertEquals(Pack.EASY, first.pack)
        assertEquals(5, NumberMergeCodec.boardSize(first.pack))
        assertEquals(first, engine.decodePuzzle(engine.encodePuzzle(first)))
    }

    @Test
    fun generatedLevelsInEveryPackAreWonByFollowingHints() {
        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            repeat(10) {
                val puzzle = engine.generate(rng, pack)
                assertEquals(puzzle, engine.decodePuzzle(engine.encodePuzzle(puzzle)))
                var state = engine.initialState(puzzle)
                assertFalse(engine.isLost(puzzle, state))
                while (!engine.isWon(puzzle, state)) {
                    val action = engine.hintAction(puzzle, state)
                    assertTrue(action != null, "Hint should exist for generated ${pack.name} level")
                    state = engine.applyAction(state, requireNotNull(action))
                }
            }
        }
    }

    @Test
    fun generatedLevelHintWinsAndReturnsNullAtTerminalStates() {
        val puzzle = engine.generate(SplitMix64(9), Pack.HARD)
        var state = engine.initialState(puzzle)
        var steps = 0
        while (!engine.isWon(puzzle, state)) {
            val hint = engine.hintAction(puzzle, state)
            assertTrue(hint == NumberMergeAction.LEFT || hint == NumberMergeAction.RIGHT ||
                hint == NumberMergeAction.UP || hint == NumberMergeAction.DOWN)
            state = engine.applyAction(state, requireNotNull(hint))
            steps++
            assertTrue(steps <= 700, "Hints did not reach the Hard target")
        }
        assertTrue(steps > 250, "1024 needs more than 250 swipes from two small tiles")
        val won = NumberMergeState(fixture.copy(pack = Pack.HARD), boardWith(1024), moveCount = 1, randomDrawCount = 4)
        assertNull(engine.hintAction(won.puzzle, won))
    }

    @Test
    fun spawnsFollowTheSplitMixSequenceAtEveryDrawCount() {
        val empty = List(4) { List(4) { 0 } }
        for (drawCount in listOf(0, 4, 3_000)) {
            val random = SplitMix64(42L)
            repeat(drawCount) { random.nextLong() }
            val cell = (random.nextLong().toULong() % 16uL).toInt()
            val value = if (random.nextLong().toULong() % 10uL == 0uL) 4 else 2
            val spawned = NumberMergeRules.spawn(empty, 42L, drawCount).first
            assertEquals(value, spawned[cell / 4][cell % 4])
            assertEquals(1, spawned.flatten().count { it != 0 })
        }
    }

    @Test
    fun hintsWinAfterThePlayerLeavesTheBestLine() {
        val puzzle = engine.generate(SplitMix64(5), Pack.EASY)
        var state = engine.initialState(puzzle)
        repeat(40) { step ->
            val legal = NumberMergeAction.entries.filter { NumberMergeRules.swipe(state.tiles, it) != state.tiles }
            state = engine.applyAction(state, legal[step % legal.size])
        }
        var steps = 0
        while (!engine.isWon(puzzle, state)) {
            state = engine.applyAction(state, requireNotNull(engine.hintAction(puzzle, state)))
            steps++
            assertTrue(steps <= 300)
        }
    }

    private fun boardWith(target: Int): List<List<Int>> = listOf(
        listOf(target, 0, 0, 0),
        List(4) { 0 },
        List(4) { 0 },
        List(4) { 0 },
    )
}
