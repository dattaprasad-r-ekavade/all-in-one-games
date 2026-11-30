package com.datathecodie.witgrid.games.dominoes

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling the board to storage. */
data class DominoesBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalDominoesBoardOptions = staticCompositionLocalOf { DominoesBoardOptions() }
