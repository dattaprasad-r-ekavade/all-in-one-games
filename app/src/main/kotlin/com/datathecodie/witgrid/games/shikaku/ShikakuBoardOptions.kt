package com.datathecodie.witgrid.games.shikaku

import androidx.compose.runtime.staticCompositionLocalOf

/** Board settings supplied by the play screen. */
data class ShikakuBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalShikakuBoardOptions = staticCompositionLocalOf { ShikakuBoardOptions() }
