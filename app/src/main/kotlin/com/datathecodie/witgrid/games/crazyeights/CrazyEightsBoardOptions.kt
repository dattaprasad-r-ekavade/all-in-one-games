package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class CrazyEightsBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalCrazyEightsBoardOptions = staticCompositionLocalOf { CrazyEightsBoardOptions() }
