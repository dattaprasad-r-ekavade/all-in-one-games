package com.datathecodie.witgrid.games.wordsearch

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class WordSearchBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalWordSearchBoardOptions = staticCompositionLocalOf { WordSearchBoardOptions() }
