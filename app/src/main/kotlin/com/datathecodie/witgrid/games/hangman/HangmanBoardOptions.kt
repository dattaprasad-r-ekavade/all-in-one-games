package com.datathecodie.witgrid.games.hangman

import androidx.compose.runtime.staticCompositionLocalOf

/** Settings supplied by the play host without coupling the board to storage. */
data class HangmanBoardOptions(
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalHangmanBoardOptions = staticCompositionLocalOf { HangmanBoardOptions() }
