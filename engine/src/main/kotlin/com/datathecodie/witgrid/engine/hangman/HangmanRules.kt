package com.datathecodie.witgrid.engine.hangman

object HangmanRules {
    const val MAX_WRONG_GUESSES = 6

    fun initialState(puzzle: HangmanPuzzle): HangmanState = HangmanState(puzzle, emptySet())

    fun wrongGuessCount(puzzle: HangmanPuzzle, state: HangmanState): Int =
        state.guessedLetters.count { it !in puzzle.word }

    fun isWon(puzzle: HangmanPuzzle, state: HangmanState): Boolean =
        puzzle.word.all { it in state.guessedLetters }

    fun isLost(puzzle: HangmanPuzzle, state: HangmanState): Boolean =
        wrongGuessCount(puzzle, state) >= MAX_WRONG_GUESSES + state.extraWrongAllowed

    fun applyGuess(state: HangmanState, action: HangmanAction): HangmanState {
        require(!isWon(state.puzzle, state) && !isLost(state.puzzle, state)) {
            "Cannot guess after the level has ended"
        }
        val letter = action.letter.uppercaseChar()
        require(letter in 'A'..'Z') { "Guess must be an English letter" }
        require(letter !in state.guessedLetters) { "Letter has already been guessed" }
        return state.copy(guessedLetters = state.guessedLetters + letter)
    }
}
