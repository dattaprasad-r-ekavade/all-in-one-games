package com.datathecodie.witgrid.games.reversi

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play host. */
data class ReversiBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalReversiBoardOptions = staticCompositionLocalOf { ReversiBoardOptions() }
