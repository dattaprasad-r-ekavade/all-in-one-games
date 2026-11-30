package com.datathecodie.witgrid.games.spider

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings the play host supplies without coupling the Spider board to storage. */
data class SpiderBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalSpiderBoardOptions = staticCompositionLocalOf { SpiderBoardOptions() }
