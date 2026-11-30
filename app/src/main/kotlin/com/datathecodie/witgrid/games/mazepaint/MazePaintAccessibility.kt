package com.datathecodie.witgrid.games.mazepaint

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState

internal enum class MazePaintCellState {
    WALL,
    BALL_PAINTED,
    BALL,
    PAINTED,
    UNPAINTED,
}

/** What TalkBack should say is in this cell: a wall, the ball, paint, or an open unpainted cell. */
internal fun mazePaintCellState(puzzle: MazePaintPuzzle, state: MazePaintState, cell: Int): MazePaintCellState {
    require(cell in 0 until puzzle.width * puzzle.height) { "Cell is outside the maze" }
    if (cell in puzzle.wallCells) return MazePaintCellState.WALL
    val ball = cell == state.ballCell
    val painted = cell in state.paintedCells
    return when {
        ball && painted -> MazePaintCellState.BALL_PAINTED
        ball -> MazePaintCellState.BALL
        painted -> MazePaintCellState.PAINTED
        else -> MazePaintCellState.UNPAINTED
    }
}

internal fun mazePaintCellStateLabel(cellState: MazePaintCellState): Int = when (cellState) {
    MazePaintCellState.WALL -> R.string.mazepaint_cell_wall
    MazePaintCellState.BALL_PAINTED -> R.string.mazepaint_cell_ball_painted
    MazePaintCellState.BALL -> R.string.mazepaint_cell_ball
    MazePaintCellState.PAINTED -> R.string.mazepaint_cell_painted
    MazePaintCellState.UNPAINTED -> R.string.mazepaint_cell_unpainted
}

internal fun mazePaintRollLabel(direction: MazePaintDirection): Int = when (direction) {
    MazePaintDirection.UP -> R.string.mazepaint_roll_up
    MazePaintDirection.DOWN -> R.string.mazepaint_roll_down
    MazePaintDirection.LEFT -> R.string.mazepaint_roll_left
    MazePaintDirection.RIGHT -> R.string.mazepaint_roll_right
}

/** Directions a TalkBack user can roll, in compass order, skipping rolls that cannot move. */
internal fun mazePaintRollDirections(puzzle: MazePaintPuzzle, state: MazePaintState): List<MazePaintDirection> =
    MazePaintDirection.entries.filter { MazePaintBoardInput.canRoll(puzzle, state, it) }
