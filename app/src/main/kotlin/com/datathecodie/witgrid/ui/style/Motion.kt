package com.datathecodie.witgrid.ui.style

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing

/** Shared motion timings so every game moves the same way. Milliseconds. */
object WitgridMotion {
    const val QUICK = 120
    const val STANDARD = 220
    const val EMPHASIS = 360
    val Overshoot: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val Settle: Easing = FastOutSlowInEasing
}

/** 0 when reduce motion is on, else the duration. */
fun motionDuration(durationMillis: Int, reduceMotion: Boolean): Int =
    if (reduceMotion) 0 else durationMillis
