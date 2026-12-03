package com.datathecodie.witgrid.games.coloursort

import com.datathecodie.witgrid.ui.style.motionDuration

/** Shared motion policy for Colour Sort board transitions. */
internal object ColourSortMotion {
    fun pourDurationMillis(reduceMotion: Boolean): Int =
        motionDuration(POUR_DURATION_MILLIS, reduceMotion)

    fun completePopDurationMillis(reduceMotion: Boolean): Int =
        motionDuration(COMPLETE_POP_DURATION_MILLIS, reduceMotion)

    private const val POUR_DURATION_MILLIS = 240
    private const val COMPLETE_POP_DURATION_MILLIS = 180
}
