package com.datathecodie.witgrid.games.nutsbolts

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play host without coupling to settings storage. */
data class NutsBoltsBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalNutsBoltsBoardOptions = staticCompositionLocalOf { NutsBoltsBoardOptions() }
