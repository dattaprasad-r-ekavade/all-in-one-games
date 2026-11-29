package com.datathecodie.witgrid.games.klondike

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling the Klondike board to storage. */
data class KlondikeBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalKlondikeBoardOptions = staticCompositionLocalOf { KlondikeBoardOptions() }
