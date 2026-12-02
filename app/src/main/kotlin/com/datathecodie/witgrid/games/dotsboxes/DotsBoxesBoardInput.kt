package com.datathecodie.witgrid.games.dotsboxes

import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdge
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import com.datathecodie.witgrid.engine.dotsboxes.DrawLine
import kotlin.math.abs

/** Resolves a normalized board tap to the nearest undrawn edge. */
internal object DotsBoxesBoardInput {
    fun nearestAction(state: DotsBoxesState, x: Float, y: Float): DrawLine? {
        if (x !in 0f..1f || y !in 0f..1f) return null
        val rows = state.match.boxRows
        var closest: DrawLine? = null
        var closestDistance = Float.POSITIVE_INFINITY
        var secondClosestDistance = Float.POSITIVE_INFINITY

        for (row in 0..rows) {
            for (column in 0 until rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column)
                if (!DotsBoxesEngine.isDrawn(state, edge)) {
                    val centerX = (column + 0.5f) / rows
                    val centerY = row.toFloat() / rows
                    val distance = abs(x - centerX) + abs(y - centerY)
                    if (distance < closestDistance) {
                        secondClosestDistance = closestDistance
                        closest = DrawLine(edge)
                        closestDistance = distance
                    } else if (distance < secondClosestDistance) {
                        secondClosestDistance = distance
                    }
                }
            }
        }
        for (row in 0 until rows) {
            for (column in 0..rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column)
                if (!DotsBoxesEngine.isDrawn(state, edge)) {
                    val centerX = column.toFloat() / rows
                    val centerY = (row + 0.5f) / rows
                    val distance = abs(x - centerX) + abs(y - centerY)
                    if (distance < closestDistance) {
                        secondClosestDistance = closestDistance
                        closest = DrawLine(edge)
                        closestDistance = distance
                    } else if (distance < secondClosestDistance) {
                        secondClosestDistance = distance
                    }
                }
            }
        }
        return closest?.takeIf { secondClosestDistance - closestDistance >= CLEAR_NEAREST_MARGIN_PER_ROW / rows }
    }
}

private const val CLEAR_NEAREST_MARGIN_PER_ROW = 0.1f
