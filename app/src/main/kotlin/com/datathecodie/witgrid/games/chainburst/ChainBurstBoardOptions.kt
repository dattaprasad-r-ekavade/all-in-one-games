package com.datathecodie.witgrid.games.chainburst

import androidx.compose.runtime.staticCompositionLocalOf

/** Board preferences supplied by the play screen. */
data class ChainBurstBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalChainBurstBoardOptions = staticCompositionLocalOf { ChainBurstBoardOptions() }
