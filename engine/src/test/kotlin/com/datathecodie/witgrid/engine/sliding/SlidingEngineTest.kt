package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlidingEngineTest {
    private val goal3 = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
    private val oneSlideFromGoal = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8)
    private val puzzle = SlidingPuzzle(
        bankId = "sl-easy-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        size = 3,
        initialTiles = oneSlideFromGoal,
    )

    @Test
    fun packSizesMatchPlan() {
        assertEquals("sliding", SlidingEngine.id)
        assertEquals(3, SlidingRules.expectedSize(Pack.EASY))
        assertEquals(4, SlidingRules.expectedSize(Pack.MEDIUM))
        assertEquals(5, SlidingRules.expectedSize(Pack.HARD))
        assertEquals(6, SlidingRules.expectedSize(Pack.EXPERT))
    }

    @Test
    fun validationAcceptsOnlyCompletePermutations() {
        SlidingRules.validateTiles(3, goal3)
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.validateTiles(3, listOf(1, 2, 3, 4, 5, 6, 7, 8, 8))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.validateTiles(1, listOf(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.validateTiles(3, listOf(1, 2, 3))
        }
    }

    @Test
    fun parityRecognizesSolvableAndUnsolvableOddAndEvenBoards() {
        val goal4 = (1..15).toList() + 0
        val oneSlide4 = (1..14).toList() + listOf(0, 15)
        val unsolvable4 = (1..13).toList() + listOf(15, 14, 0)

        assertTrue(SlidingRules.isSolvable(3, goal3))
        assertTrue(SlidingRules.isSolvable(3, oneSlideFromGoal))
        assertFalse(SlidingRules.isSolvable(3, listOf(1, 2, 3, 4, 5, 6, 8, 7, 0)))
        assertTrue(SlidingRules.isSolvable(4, goal4))
        assertTrue(SlidingRules.isSolvable(4, oneSlide4))
        assertFalse(SlidingRules.isSolvable(4, unsolvable4))
    }

    @Test
    fun slideMovesOnlyAnAdjacentTileAndReturnsAnIndependentBoard() {
        val next = SlidingRules.applySlide(oneSlideFromGoal, 3, SlideTile(cell = 8))
        assertEquals(goal3, next)
        assertEquals(oneSlideFromGoal, puzzle.initialTiles)
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(oneSlideFromGoal, 3, SlideTile(cell = 5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingRules.applySlide(oneSlideFromGoal, 3, SlideTile(cell = 9))
        }
    }

    @Test
    fun oneLegalActionWinsAndLevelNeverReportsLost() {
        val start = SlidingEngine.initialState(puzzle)
        assertFalse(SlidingEngine.isWon(puzzle, start))
        assertFalse(SlidingRules.isWon(3, start.tiles))
        assertFalse(SlidingEngine.isLost(puzzle, start))

        val won = SlidingEngine.applyAction(start, SlideTile(cell = 8))
        assertTrue(SlidingEngine.isWon(puzzle, won))
        assertTrue(SlidingRules.isWon(3, won.tiles))
        assertFalse(SlidingEngine.isLost(puzzle, won))
        assertEquals(1, won.moveCount)
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.applyAction(won, SlideTile(cell = 7))
        }
    }

    @Test
    fun puzzleBankLineRoundTripsCanonically() {
        val line = SlidingEngine.encodePuzzle(puzzle)
        assertEquals("sl-easy-fixture|3|1,2,3,4,5,6,7,0,8|EASY|d1", line)
        assertEquals(puzzle, SlidingEngine.decodePuzzle(line))
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.decodePuzzle("sl-bad|4|1,2,3,4,5,6,7,8,0|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.decodePuzzle("sl-unsolvable|3|1,2,3,4,5,6,8,7,0|EASY|d1")
        }
    }

    @Test
    fun payloadRequiresCanonicalSolvablePermutation() {
        assertEquals(oneSlideFromGoal, SlidingCodec.decodePayload("1,2,3,4,5,6,7,0,8", 3))
        assertThrows(IllegalArgumentException::class.java) {
            SlidingCodec.decodePayload("01,2,3,4,5,6,7,0,8", 3)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SlidingCodec.decodePayload("1,2,3,4,5,6,8,7,0", 3)
        }
    }

    @Test
    fun stateSaveRoundTripsMidLevelAndAfterWin() {
        val start = SlidingEngine.initialState(puzzle)
        assertEquals(start, SlidingEngine.decodeState(SlidingEngine.encodeState(start)))

        val won = SlidingEngine.applyAction(start, SlideTile(cell = 8))
        assertEquals(won, SlidingEngine.decodeState(SlidingEngine.encodeState(won)))
    }

    @Test
    fun malformedStateIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.decodeState(byteArrayOf(1, 2, 3))
        }
        val invalidState = SlidingState(puzzle, listOf(1, 2, 3, 4, 5, 6, 8, 7, 0), moveCount = 0)
        assertThrows(IllegalArgumentException::class.java) {
            SlidingEngine.encodeState(invalidState)
        }
    }

    @Test
    fun generatorUsesPackSizesAndProducesDeterministicSolvableLevels() {
        for (pack in Pack.values()) {
            val stream = SplitMix64(1L)
            val levels = List(10) { SlidingEngine.generate(stream, pack) }
            val repeatedStream = SplitMix64(1L)
            val repeatedLevels = List(10) { SlidingEngine.generate(repeatedStream, pack) }
            assertEquals(levels, repeatedLevels)
            assertEquals(10, levels.size)
            assertTrue(levels.all { SlidingRules.isSolvable(it.size, it.initialTiles) })
            assertTrue(levels.all { it.size == SlidingRules.expectedSize(pack) })
            assertTrue(levels.all { it.pack == pack })
            assertTrue(levels.all { it.difficulty == "d${pack.ordinal + 1}" })
            assertTrue(levels.all { !SlidingRules.isWon(it.size, it.initialTiles) })
            assertTrue(
                levels.all {
                    SlidingRules.manhattanDistance(it.size, it.initialTiles) >=
                        SlidingGenerator.configFor(pack).minManhattan
                },
            )
        }
    }

    @Test
    fun solverFindsShortestPathAndDistinguishesInvalidParityAndLimits() {
        val twoMovesAway = listOf(1, 2, 3, 4, 5, 6, 0, 7, 8)
        val solved = SlidingSolver.solveShortest(twoMovesAway, 3)
        assertTrue(solved is SlidingSolver.SolveResult.Solved)
        val shortestActions = (solved as SlidingSolver.SolveResult.Solved).actions
        assertEquals(2, shortestActions.size)
        var resultTiles = twoMovesAway
        for (action in shortestActions) resultTiles = SlidingRules.applySlide(resultTiles, 3, action)
        assertEquals(goal3, resultTiles)
        assertEquals(
            SlidingSolver.SolveResult.Unsolvable,
            SlidingSolver.solveShortest(listOf(1, 2, 3, 4, 5, 6, 8, 7, 0), 3),
        )
        assertEquals(
            SlidingSolver.SolveResult.LimitReached,
            SlidingSolver.solveShortest(oneSlideFromGoal, 3, maxExploredStates = 1),
        )
        assertEquals(
            SlidingSolver.SolveResult.Solved(emptyList(), 0),
            SlidingSolver.solveShortest(goal3, 3),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SlidingSolver.solveShortest(oneSlideFromGoal, 3, maxExploredStates = 0)
        }
    }

    @Test
    fun hintsOnlyReachTheGoalAndReturnNoHintForWonBoard() {
        assertEquals(SlideTile(cell = 8), SlidingSolver.hintAction(oneSlideFromGoal, 3))
        var state = SlidingEngine.initialState(puzzle)
        while (!SlidingEngine.isWon(puzzle, state)) {
            val hint = SlidingEngine.hintAction(puzzle, state)
            assertNotNull(hint)
            state = SlidingEngine.applyAction(state, requireNotNull(hint))
        }
        assertNull(SlidingEngine.hintAction(puzzle, state))
    }

    @Test
    fun oneHintSharesOneNodeBudgetOverItsWholePath() {
        val explored = intArrayOf(0)
        val hard = listOf(8, 6, 7, 2, 5, 4, 3, 0, 1)
        assertTrue(SlidingSolver.hintAction(hard, 3, explored) != null)
        assertTrue(explored[0] <= SlidingSolver.HINT_NODE_LIMIT_SMALL)

        explored[0] = 0
        val mixed = listOf(3, 2, 1, 8, 6, 7, 5, 0, 4)
        assertTrue(SlidingSolver.hintAction(mixed, 3, explored) != null)
        assertTrue(explored[0] <= SlidingSolver.HINT_NODE_LIMIT_SMALL)
    }

    @Test
    fun packDistanceRisesFromEasyToExpert() {
        val distances = Pack.entries.map { SlidingGenerator.configFor(it).minManhattan }
        assertEquals(listOf(8, 18, 34, 56), distances)
        assertTrue(distances.zipWithNext().all { (lower, higher) -> lower < higher })
    }
}
