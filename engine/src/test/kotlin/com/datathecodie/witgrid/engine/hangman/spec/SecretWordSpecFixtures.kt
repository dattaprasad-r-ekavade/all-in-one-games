package com.datathecodie.witgrid.engine.hangman.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanGenerator
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanRules
import com.datathecodie.witgrid.engine.hangman.HangmanState

internal val secretWordEngine: HangmanEngine = HangmanEngine

/** Builds a puzzle with a fixed answer for hand-checked fixtures. */
internal fun secretWordPuzzle(answer: String, pack: Pack = Pack.EASY): HangmanPuzzle =
    HangmanPuzzle(
        bankId = "HM-SPEC",
        pack = pack,
        difficulty = HangmanGenerator.configFor(pack).difficulty,
        word = answer.uppercase(),
    )

/** The answer the engine will check guesses against. */
internal fun secretWordAnswer(puzzle: HangmanPuzzle): String = puzzle.word.lowercase()

/** Applies one guess to [state] through the engine. */
internal fun secretWordGuess(state: HangmanState, letter: Char): HangmanState =
    secretWordEngine.applyAction(state, HangmanAction(letter))

/** Applies several guesses in order. */
internal fun secretWordGuessAll(state: HangmanState, letters: String): HangmanState =
    letters.fold(state) { current, letter -> secretWordGuess(current, letter) }

/**
 * `_` for each hidden answer position, the letter for each revealed one. A position is
 * revealed when its letter is in the guessed set.
 */
internal fun secretWordPattern(answer: String, state: HangmanState): String =
    answer.map { letter ->
        if (letter.uppercaseChar() in state.guessedLetters) letter.lowercaseChar() else '_'
    }.joinToString("")

/** Number of wrong letters the player has guessed so far. */
internal fun secretWordWrongCount(state: HangmanState): Int =
    HangmanRules.wrongGuessCount(state.puzzle, state)

/** Word lengths the pack may use. */
internal fun secretWordPackLengths(pack: Pack): IntRange {
    val config = HangmanGenerator.configFor(pack)
    return config.minimumLength..config.maximumLength
}
