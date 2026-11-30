package com.datathecodie.witgrid.games.memory

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class MemoryBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalMemoryBoardOptions = staticCompositionLocalOf { MemoryBoardOptions() }
