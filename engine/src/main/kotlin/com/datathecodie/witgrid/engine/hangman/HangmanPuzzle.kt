package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack

/** A word and its stable metadata from one Family B bank line. */
data class HangmanPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val word: String,
) {
    init {
        require(word.isNotEmpty() && word.all { it in 'A'..'Z' }) {
            "Word must contain uppercase English letters only"
        }
    }
}
