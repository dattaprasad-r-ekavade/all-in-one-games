package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play host. */
data class NumberMergeBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalNumberMergeBoardOptions = staticCompositionLocalOf { NumberMergeBoardOptions() }
