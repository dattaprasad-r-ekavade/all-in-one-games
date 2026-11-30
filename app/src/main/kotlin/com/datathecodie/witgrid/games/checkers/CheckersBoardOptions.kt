package com.datathecodie.witgrid.games.checkers

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play screen. */
data class CheckersBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalCheckersBoardOptions = staticCompositionLocalOf { CheckersBoardOptions() }
