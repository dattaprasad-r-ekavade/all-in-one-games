package com.datathecodie.witgrid.engine.mazepaint.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.mazepaint.MazePaintCodec
import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintGenerator
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.MazePaintRules
import com.datathecodie.witgrid.engine.mazepaint.MazePaintSolver
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.engine.mazepaint.MazePaintStateCodec
import com.datathecodie.witgrid.engine.mazepaint.Roll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/*
 * Spec tests written from plan section 17.3 (Maze Paint) with hand-made fixtures.
 * Cells are row-major from the top-left; for a 3x3 board: 0 1 2 / 3 4 5 / 6 7 8.
 */
class MazePaintSpecTest {
    // 3x1 open corridor: cells 0 1 2, no walls.
    // RIGHT from 0 slides to the edge at 2 and paints 1 and 2. One roll wins.
    private val corridorThree = MazePaintPuzzle(
        bankId = "mp-spec-corridor",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 3,
        height = 1,
        startCell = 0,
        wallCells = emptySet(),
    )

    // 5x1 corridor with a wall at cell 3: cells 0 1 2 [3 wall] 4.
    // RIGHT from 0 stops at 2 because the wall at 3 blocks it; cell 4 is never reached.
    private val corridorWithWall = MazePaintPuzzle(
        bankId = "mp-spec-wall",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 5,
        height = 1,
        startCell = 0,
        wallCells = setOf(3),
    )

    // 3x3 board with a single wall in the centre (cell 4). Eight open cells.
    // Winning path from 0: RIGHT (ball 2), DOWN (ball 8), LEFT (ball 6), UP (ball 0).
    // Each roll paints at most two new cells on this board, so 4 rolls is the minimum.
    private val ringWithCentreWall = MazePaintPuzzle(
        bankId = "mp-spec-ring",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 3,
        height = 3,
        startCell = 0,
        wallCells = setOf(4),
    )

    // 1x1 board: the only open cell is the start, so the deal is already won.
    private val singleCell = MazePaintPuzzle(
        bankId = "mp-spec-single",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 1,
        height = 1,
        startCell = 0,
        wallCells = emptySet(),
    )

    // 2x1 board: one roll from 0 to 1 paints the last open cell.
    private val pairOfCells = MazePaintPuzzle(
        bankId = "mp-spec-pair",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 2,
        height = 1,
        startCell = 0,
        wallCells = emptySet(),
    )

    private fun stateAt(puzzle: MazePaintPuzzle, ball: Int, painted: Set<Int>, rolls: Int): MazePaintState =
        MazePaintState(puzzle = puzzle, ballCell = ball, paintedCells = painted, rollCount = rolls)

    @Test
    fun rollSlidesToTheBoardEdgeAndPaintsEveryCellItPasses() {
        val start = MazePaintEngine.initialState(corridorThree)
        assertEquals(0, start.ballCell)
        assertEquals(setOf(0), start.paintedCells)
        assertEquals(0, start.rollCount)

        val afterRight = MazePaintEngine.applyAction(start, Roll(MazePaintDirection.RIGHT))
        assertEquals(2, afterRight.ballCell)
        assertEquals(setOf(0, 1, 2), afterRight.paintedCells)
        assertEquals(1, afterRight.rollCount)
    }

    @Test
    fun rollStopsBeforeAWallAndPaintsOnlyTheCellsBeforeIt() {
        val start = MazePaintEngine.initialState(corridorWithWall)
        val afterRight = MazePaintEngine.applyAction(start, Roll(MazePaintDirection.RIGHT))
        assertEquals(2, afterRight.ballCell)
        assertEquals(setOf(0, 1, 2), afterRight.paintedCells)
        assertFalse(afterRight.paintedCells.contains(4))
    }

