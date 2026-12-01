package com.datathecodie.witgrid.games.mazepaint

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mazepaint.MazePaintCodec
import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.Roll
import com.datathecodie.witgrid.games.BankSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.InputStream

class MazePaintGameModuleTest {
    @Test
    fun onlyPaintedFloorHasTheNonColorMark() {
        val puzzle = MazePaintPuzzle(
            bankId = "mark-test",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 2,
            height = 2,
            startCell = 0,
            wallCells = emptySet(),
        )
        val state = MazePaintGameModule.engine.initialState(puzzle)
        val painted = state.copy(paintedCells = setOf(1))

        assertTrue(mazePaintHasVisibleMark(painted, 1))
        assertFalse(mazePaintHasVisibleMark(state, 1))
    }

    @Test
    fun swipeRollsFixtureToCompletionThroughGameModule() {
        val puzzle = MazePaintPuzzle(
            bankId = "mp-easy-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 2,
            height = 1,
            startCell = 0,
            wallCells = emptySet(),
        )
        val intro = puzzle.copy(bankId = "MP-INTRO-01")
        val bank = FakeBankSource(
            mapOf(
                "bank/mazepaint-easy.txt.gz" to MazePaintCodec.encodePuzzle(puzzle),
                "bank/mazepaint-intro.txt" to MazePaintCodec.encodePuzzle(intro),
            ),
        )
        val module = MazePaintGameModule
        val level = module.loadLevel(module.firstLevelRef(Pack.EASY, bank), bank)
        var state = module.newState(level)

        assertFalse(module.isWon(level, state))
        val direction = MazePaintBoardInput.directionForSwipe(
            horizontal = 100f,
            vertical = 2f,
            threshold = 24f,
        ) ?: error("Fixture swipe should resolve to a direction")
        assertEquals(MazePaintDirection.RIGHT, direction)
        assertTrue(MazePaintBoardInput.canRoll(puzzle, state, direction))
        state = module.applyAction(state, Roll(direction))

        assertTrue(module.isWon(level, state))
        assertFalse(module.isLost(level, state))
    }

    @Test
    fun swipeMappingRejectsShortGesturesAndStationaryRolls() {
        assertEquals(null, MazePaintBoardInput.directionForSwipe(horizontal = 8f, vertical = 3f, threshold = 24f))
        assertEquals(
            MazePaintDirection.UP,
            MazePaintBoardInput.directionForSwipe(horizontal = 2f, vertical = -80f, threshold = 24f),
        )

        val puzzle = MazePaintPuzzle(
            bankId = "mp-single-cell",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 1,
            height = 1,
            startCell = 0,
            wallCells = emptySet(),
        )
        val state = MazePaintGameModule.engine.initialState(puzzle)
        assertFalse(MazePaintBoardInput.canRoll(puzzle, state, MazePaintDirection.RIGHT))
    }

    @Test
    fun cellStateAndRollActionsDescribeTheBoard() {
        val puzzle = MazePaintPuzzle(
            bankId = "mp-a11y",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 4,
            height = 3,
            startCell = 4,
            wallCells = setOf(1, 3, 7, 11),
        )
        val state = MazePaintGameModule.engine.initialState(puzzle)
        assertEquals(MazePaintCellState.WALL, mazePaintCellState(puzzle, state, 1))
        assertEquals(MazePaintCellState.BALL_PAINTED, mazePaintCellState(puzzle, state, 4))
        assertEquals(MazePaintCellState.UNPAINTED, mazePaintCellState(puzzle, state, 5))
        assertEquals(R.string.mazepaint_cell_wall, mazePaintCellStateLabel(MazePaintCellState.WALL))
        assertEquals(R.string.mazepaint_cell_ball_painted, mazePaintCellStateLabel(MazePaintCellState.BALL_PAINTED))
        assertEquals(R.string.mazepaint_cell_unpainted, mazePaintCellStateLabel(MazePaintCellState.UNPAINTED))
        val rolls = mazePaintRollDirections(puzzle, state)
        assertTrue(rolls.contains(MazePaintDirection.RIGHT))
        assertFalse(rolls.contains(MazePaintDirection.LEFT))
        assertEquals(R.string.mazepaint_roll_right, mazePaintRollLabel(MazePaintDirection.RIGHT))
        assertEquals(0f, MazePaintBallMotion.openingProgress(fromCell = 4, toCell = 6, reduceMotion = false), 0f)
        assertEquals(1f, MazePaintBallMotion.openingProgress(fromCell = 4, toCell = 6, reduceMotion = true), 0f)
        assertEquals(1f, MazePaintBallMotion.openingProgress(fromCell = 4, toCell = 4, reduceMotion = false), 0f)
        val origin = MazePaintBallMotion.center(fromCell = 4, toCell = 6, width = 4, progress = 0f)
        val destination = MazePaintBallMotion.center(fromCell = 4, toCell = 6, width = 4, progress = 1f)
        assertEquals(0f, origin.first, 0f)
        assertEquals(1f, origin.second, 0f)
        assertEquals(2f, destination.first, 0f)
        assertEquals(1f, destination.second, 0f)
    }

    @Test
    fun aRollThatInterruptsAnAnimationStartsAtTheEndOfTheInterruptedRoll() {
        val track = MazePaintBallTrack(4)
        assertEquals(4, track.fromCell)
        track.moveTo(6)
        track.moveTo(6)
        assertEquals(4, track.fromCell)
        track.moveTo(10)
        assertEquals(6, track.fromCell)
    }

    private class FakeBankSource(private val files: Map<String, String>) : BankSource {
        override fun open(path: String): InputStream {
            val text = files[path] ?: throw FileNotFoundException(path)
            return ByteArrayInputStream("$text\n".toByteArray(Charsets.UTF_8))
        }
    }
}
