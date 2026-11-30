package com.datathecodie.witgrid.engine.hangman.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanState

/**
 * The only file in the Secret Word spec tests that calls engine code directly. If the HM1
 * names differ, fix them here and nowhere else.
 *
 * Assumed API (written from plan 17.5 and 7.3, not from the implementation):
 * - `HangmanEngine` is an `object` implementing `PlayEngine<HangmanPuzzle, HangmanState, HangmanAction>`.
 * - `HangmanPuzzle(answer: String, pack: Pack)` plus whatever bookkeeping fields HM1 needs
 *   (bank id, difficulty). The fixture helper below fills them in; `answer` and `pack` are the
 *   only fields the spec tests read.
 * - `HangmanAction.Guess(letter: Char)`.
 * - `HangmanState` exposes `guessedLetters: Set<Char>` (every letter the player has guessed,
 *   right or wrong) and `wrongGuessCount: Int`. The revealed pattern is derived from these in
 *   [secretWordPattern], so the tests do not depend on how HM1 stores reveals.
 * - The pattern string has one character per answer position: the letter when revealed,
 *   `_` when hidden. Example: answer `banana` with guesses {a} gives `_a_a_a`.
 *
 * Plan facts used by the tests: six wrong letters fail the level (`isLost` at six, not five);
 * a correct letter is never a wrong guess; the level is won when every letter of the answer
 * has been guessed. Plan 17.5 gives no numeric word-length band per pack, so
 * [secretWordPackLengths] is a placeholder that the lead must replace with the HM1 / F5 table.
 */
internal val secretWordEngine: HangmanEngine = HangmanEngine

/** Builds a puzzle with a fixed answer for hand-checked fixtures. */
internal fun secretWordPuzzle(answer: String, pack: Pack = Pack.EASY): HangmanPuzzle =
    HangmanPuzzle(answer = answer, pack = pack)

/** The answer the engine will check guesses against. */
internal fun secretWordAnswer(puzzle: HangmanPuzzle): String = puzzle.answer

/** Applies one `Guess` action to [state] through the engine. */
internal fun secretWordGuess(state: HangmanState, letter: Char): HangmanState =
    secretWordEngine.applyAction(state, HangmanAction.Guess(letter))

/** Applies several guesses in order. */
internal fun secretWordGuessAll(state: HangmanState, letters: String): HangmanState =
    letters.fold(state) { current, letter -> secretWordGuess(current, letter) }

/**
 * `_` for each hidden answer position, the letter for each revealed one. A position is
 * revealed when its letter is in the guessed set.
 */
internal fun secretWordPattern(answer: String, state: HangmanState): String =
    answer.map { letter -> if (letter in state.guessedLetters) letter else '_' }.joinToString("")

/** Number of wrong letters the player has guessed so far. */
internal fun secretWordWrongCount(state: HangmanState): Int = state.wrongGuessCount

/**
 * Word lengths the pack may use. Placeholder only: plan 17.5 says "F5 word bands by pack" and
 * gives no numbers. Replace with the real band table before relying on the pack test.
 */
internal fun secretWordPackLengths(pack: Pack): IntRange = when (pack) {
    Pack.EASY -> 3..5
    Pack.MEDIUM -> 5..7
    Pack.HARD -> 7..9
    Pack.EXPERT -> 9..12
}
