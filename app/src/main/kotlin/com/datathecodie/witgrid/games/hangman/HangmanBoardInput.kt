package com.datathecodie.witgrid.games.hangman

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanRules
import com.datathecodie.witgrid.engine.hangman.HangmanState

/** How a letter key is drawn, so used keys are not told apart by colour alone. */
internal enum class HangmanKeyMark {
    UNUSED,
    CORRECT,
    WRONG,
}

internal data class HangmanSlotLabel(
    @StringRes val stringResId: Int,
    val args: List<String> = emptyList(),
)

/**
 * Tap and read-out rules for Secret Word.
 * Unguessed letters stay blank after a loss, because Continue can still be used.
 */
internal object HangmanBoardInput {
    const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    fun guess(state: HangmanState, letter: Char): HangmanAction? {
        val upper = letter.uppercaseChar()
        if (upper !in 'A'..'Z') return null
        if (HangmanRules.isWon(state.puzzle, state) || HangmanRules.isLost(state.puzzle, state)) return null
        if (upper in state.guessedLetters) return null
        return HangmanAction(upper)
    }

    fun wouldBeCorrect(state: HangmanState, letter: Char): Boolean =
        letter.uppercaseChar() in state.puzzle.word

    /** Guessed letters only. A lost level does not fill the remaining blanks. */
    fun visibleLetters(state: HangmanState): List<Char?> =
        state.puzzle.word.map { letter -> if (letter in state.guessedLetters) letter else null }

    fun keyMark(state: HangmanState, letter: Char): HangmanKeyMark {
        val upper = letter.uppercaseChar()
        if (upper !in state.guessedLetters) return HangmanKeyMark.UNUSED
        return if (upper in state.puzzle.word) HangmanKeyMark.CORRECT else HangmanKeyMark.WRONG
    }

    fun wrongGuessesLeft(state: HangmanState): Int {
        val allowance = HangmanRules.MAX_WRONG_GUESSES + state.extraWrongAllowed
        val wrong = HangmanRules.wrongGuessCount(state.puzzle, state)
        return (allowance - wrong).coerceAtLeast(0)
    }

    /** True when that candle has burned. Length grows by one after Continue. */
    fun candles(state: HangmanState): List<Boolean> {
        val burned = HangmanRules.wrongGuessCount(state.puzzle, state)
        val total = HangmanRules.MAX_WRONG_GUESSES + state.extraWrongAllowed
        return List(total) { index -> index < burned }
    }

    /** Key A is cell 0, matching a hint that names the letter to press. */
    fun hintCell(letter: Char): Cell {
        val upper = letter.uppercaseChar()
        require(upper in 'A'..'Z') { "Hint letter must be an English letter" }
        return Cell(upper - 'A')
    }

    fun isHinted(letter: Char, highlighted: Set<Cell>): Boolean {
        val upper = letter.uppercaseChar()
        if (upper !in 'A'..'Z') return false
        return Cell(upper - 'A') in highlighted
    }

    fun slotLabel(letter: Char?): HangmanSlotLabel =
        if (letter == null) {
            HangmanSlotLabel(R.string.hangman_blank)
        } else {
            HangmanSlotLabel(R.string.hangman_letter, listOf(letter.toString()))
        }

    @StringRes
    fun keyLabelRes(mark: HangmanKeyMark): Int = when (mark) {
        HangmanKeyMark.UNUSED -> R.string.hangman_key_unused
        HangmanKeyMark.CORRECT -> R.string.hangman_key_correct
        HangmanKeyMark.WRONG -> R.string.hangman_key_wrong
    }

    @StringRes
    fun candleLabelRes(burned: Boolean): Int =
        if (burned) R.string.hangman_candle_burned else R.string.hangman_candle_lit
}
