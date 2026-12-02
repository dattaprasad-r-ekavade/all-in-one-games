package com.datathecodie.witgrid.games.blockescape

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.SlideBlock

internal enum class BlockMoveDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN,
}

internal data class BlockAccessibilityMove(
    val direction: BlockMoveDirection,
    val action: SlideBlock,
)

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
        if (block.isKey &&
            block.orientation == BlockOrientation.HORIZONTAL &&
            cells > 0 &&
            block.column + cells + block.length > state.puzzle.boardSize
        ) {
            val exitAction = SlideBlock(blockId, state.puzzle.boardSize - block.column)
            if (BlockEscapeRules.isLegalMove(state, exitAction)) return exitAction
        }
        val direction = cells.compareTo(0)
        for (steps in kotlin.math.abs(cells) downTo 1) {
            val action = SlideBlock(blockId, steps * direction)
            if (BlockEscapeRules.isLegalMove(state, action)) return action
        }
        return null
    }

    /** A quick flick moves the block to the furthest legal cell in the flicked direction. */
    fun actionForSwipe(state: BlockEscapeState, blockId: Int, deltaX: Float, deltaY: Float): SlideBlock? {
        val block = state.blocks.firstOrNull { it.id == blockId } ?: return null
        val delta = if (block.orientation == BlockOrientation.HORIZONTAL) deltaX else deltaY
        if (delta == 0f || state.escaped) return null
        val direction = if (delta > 0f) 1 else -1
        for (steps in state.puzzle.boardSize downTo 1) {
            val action = SlideBlock(blockId, steps * direction)
            if (BlockEscapeRules.isLegalMove(state, action)) return action
        }
        return null
    }

    /** Legal one-step accessibility moves for one block, including the key block's exit slide at the edge. */
    fun accessibilityMoves(state: BlockEscapeState, blockId: Int): List<BlockAccessibilityMove> {
        if (state.escaped) return emptyList()
        val block = state.blocks.firstOrNull { it.id == blockId } ?: return emptyList()
        val candidates = if (block.orientation == BlockOrientation.HORIZONTAL) {
            val rightSteps = if (
                block.isKey &&
                block.column + block.length == state.puzzle.boardSize
            ) {
                state.puzzle.boardSize - block.column
            } else {
                1
            }
            listOf(
                BlockAccessibilityMove(BlockMoveDirection.LEFT, SlideBlock(blockId, -1)),
                BlockAccessibilityMove(BlockMoveDirection.RIGHT, SlideBlock(blockId, rightSteps)),
            )
        } else {
            listOf(
                BlockAccessibilityMove(BlockMoveDirection.UP, SlideBlock(blockId, -1)),
                BlockAccessibilityMove(BlockMoveDirection.DOWN, SlideBlock(blockId, 1)),
            )
        }
        return candidates.filter { BlockEscapeRules.isLegalMove(state, it.action) }
    }

    /** Single-tap activation slides one legal step forward along the block's axis, or back if forward is blocked. */
    fun accessibilityAction(state: BlockEscapeState, blockId: Int): SlideBlock? {
        val moves = accessibilityMoves(state, blockId)
        return moves.firstOrNull {
            it.direction == BlockMoveDirection.RIGHT || it.direction == BlockMoveDirection.DOWN
        }?.action ?: moves.firstOrNull()?.action
    }
}
