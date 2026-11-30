package com.datathecodie.witgrid.games.numbermerge

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction

/** Row, column and tile contents for one Number Merge cell. Rows and columns are 1-based. */
internal data class NumberMergeCellAccessibility(
    val row: Int,
    val column: Int,
    val empty: Boolean,
    val tile: Int,
)

internal fun numberMergeCellAccessibility(row: Int, column: Int, tile: Int): NumberMergeCellAccessibility {
    require(row >= 0 && column >= 0) { "Cell is outside the board" }
    require(tile >= 0) { "Tile value is negative" }
    return NumberMergeCellAccessibility(
        row = row + 1,
        column = column + 1,
        empty = tile == 0,
        tile = tile,
    )
}

internal fun numberMergeSwipeLabel(action: NumberMergeAction): Int = when (action) {
    NumberMergeAction.LEFT -> R.string.numbermerge_swipe_left
    NumberMergeAction.RIGHT -> R.string.numbermerge_swipe_right
    NumberMergeAction.UP -> R.string.numbermerge_swipe_up
    NumberMergeAction.DOWN -> R.string.numbermerge_swipe_down
}
