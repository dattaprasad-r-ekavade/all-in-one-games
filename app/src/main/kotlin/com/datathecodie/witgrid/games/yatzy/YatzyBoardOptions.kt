package com.datathecodie.witgrid.games.yatzy

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class YatzyBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalYatzyBoardOptions = staticCompositionLocalOf { YatzyBoardOptions() }
