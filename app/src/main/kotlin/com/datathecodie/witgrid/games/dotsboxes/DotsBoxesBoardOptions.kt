package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the match host. */
data class DotsBoxesBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalDotsBoxesBoardOptions = staticCompositionLocalOf { DotsBoxesBoardOptions() }
