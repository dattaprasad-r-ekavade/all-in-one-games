package com.datathecodie.witgrid.games.dotsboxes

import com.datathecodie.witgrid.ui.style.WitgridMotion
import com.datathecodie.witgrid.ui.style.motionDuration

/** Geometry and timing for the brief line and box transitions. */
internal object DotsBoxesMotion {
    fun lineEnd(start: Point, end: Point, progress: Float): Point {
        val amount = progress.coerceIn(0f, 1f)
        return Point(start.x + (end.x - start.x) * amount, start.y + (end.y - start.y) * amount)
    }

    fun lineDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.QUICK, reduceMotion)
    fun boxDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.STANDARD, reduceMotion)

    internal data class Point(val x: Float, val y: Float)
}
