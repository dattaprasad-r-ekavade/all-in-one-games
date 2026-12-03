package com.datathecodie.witgrid.games.nutsbolts

import androidx.compose.animation.core.Easing
import com.datathecodie.witgrid.ui.style.WitgridMotion
import com.datathecodie.witgrid.ui.style.motionDuration

/** Shared timing policy for visible bolt selection and nut transfers. */
internal object NutsBoltsMotion {
    fun selectionDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.QUICK, reduceMotion)

    fun transferDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.EMPHASIS, reduceMotion)

    fun shakeDurationMillis(reduceMotion: Boolean): Int = motionDuration(SHAKE_DURATION_MILLIS, reduceMotion)

    fun shineDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.STANDARD, reduceMotion)

    fun selectionEasing(): Easing = WitgridMotion.Overshoot

    fun landingEasing(): Easing = WitgridMotion.Settle

    fun arcPosition(start: NutsBoltsPoint, end: NutsBoltsPoint, progress: Float, liftHeight: Float): NutsBoltsPoint {
        val t = progress.coerceIn(0f, 1f)
        val x = start.x + (end.x - start.x) * t
        val baseY = start.y + (end.y - start.y) * t
        val arch = liftHeight.coerceAtLeast(0f) + kotlin.math.abs(end.y - start.y) / 2f + 0.001f
        val y = baseY - 4f * arch * t * (1f - t)
        return NutsBoltsPoint(x, y)
    }

    private const val SHAKE_DURATION_MILLIS = 200
}

internal data class NutsBoltsPoint(val x: Float, val y: Float)
