package com.datathecodie.witgrid.games.tictactoe

import androidx.compose.runtime.staticCompositionLocalOf

/** Board settings supplied by the play host without coupling the board to storage. */
data class TicTacToeBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalTicTacToeBoardOptions = staticCompositionLocalOf { TicTacToeBoardOptions() }
