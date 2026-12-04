package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.ui.style.WitgridMotion
import com.datathecodie.witgrid.ui.style.motionDuration

/** Board-space interpolation for a disc moving between square centres. */
internal object CheckersMotion {
    fun position(from: Point, to: Point, progress: Float): Point {
        val amount = progress.coerceIn(0f, 1f)
        return Point(from.x + (to.x - from.x) * amount, from.y + (to.y - from.y) * amount)
    }

    fun moveDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.QUICK, reduceMotion)
    fun captureDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.STANDARD, reduceMotion)
    fun crownDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.STANDARD, reduceMotion)

    internal data class Point(val x: Float, val y: Float)
}
