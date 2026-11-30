package com.datathecodie.witgrid.engine.hangman

/** Immutable progress for a single word. Guessed letters are stored uppercase. */
data class HangmanState(
    val puzzle: HangmanPuzzle,
    val guessedLetters: Set<Char>,
) {
    init {
        require(guessedLetters.all { it in 'A'..'Z' }) {
            "Guessed letters must be uppercase English letters"
        }
    }
}
