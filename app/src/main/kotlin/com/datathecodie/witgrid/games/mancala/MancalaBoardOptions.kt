package com.datathecodie.witgrid.games.mancala

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play host. */
data class MancalaBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalMancalaBoardOptions = staticCompositionLocalOf { MancalaBoardOptions() }
