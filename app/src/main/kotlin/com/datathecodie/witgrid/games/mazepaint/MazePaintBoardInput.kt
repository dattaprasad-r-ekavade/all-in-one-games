package com.datathecodie.witgrid.games.mazepaint

import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.MazePaintRules
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState

/** Converts a completed swipe into a legal directional roll. */
internal object MazePaintBoardInput {
    fun directionForSwipe(horizontal: Float, vertical: Float, threshold: Float): MazePaintDirection? {
        require(threshold >= 0f) { "Swipe threshold must not be negative" }
        if (maxOf(kotlin.math.abs(horizontal), kotlin.math.abs(vertical)) < threshold) return null
        return if (kotlin.math.abs(horizontal) > kotlin.math.abs(vertical)) {
            if (horizontal > 0f) MazePaintDirection.RIGHT else MazePaintDirection.LEFT
        } else {
            if (vertical > 0f) MazePaintDirection.DOWN else MazePaintDirection.UP
        }
    }

    fun canRoll(puzzle: MazePaintPuzzle, state: MazePaintState, direction: MazePaintDirection): Boolean =
        MazePaintRules.cellsAlongRoll(puzzle, state.ballCell, direction).isNotEmpty()
}
