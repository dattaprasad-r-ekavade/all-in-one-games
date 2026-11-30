package com.datathecodie.witgrid.games.sliding

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingState

/** Row, column, tile or blank, and whether that tile can slide. Rows and columns are 1-based. */
internal data class SlidingCellAccessibility(
    val row: Int,
    val column: Int,
    val blank: Boolean,
    val tile: Int,
    val movable: Boolean,
)

internal fun slidingCellAccessibility(state: SlidingState, cell: Int): SlidingCellAccessibility {
    require(cell in state.tiles.indices) { "Cell is outside the board" }
    val size = state.puzzle.size
    val tile = state.tiles[cell]
    val blank = state.tiles.indexOf(0)
    val row = cell / size
    val column = cell % size
    val blankRow = blank / size
    val blankColumn = blank % size
    val movable = tile != 0 &&
        !SlidingEngine.isWon(state.puzzle, state) &&
        kotlin.math.abs(row - blankRow) + kotlin.math.abs(column - blankColumn) == 1
    return SlidingCellAccessibility(
        row = row + 1,
        column = column + 1,
        blank = tile == 0,
        tile = tile,
        movable = movable,
    )
}

internal fun slidingContentLabel(cell: SlidingCellAccessibility): Int =
    if (cell.blank) R.string.sliding_cell_blank else R.string.sliding_cell_tile

internal fun slidingMovementLabel(cell: SlidingCellAccessibility): Int =
    if (cell.movable) R.string.sliding_cell_movable else R.string.sliding_cell_not_movable

internal fun slidingUndoLabel(): Int = R.string.board_undo_action
