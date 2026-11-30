package com.datathecodie.witgrid.engine.hangman

/** Returns the first guess in a shortest winning sequence, or null after the level ends. */
object HangmanSolver {
    fun hintAction(puzzle: HangmanPuzzle, state: HangmanState): HangmanAction? {
        require(state.puzzle == puzzle) { "State belongs to a different level" }
        if (HangmanRules.isWon(puzzle, state) || HangmanRules.isLost(puzzle, state)) return null

        val nextLetter = puzzle.word.asSequence()
            .filter { it !in state.guessedLetters }
            .distinct()
            .minOrNull()
            ?: return null
        return HangmanAction(nextLetter)
    }
}
