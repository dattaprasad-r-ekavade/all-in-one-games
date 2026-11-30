package com.datathecodie.witgrid.games.ludo

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host supplies to the Ludo board. */
data class LudoBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalLudoBoardOptions = staticCompositionLocalOf { LudoBoardOptions() }
