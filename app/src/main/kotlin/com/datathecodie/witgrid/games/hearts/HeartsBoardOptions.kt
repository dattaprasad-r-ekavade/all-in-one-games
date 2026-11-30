package com.datathecodie.witgrid.games.hearts

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling the Hearts board to storage. */
data class HeartsBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalHeartsBoardOptions = staticCompositionLocalOf { HeartsBoardOptions() }