    @Test
    fun rollsInEveryDirectionFollowTheWinningPathOnTheRingBoard() {
        val start = MazePaintEngine.initialState(ringWithCentreWall)

        val afterRight = MazePaintEngine.applyAction(start, Roll(MazePaintDirection.RIGHT))
        assertEquals(2, afterRight.ballCell)
        assertEquals(setOf(0, 1, 2), afterRight.paintedCells)

        // Down from 2 passes 5 and stops at the bottom edge at 8.
        val afterDown = MazePaintEngine.applyAction(afterRight, Roll(MazePaintDirection.DOWN))
        assertEquals(8, afterDown.ballCell)
        assertEquals(setOf(0, 1, 2, 5, 8), afterDown.paintedCells)

        // Left from 8 passes 7 and stops at the left edge at 6.
        val afterLeft = MazePaintEngine.applyAction(afterDown, Roll(MazePaintDirection.LEFT))
        assertEquals(6, afterLeft.ballCell)
        assertEquals(setOf(0, 1, 2, 5, 6, 7, 8), afterLeft.paintedCells)

        // Up from 6 passes 3 and stops at the top edge at 0.
        val afterUp = MazePaintEngine.applyAction(afterLeft, Roll(MazePaintDirection.UP))
        assertEquals(0, afterUp.ballCell)
        assertEquals(setOf(0, 1, 2, 3, 5, 6, 7, 8), afterUp.paintedCells)
        assertEquals(4, afterUp.rollCount)
    }

    @Test
    fun rollIntoAnAdjacentWallOrBoardEdgeIsIllegal() {
        // Ball at 3 with the wall at 4 directly to its right: no cell can be passed.
        val againstWall = stateAt(ringWithCentreWall, ball = 3, painted = setOf(3), rolls = 0)
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(againstWall, Roll(MazePaintDirection.RIGHT))
        }
        assertEquals(3, MazePaintRules.roll(ringWithCentreWall, 3, MazePaintDirection.RIGHT))
        assertTrue(MazePaintRules.cellsAlongRoll(ringWithCentreWall, 3, MazePaintDirection.RIGHT).isEmpty())

