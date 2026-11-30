package com.datathecodie.witgrid.games.minesweeper

import androidx.compose.runtime.staticCompositionLocalOf

/** Options the play screen can provide from persisted player settings. */
data class MinesweeperBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalMinesweeperBoardOptions = staticCompositionLocalOf { MinesweeperBoardOptions() }
