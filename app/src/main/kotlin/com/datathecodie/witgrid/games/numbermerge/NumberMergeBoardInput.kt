package com.datathecodie.witgrid.games.numbermerge

import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState

/** Converts a completed drag into a legal whole-board swipe. */
internal object NumberMergeBoardInput {
    fun actionForDelta(
        state: NumberMergeState,
        deltaX: Float,
        deltaY: Float,
        minimumDistance: Float,
    ): NumberMergeAction? {
        if (maxOf(kotlin.math.abs(deltaX), kotlin.math.abs(deltaY)) < minimumDistance) return null
        val action = if (kotlin.math.abs(deltaX) >= kotlin.math.abs(deltaY)) {
            if (deltaX < 0f) NumberMergeAction.LEFT else NumberMergeAction.RIGHT
        } else {
            if (deltaY < 0f) NumberMergeAction.UP else NumberMergeAction.DOWN
        }
        return action.takeIf { canSwipe(state, it) }
    }

    fun canSwipe(state: NumberMergeState, action: NumberMergeAction): Boolean {
        if (NumberMergeEngine.isWon(state.puzzle, state) || NumberMergeEngine.isLost(state.puzzle, state)) return false
        val size = state.tiles.size
        for (line in 0 until size) {
            val values = when (action) {
                NumberMergeAction.LEFT -> (0 until size).map { column -> state.tiles[line][column] }
                NumberMergeAction.RIGHT -> (size - 1 downTo 0).map { column -> state.tiles[line][column] }
                NumberMergeAction.UP -> (0 until size).map { row -> state.tiles[row][line] }
                NumberMergeAction.DOWN -> (size - 1 downTo 0).map { row -> state.tiles[row][line] }
            }
            var previousTile = 0
            var sawEmpty = false
            for (tile in values) {
                if (tile == 0) {
                    sawEmpty = true
                } else {
                    if (sawEmpty || tile == previousTile) return true
                    previousTile = tile
                }
            }
        }
        return false
    }
}
