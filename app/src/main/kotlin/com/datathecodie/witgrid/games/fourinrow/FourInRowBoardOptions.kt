package com.datathecodie.witgrid.games.fourinrow

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can provide without coupling the board to storage. */
data class FourInRowBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalFourInRowBoardOptions = staticCompositionLocalOf { FourInRowBoardOptions() }
