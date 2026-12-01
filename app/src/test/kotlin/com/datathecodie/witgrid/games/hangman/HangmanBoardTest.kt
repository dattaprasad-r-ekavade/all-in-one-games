package com.datathecodie.witgrid.games.hangman

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanRules
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class HangmanBoardTest {
    @Test
    fun inputGuessesPlayAFixtureToTheEnd() {
        val puzzle = HangmanPuzzle("HM-BOARD", Pack.EASY, "d1", "PEAR")
        val level = GameLevel(
            ref = LevelRef("hangman", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.word.length,
            puzzle = puzzle,
        )
        var state = HangmanGameModule.newState(level)
        assertEquals(List(4) { null }, HangmanBoardInput.visibleLetters(state))
        assertEquals(HangmanRules.MAX_WRONG_GUESSES, HangmanBoardInput.wrongGuessesLeft(state))

        while (!HangmanGameModule.isWon(level, state)) {
            val letter = state.puzzle.word.first { it !in state.guessedLetters }
            val action = HangmanBoardInput.guess(state, letter.lowercaseChar())
            assertEquals(HangmanAction(letter), action)
            state = HangmanGameModule.applyAction(state, requireNotNull(action))
        }

        assertTrue(HangmanGameModule.isWon(level, state))
        assertFalse(HangmanGameModule.isLost(level, state))
        assertEquals(listOf('P', 'E', 'A', 'R'), HangmanBoardInput.visibleLetters(state))
        assertNull(HangmanBoardInput.guess(state, 'Z'))
    }

    @Test
    fun repeatedLetterFillsBothSlotsAndDisablesTheKey() {
        val puzzle = HangmanPuzzle("HM-REPEAT", Pack.EASY, "d1", "BOOK")
        val level = GameLevel(
            ref = LevelRef("hangman", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.word.length,
            puzzle = puzzle,
        )
        var state = HangmanGameModule.newState(level)
        val action = HangmanBoardInput.guess(state, 'o')
        state = HangmanGameModule.applyAction(state, requireNotNull(action))

        assertEquals(listOf(null, 'O', 'O', null), HangmanBoardInput.visibleLetters(state))
        assertEquals(HangmanKeyMark.CORRECT, HangmanBoardInput.keyMark(state, 'o'))
        assertNull(HangmanBoardInput.guess(state, 'O'))
        assertEquals(HangmanAction('B'), HangmanBoardInput.guess(state, 'b'))
        assertFalse(HangmanGameModule.isWon(level, state))
        assertFalse(HangmanGameModule.isLost(level, state))
    }

    @Test
    fun lostLevelHidesTheAnswerUntilContinueAddsOneCandle() {
        val puzzle = HangmanPuzzle("HM-LOSS", Pack.MEDIUM, "d2", "CANDLE")
        var state = HangmanEngine.initialState(puzzle)
        state = HangmanEngine.applyAction(state, requireNotNull(HangmanBoardInput.guess(state, 'C')))
        state = HangmanEngine.applyAction(state, requireNotNull(HangmanBoardInput.guess(state, 'A')))
        "BFGHIJ".forEach { letter ->
            state = HangmanEngine.applyAction(state, requireNotNull(HangmanBoardInput.guess(state, letter)))
        }

        assertTrue(HangmanEngine.isLost(puzzle, state))
        assertEquals(listOf('C', 'A', null, null, null, null), HangmanBoardInput.visibleLetters(state))
        assertEquals(0, HangmanBoardInput.wrongGuessesLeft(state))
        assertEquals(List(6) { true }, HangmanBoardInput.candles(state))
        assertNull(HangmanBoardInput.guess(state, 'N'))
        assertEquals(HangmanKeyMark.CORRECT, HangmanBoardInput.keyMark(state, 'c'))
        assertEquals(HangmanKeyMark.WRONG, HangmanBoardInput.keyMark(state, 'b'))
        assertEquals(HangmanKeyMark.UNUSED, HangmanBoardInput.keyMark(state, 'n'))

        val continued = HangmanEngine.applyContinue(state)
        assertFalse(HangmanEngine.isLost(puzzle, continued))
        assertEquals(1, HangmanBoardInput.wrongGuessesLeft(continued))
        assertEquals(List(6) { true } + false, HangmanBoardInput.candles(continued))
        assertEquals(listOf('C', 'A', null, null, null, null), HangmanBoardInput.visibleLetters(continued))
        assertEquals(HangmanAction('N'), HangmanBoardInput.guess(continued, 'n'))
    }

    @Test
    fun labelsAndHintsNameLettersBlanksAndKeyStates() {
        assertEquals(HangmanSlotLabel(R.string.hangman_blank), HangmanBoardInput.slotLabel(null))
        assertEquals(
            HangmanSlotLabel(R.string.hangman_letter, listOf("P")),
            HangmanBoardInput.slotLabel('P'),
        )
        assertEquals(R.string.hangman_key_unused, HangmanBoardInput.keyLabelRes(HangmanKeyMark.UNUSED))
        assertEquals(R.string.hangman_key_correct, HangmanBoardInput.keyLabelRes(HangmanKeyMark.CORRECT))
        assertEquals(R.string.hangman_key_wrong, HangmanBoardInput.keyLabelRes(HangmanKeyMark.WRONG))
        assertEquals(R.string.hangman_candle_lit, HangmanBoardInput.candleLabelRes(false))
        assertEquals(R.string.hangman_candle_burned, HangmanBoardInput.candleLabelRes(true))
        assertEquals(Cell(1), HangmanBoardInput.hintCell('b'))
        assertTrue(HangmanBoardInput.isHinted('B', setOf(Cell(1))))
        assertFalse(HangmanBoardInput.isHinted('B', setOf(Cell(0))))
        assertNull(HangmanBoardInput.guess(HangmanEngine.initialState(HangmanPuzzle("HM-X", Pack.EASY, "d1", "PEAR")), '1'))
    }

    @Test
    fun boardFitsASmallPhoneWithLargeTouchTargets() {
        mapOf(
            240f to 5,
            288f to 6,
            320f to 6,
            411f to 8,
            600f to 9,
        ).forEach { (width, columns) ->
            val keys = HangmanBoardLayout.keys(width)
            assertEquals(columns, keys.columns)
            assertTrue(keys.columns in HangmanBoardLayout.MIN_KEY_COLUMNS..HangmanBoardLayout.MAX_KEY_COLUMNS)
            assertTrue(keys.itemSizeDp >= HangmanBoardLayout.MIN_TOUCH_TARGET_DP)
            assertTrue(rowWidth(keys, HangmanBoardInput.ALPHABET.length) <= width + 0.05f)
        }
        assertEquals(HangmanBoardLayout.MIN_KEY_COLUMNS, HangmanBoardLayout.keys(100f).columns)

        listOf(320f, 288f).forEach { width ->
            val slots = HangmanBoardLayout.slots(width, 12)
            assertTrue(slots.itemSizeDp >= HangmanBoardLayout.MIN_TOUCH_TARGET_DP)
            assertTrue(rowWidth(slots, 12) <= width + 0.05f)
            val letterDp = HangmanBoardLayout.letterSizeDp(slots.itemSizeDp)
            assertTrue(letterDp <= slots.itemSizeDp)
            assertTrue(abs(letterDp - slots.itemSizeDp * HangmanBoardLayout.LETTER_SIZE_FRACTION) < 0.05f)
        }

        val candles = HangmanBoardLayout.candles(288f, 26)
        assertTrue(candles.itemSizeDp >= 16f)
        assertTrue(rowWidth(candles, 26) <= 288f + 0.05f)
        assertTrue(abs(HangmanBoardLayout.candles(320f, 6).itemSizeDp - 32f) < 0.05f)

        val short = HangmanBoardLayout.candles(320f, 6, availableHeightDp = 400f)
        assertEquals(6, short.columns)
        assertTrue(short.itemSizeDp < HangmanBoardLayout.candles(320f, 6, availableHeightDp = 568f).itemSizeDp)
        assertTrue(short.itemSizeDp <= 16f)
        val crowded = HangmanBoardLayout.candles(288f, 26, availableHeightDp = HangmanBoardLayout.SHORT_BOARD_DP - 1f)
        assertEquals(26, crowded.columns)
        assertTrue(crowded.itemSizeDp < candles.itemSizeDp)
        assertTrue(rowWidth(crowded, 26) <= 288f + 0.05f)
    }

    private fun rowWidth(metrics: HangmanFlowMetrics, count: Int): Float {
        val columns = minOf(metrics.columns, count)
        return columns * metrics.itemSizeDp + (columns - 1) * metrics.gapDp
    }
}