        // Ball at 1 with the wall at 4 directly below: a roll down is blocked.
        val aboveWall = stateAt(ringWithCentreWall, ball = 1, painted = setOf(1), rolls = 0)
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(aboveWall, Roll(MazePaintDirection.DOWN))
        }

        // Ball at the start corner 0 is against the top and left edges.
        val start = MazePaintEngine.initialState(ringWithCentreWall)
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(start, Roll(MazePaintDirection.UP))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(start, Roll(MazePaintDirection.LEFT))
        }

        // Corridor with the wall at 3: after stopping at 2, a second RIGHT is blocked.
        val stopped = MazePaintEngine.applyAction(
            MazePaintEngine.initialState(corridorWithWall),
            Roll(MazePaintDirection.RIGHT),
        )
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyAction(stopped, Roll(MazePaintDirection.RIGHT))
        }
    }

    @Test
    fun paintIsCumulativeAndRollCountGoesUpByOneEachMove() {
        val path = listOf(
            MazePaintDirection.RIGHT,
            MazePaintDirection.DOWN,
            MazePaintDirection.LEFT,
            MazePaintDirection.UP,
        )
        var state = MazePaintEngine.initialState(ringWithCentreWall)
        var previousPainted = state.paintedCells
        path.forEachIndexed { index, direction ->
            state = MazePaintEngine.applyAction(state, Roll(direction))
            assertTrue(state.paintedCells.containsAll(previousPainted))
            assertTrue(state.paintedCells.size > previousPainted.size)
            assertEquals(index + 1, state.rollCount)
            previousPainted = state.paintedCells
        }
    }

    @Test
    fun winNeedsEveryOpenCellPaintedAndIsNotReachedEarly() {
        val afterThreeRolls = stateAt(
            ringWithCentreWall,
            ball = 6,
            painted = setOf(0, 1, 2, 5, 6, 7, 8),
            rolls = 3,
        )
        assertFalse(MazePaintEngine.isWon(ringWithCentreWall, afterThreeRolls))
        assertFalse(MazePaintRules.isWon(ringWithCentreWall, afterThreeRolls.paintedCells))

        val afterFourRolls = MazePaintEngine.applyAction(afterThreeRolls, Roll(MazePaintDirection.UP))
        assertTrue(MazePaintEngine.isWon(ringWithCentreWall, afterFourRolls))
        assertTrue(MazePaintRules.isWon(ringWithCentreWall, afterFourRolls.paintedCells))
    }

    @Test
    fun dealStartIsNotWonWhenOpenCellsRemainAndIsWonForASingleCell() {
        assertFalse(MazePaintEngine.isWon(corridorThree, MazePaintEngine.initialState(corridorThree)))
        assertFalse(MazePaintEngine.isWon(ringWithCentreWall, MazePaintEngine.initialState(ringWithCentreWall)))
        assertTrue(MazePaintEngine.isWon(singleCell, MazePaintEngine.initialState(singleCell)))
    }

    @Test
    fun boardsOfSizeOneAndTwoFinishInTheExpectedNumberOfRolls() {
        val single = MazePaintEngine.initialState(singleCell)
        assertFalse(MazePaintEngine.isLost(singleCell, single))
        assertEquals(null, MazePaintEngine.hintAction(singleCell, single))

        val pair = MazePaintEngine.applyAction(
            MazePaintEngine.initialState(pairOfCells),
            Roll(MazePaintDirection.RIGHT),
        )
        assertEquals(1, pair.ballCell)
        assertEquals(setOf(0, 1), pair.paintedCells)
        assertTrue(MazePaintEngine.isWon(pairOfCells, pair))
        assertEquals(1, pair.rollCount)
    }

    @Test
    fun isLostIsFalseAtDealStartAndNeverBecomesTrueDuringPlay() {
        val path = listOf(
            MazePaintDirection.RIGHT,
            MazePaintDirection.DOWN,
            MazePaintDirection.LEFT,
            MazePaintDirection.UP,
        )
        var state = MazePaintEngine.initialState(ringWithCentreWall)
        assertFalse(MazePaintEngine.isLost(ringWithCentreWall, state))
        for (direction in path) {
            state = MazePaintEngine.applyAction(state, Roll(direction))
            assertFalse(MazePaintEngine.isLost(ringWithCentreWall, state))
        }
        assertTrue(MazePaintEngine.isWon(ringWithCentreWall, state))
        assertFalse(MazePaintEngine.isLost(ringWithCentreWall, state))

        // Maze Paint has no fail state, so there is nothing for a continue action to restore.
        assertThrows(IllegalArgumentException::class.java) {
            MazePaintEngine.applyContinue(state)
        }
    }

    @Test
    fun hintsAreLegalShortestMovesAndReachAWinInFourRolls() {
        var state = MazePaintEngine.initialState(ringWithCentreWall)
        val firstHint = MazePaintEngine.hintAction(ringWithCentreWall, state)
        assertTrue(firstHint == Roll(MazePaintDirection.RIGHT) || firstHint == Roll(MazePaintDirection.DOWN))

        var steps = 0
        while (!MazePaintEngine.isWon(ringWithCentreWall, state)) {
            val hint = requireNotNull(MazePaintEngine.hintAction(ringWithCentreWall, state)) {
                "A winnable maze must give a hint until it is won"
            }
            state = MazePaintEngine.applyAction(state, hint)
            steps++
            assertTrue(steps <= 4, "Hints must not take more than the shortest 4 rolls")
        }
        assertEquals(4, state.rollCount)
        assertEquals(null, MazePaintEngine.hintAction(ringWithCentreWall, state))
    }

    @Test
    fun solverReturnsAShortestWinningPathThatReplaysToAWin() {
        val start = MazePaintEngine.initialState(ringWithCentreWall)
        val solution = MazePaintSolver.solve(ringWithCentreWall, start)
        assertTrue(solution != null)
        val rolls = requireNotNull(solution)
        assertEquals(4, rolls.size)

        var state = start
        rolls.forEach { roll -> state = MazePaintEngine.applyAction(state, roll) }
        assertTrue(MazePaintEngine.isWon(ringWithCentreWall, state))
    }

    @Test
    fun codecRoundTripsPuzzlesAndStatesIncludingAfterAWin() {
        val encoded = MazePaintEngine.encodePuzzle(ringWithCentreWall)
        assertEquals(ringWithCentreWall, MazePaintEngine.decodePuzzle(encoded))
        assertEquals(ringWithCentreWall, MazePaintCodec.decodeLine(MazePaintCodec.encodePuzzle(ringWithCentreWall)))

        val midState = MazePaintEngine.applyAction(
            MazePaintEngine.initialState(ringWithCentreWall),
            Roll(MazePaintDirection.RIGHT),
        )
        assertEquals(midState, MazePaintStateCodec.decode(MazePaintStateCodec.encode(midState)))
        assertEquals(midState, MazePaintEngine.decodeState(MazePaintEngine.encodeState(midState)))

        val won = MazePaintEngine.applyAction(
            MazePaintEngine.applyAction(
                MazePaintEngine.applyAction(midState, Roll(MazePaintDirection.DOWN)),
                Roll(MazePaintDirection.LEFT),
            ),
            Roll(MazePaintDirection.UP),
        )
        assertTrue(MazePaintEngine.isWon(ringWithCentreWall, won))
        assertEquals(won, MazePaintStateCodec.decode(MazePaintStateCodec.encode(won)))
    }

    @Test
    fun seedOneLevelsInEachPackAreDeterministicWinnableAndSolvedByHints() {
        for (pack in Pack.entries) {
            val firstStream = SplitMix64(1L)
            val secondStream = SplitMix64(1L)
            val firstLevels = List(10) { MazePaintEngine.generate(firstStream, pack) }
            val secondLevels = List(10) { MazePaintEngine.generate(secondStream, pack) }
            assertEquals(firstLevels, secondLevels, "Seed 1 must give the same levels for $pack")

            for (level in firstLevels) {
                assertEquals(pack, level.pack)
                assertEquals(level, MazePaintEngine.decodePuzzle(MazePaintEngine.encodePuzzle(level)))

                // Winnable: the solver finds a path, and hints alone reach a win.
                val start = MazePaintEngine.initialState(level)
                val solution = MazePaintSolver.solve(level, start)
                assertTrue(solution != null, "Seed 1 level in $pack must be winnable")

                var state = start
                var hintSteps = 0
                while (!MazePaintEngine.isWon(level, state)) {
                    val hint = requireNotNull(MazePaintEngine.hintAction(level, state)) {
                        "Hints must reach a win in $pack"
                    }
                    state = MazePaintEngine.applyAction(state, hint)
                    hintSteps++
                    assertTrue(hintSteps <= 1000, "Hint path too long in $pack")
                }
                assertFalse(MazePaintEngine.isLost(level, state))
            }
        }
    }

    @Test
    fun packsAreOrderedByShortestSolutionLength() {
        val totalsByPack = Pack.entries.associateWith { pack ->
            val stream = SplitMix64(1L)
            val config = MazePaintGenerator.configFor(pack)
            var total = 0
            repeat(10) {
                val level = MazePaintEngine.generate(stream, pack)
                val rolls = requireNotNull(MazePaintSolver.solve(level, MazePaintEngine.initialState(level)))
                assertTrue(
                    rolls.size in config.minSolutionRolls..config.maxSolutionRolls,
                    "Solution length ${rolls.size} outside the $pack band",
                )
                total += rolls.size
            }
            total
        }

        // Interpretation: "pack by shortest solution length" means harder packs need at least as
        // many rolls over the same ten seed-1 levels. Sums keep the comparison in integers.
        val ordered = listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD, Pack.EXPERT)
        for (index in 0 until ordered.size - 1) {
            assertTrue(
                totalsByPack.getValue(ordered[index]) <= totalsByPack.getValue(ordered[index + 1]),
                "${ordered[index]} levels must not need more rolls in total than ${ordered[index + 1]}",
            )
        }
    }
}
