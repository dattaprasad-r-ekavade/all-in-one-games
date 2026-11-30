package com.datathecodie.witgrid.games.chess

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play host from the player's settings. */
data class ChessBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalChessBoardOptions = staticCompositionLocalOf { ChessBoardOptions() }
