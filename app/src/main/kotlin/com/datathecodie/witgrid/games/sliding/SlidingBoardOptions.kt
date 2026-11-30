package com.datathecodie.witgrid.games.sliding

import androidx.compose.runtime.staticCompositionLocalOf

/** Board settings supplied by the play host without coupling to storage. */
data class SlidingBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalSlidingBoardOptions = staticCompositionLocalOf { SlidingBoardOptions() }
