package com.datathecodie.witgrid.games.mazepaint

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling Maze Paint to storage. */
data class MazePaintBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalMazePaintBoardOptions = staticCompositionLocalOf { MazePaintBoardOptions() }
