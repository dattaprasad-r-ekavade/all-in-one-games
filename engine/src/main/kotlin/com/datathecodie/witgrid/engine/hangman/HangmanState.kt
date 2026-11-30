package com.datathecodie.witgrid.engine.hangman

/** Immutable progress for a single word. Guessed letters are stored uppercase. */
data class HangmanState(
    val puzzle: HangmanPuzzle,
    val guessedLetters: Set<Char>,
    val extraWrongAllowed: Int = 0,
) {
    init {
        require(guessedLetters.all { it in 'A'..'Z' }) {
            "Guessed letters must be uppercase English letters"
        }
        require(extraWrongAllowed in 0..(26 - HangmanRules.MAX_WRONG_GUESSES)) {
            "Wrong guess allowance must fit the English alphabet"
        }
    }
}
