package com.datathecodie.witgrid.games.spades

import androidx.compose.runtime.staticCompositionLocalOf

data class SpadesBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalSpadesBoardOptions = staticCompositionLocalOf { SpadesBoardOptions() }
