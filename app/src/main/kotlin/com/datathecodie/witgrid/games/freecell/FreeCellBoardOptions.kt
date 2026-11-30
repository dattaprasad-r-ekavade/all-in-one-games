package com.datathecodie.witgrid.games.freecell

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host can supply without coupling the FreeCell board to storage. */
data class FreeCellBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalFreeCellBoardOptions = staticCompositionLocalOf { FreeCellBoardOptions() }
