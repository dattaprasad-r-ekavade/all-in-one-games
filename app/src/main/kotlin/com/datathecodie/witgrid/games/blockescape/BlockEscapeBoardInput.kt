package com.datathecodie.witgrid.games.blockescape

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeSolver
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.SlideBlock

internal object BlockEscapeBoardInput {
    fun blockAt(state: BlockEscapeState, row: Int, column: Int): BlockEscapeBlock? {
        if (row !in 0 until state.puzzle.boardSize || column !in 0 until state.puzzle.boardSize) return null
        return state.blocks.firstOrNull { block ->
            if (block.orientation == BlockOrientation.HORIZONTAL) {
                row == block.row && column in block.column until block.column + block.length
            } else {
                column == block.column && row in block.row until block.row + block.length
            }
        }
    }

    fun actionForDrag(state: BlockEscapeState, blockId: Int, deltaX: Float, deltaY: Float, cellSizePx: Float): SlideBlock? {
        require(cellSizePx > 0f) { "Cell size must be positive" }
        val block = state.blocks.firstOrNull { it.id == blockId } ?: return null
        val delta = if (block.orientation == BlockOrientation.HORIZONTAL) deltaX else deltaY
        val cells = kotlin.math.round(delta / cellSizePx).toInt()
        if (cells == 0) return null
        val direction = cells.compareTo(0)
        for (steps in kotlin.math.abs(cells) downTo 1) {
            val action = SlideBlock(blockId, steps * direction)
            if (BlockEscapeRules.isLegalMove(state, action)) return action
        }
        return null
    }

    /** A TalkBack activation follows the shortest known route by one legal move. */
    fun accessibilityAction(state: BlockEscapeState, blockId: Int): SlideBlock? =
        BlockEscapeSolver.shortestSolution(state)?.firstOrNull()?.takeIf { it.block == blockId }
}
