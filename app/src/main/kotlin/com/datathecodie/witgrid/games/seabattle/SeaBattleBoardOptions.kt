package com.datathecodie.witgrid.games.seabattle

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling the Sea Battle board to storage. */
data class SeaBattleBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalSeaBattleBoardOptions = staticCompositionLocalOf { SeaBattleBoardOptions() }
