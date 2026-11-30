package com.datathecodie.witgrid.games.blockescape

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class BlockEscapeBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalBlockEscapeBoardOptions = staticCompositionLocalOf { BlockEscapeBoardOptions() }
