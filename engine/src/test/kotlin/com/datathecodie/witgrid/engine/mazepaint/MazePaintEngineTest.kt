package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MazePaintEngineTest {
    private val fixture = MazePaintPuzzle(
        bankId = "mp-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 4,
        height = 3,
        startCell = 4,
        wallCells = setOf(1, 3, 7, 11),
    )

    @Test
    fun bankLineRoundTripsAndUsesCanonicalWallOrder() {
        val puzzle = fixture.copy(wallCells = linkedSetOf(11, 1, 7, 3))
        val encoded = MazePaintCodec.encodePuzzle(puzzle)
        assertEquals("mp-fixture|8|4x3;4;1,3,7,11|EASY|d1", encoded)
        assertEquals(puzzle, MazePaintCodec.decodeLine(encoded))
        assertEquals("mazepaint", MazePaintEngine.id)
        assertEquals(puzzle, MazePaintEngine.decodePuzzle(MazePaintEngine.encodePuzzle(puzzle)))
    }

    @Test
    fun duplicateAndUnsortedWallsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp-fixture|8|4x3;4;3,1,3|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp-fixture|8|4x3;4;11,1,7,3|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp-fixture|8|4x3;4;1,1,3|EASY|d1")
        }
        assertEquals(fixture, MazePaintCodec.decodeLine("mp-fixture|8|4x3;4;1,3,7,11|EASY|d1"))
    }

    @Test
    fun malformedPuzzlePayloadAndLayoutAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp|8|4x3;4;1|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp|8|4x3;1;1,3,7,11|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintCodec.decodeLine("mp|7|4x3;4;1,3,7,11|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintPuzzle("mp", Pack.EASY, "d1", 2, 2, 0, setOf(0))
        }
    }

    @Test
    fun rollsStopAtWallsAndBoardEdgesAndPaintEveryTraversedCell() {
        val start = MazePaintEngine.initialState(fixture)
        assertEquals(4, start.ballCell)
        assertEquals(setOf(4), start.paintedCells)
        assertEquals(0, start.rollCount)

        val right = MazePaintEngine.applyAction(start, Roll(MazePaintDirection.RIGHT))
        assertEquals(6, right.ballCell)
        assertEquals(setOf(4, 5, 6), right.paintedCells)
        assertEquals(1, right.rollCount)

        val down = MazePaintEngine.applyAction(right, Roll(MazePaintDirection.DOWN))
        assertEquals(10, down.ballCell)
        assertTrue(down.paintedCells.contains(10))
        assertEquals(2, down.rollCount)

        val left = MazePaintEngine.applyAction(right, Roll(MazePaintDirection.LEFT))
        assertEquals(4, left.ballCell)
        assertTrue(left.paintedCells.contains(5))
        val up = MazePaintEngine.applyAction(left, Roll(MazePaintDirection.UP))
        assertEquals(0, up.ballCell)
        assertTrue(up.paintedCells.containsAll(setOf(4, 0)))
    }

    @Test
    fun blockedRollIsIllegalAndMazeNeverBecomesLost() {
        val start = MazePaintEngine.initialState(fixture)
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(start, Roll(MazePaintDirection.LEFT))
        }
        assertFalse(MazePaintEngine.isLost(fixture, start))
        assertFalse(MazePaintEngine.isWon(fixture, start))
    }

    @Test
    fun winRequiresEveryOpenCellAndIgnoresWallCells() {
        val singleCellMaze = fixture.copy(width = 1, height = 1, startCell = 0, wallCells = emptySet())
        val start = MazePaintEngine.initialState(singleCellMaze)
        assertTrue(MazePaintRules.isWon(singleCellMaze, start.paintedCells))
        assertTrue(MazePaintEngine.isWon(singleCellMaze, start))
        assertTrue(MazePaintRules.isOpen(singleCellMaze, 0))
        assertFalse(MazePaintRules.isOpen(singleCellMaze, 1))
    }

    @Test
    fun stateCodecRoundTripsAndRejectsInvalidState() {
        val mid = MazePaintEngine.applyAction(
            MazePaintEngine.initialState(fixture),
            Roll(MazePaintDirection.RIGHT),
        )
        assertEquals(mid, MazePaintStateCodec.decode(MazePaintStateCodec.encode(mid)))
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintStateCodec.encode(mid.copy(ballCell = 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintStateCodec.decode(byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun hintsAloneReachAWinAndStopAfterWinning() {
        var state = MazePaintEngine.initialState(fixture)
        var hintCount = 0
        while (!MazePaintEngine.isWon(fixture, state)) {
            val hint = MazePaintEngine.hintAction(fixture, state)
            assertTrue(hint != null)
            state = MazePaintEngine.applyAction(state, requireNotNull(hint))
            hintCount++
            assertTrue(hintCount <= 100)
        }

        assertTrue(MazePaintEngine.isWon(fixture, state))
        assertEquals(null, MazePaintEngine.hintAction(fixture, state))
    }

    @Test
    fun solverFindsAWinningPathAndHonoursItsExplorationLimit() {
        val start = MazePaintEngine.initialState(fixture)
        val solution = MazePaintSolver.solve(fixture, start)
        assertTrue(solution != null)
        val shortestSolution = requireNotNull(solution)
        var state = start
        shortestSolution.forEach { action -> state = MazePaintEngine.applyAction(state, action) }
        assertTrue(MazePaintEngine.isWon(fixture, state))
        assertEquals(null, MazePaintSolver.solve(fixture, start, maxExploredStates = 1))
        assertEquals(null, MazePaintSolver.solve(fixture, start, maxDepth = shortestSolution.size - 1))
        assertEquals(shortestSolution, MazePaintSolver.solve(fixture, start, maxDepth = shortestSolution.size))
        assertEquals(emptyList<Roll>(), MazePaintSolver.solve(fixture, state))
    }

    @Test
    fun mazePaintDoesNotAllowContinue() {
        val start = MazePaintEngine.initialState(fixture)
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyContinue(start)
        }
    }

    @Test
    fun seedOneGeneratesTenWinnableLevelsInEveryPackDeterministically() {
        for (pack in Pack.entries) {
            val firstStream = SplitMix64(1L)
            val secondStream = SplitMix64(1L)
            repeat(10) {
                val first = MazePaintEngine.generate(firstStream, pack)
                val second = MazePaintEngine.generate(secondStream, pack)
                assertEquals(first, second)
                assertEquals(pack, first.pack)
                assertEquals(MazePaintGenerator.configFor(pack).difficulty, first.difficulty)
                assertTrue(MazePaintSolver.solve(first, MazePaintEngine.initialState(first)) != null)
            }
        }
    }
}
