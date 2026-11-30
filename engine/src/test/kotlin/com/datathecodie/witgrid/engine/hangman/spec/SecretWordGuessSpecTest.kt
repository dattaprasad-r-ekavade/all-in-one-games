package com.datathecodie.witgrid.engine.hangman.spec

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.5 Secret Word rules, checked against hand-made answers. Each comment gives the
 * expected result and why. Answers are lowercase; the letters of `banana` are b, a, n.
 */
class SecretWordGuessSpecTest {
    private val engine = secretWordEngine

    /** Fixture: answer `banana` (b a n a n a). Distinct letters: b, a, n. Wrong letters used below: c d e f g h z. */
    private val banana = secretWordPuzzle("banana")

    @Test
    fun correctLetterRevealsEveryPositionOfThatLetter() {
        // Expected `_a_a_a`: the letter a is at positions 1, 3 and 5 (0-based) of banana.
        val state = secretWordGuess(engine.initialState(banana), 'a')
        assertEquals("_a_a_a", secretWordPattern(secretWordAnswer(banana), state))
    }

    @Test
    fun correctLetterIsNotCountedAsWrong() {
        // Guessing a then n gives `_anana`: n is at positions 2 and 4, a at 1, 3 and 5.
        // Both letters are in banana, so the wrong count stays 0 and the level is not lost.
        val state = secretWordGuessAll(engine.initialState(banana), "an")
        assertEquals("_anana", secretWordPattern(secretWordAnswer(banana), state))
        assertEquals(0, secretWordWrongCount(state))
        assertFalse(engine.isLost(banana, state))
    }

    @Test
    fun wrongLetterAddsExactlyOneWrongGuess() {
        // z is not in banana, so the wrong count goes from 0 to 1, nothing is revealed,
        // and one wrong letter is far from the six that lose.
        val state = secretWordGuess(engine.initialState(banana), 'z')
        assertEquals(1, secretWordWrongCount(state))
        assertEquals("______", secretWordPattern(secretWordAnswer(banana), state))
        assertFalse(engine.isLost(banana, state))
    }

    @Test
    fun fifthWrongLetterDoesNotLose() {
        // c, d, e, f, g are all absent from banana. After five wrong letters the count is 5.
        // Six wrong letters fail the level, so five must not.
        val state = secretWordGuessAll(engine.initialState(banana), "cdefg")
        assertEquals(5, secretWordWrongCount(state))
        assertFalse(engine.isLost(banana, state))
        assertFalse(engine.isWon(banana, state))
    }

    @Test
    fun sixthWrongLetterLosesTheLevel() {
        // c, d, e, f, g, h: six distinct wrong letters, none in banana. The sixth loses.
        val state = secretWordGuessAll(engine.initialState(banana), "cdefgh")
        assertEquals(6, secretWordWrongCount(state))
        assertTrue(engine.isLost(banana, state))
        assertFalse(engine.isWon(banana, state))
    }

    @Test
    fun guessingEveryLetterOfTheAnswerWins() {
        // b, a, n are the only letters of banana. After all three the pattern is `banana`
        // and the level is won with no wrong guess and no loss.
        val state = secretWordGuessAll(engine.initialState(banana), "ban")
        assertEquals("banana", secretWordPattern(secretWordAnswer(banana), state))
        assertTrue(engine.isWon(banana, state))
        assertFalse(engine.isLost(banana, state))
    }

    @Test
    fun winStillCountsWhenFiveWrongLettersCameFirst() {
        // Five wrong letters (c d e f g) do not lose, so the player can still finish with
        // b, a, n. The result is a win and not a loss.
        val state = secretWordGuessAll(engine.initialState(banana), "cdefgban")
        assertEquals(5, secretWordWrongCount(state))
        assertTrue(engine.isWon(banana, state))
        assertFalse(engine.isLost(banana, state))
    }

    @Test
    fun levelIsNotLostOrWonAtTheStart() {
        // Nothing guessed: pattern `______`, zero wrong letters, neither won nor lost.
        val start = engine.initialState(banana)
        assertEquals("______", secretWordPattern(secretWordAnswer(banana), start))
        assertEquals(0, secretWordWrongCount(start))
        assertFalse(engine.isLost(banana, start))
        assertFalse(engine.isWon(banana, start))
    }

    @Test
    fun repeatedCorrectGuessThrowsAndPreservesFirstGuess() {
        val once = secretWordGuess(engine.initialState(banana), 'a')
        assertThrows(IllegalArgumentException::class.java) { secretWordGuess(once, 'a') }
        assertEquals("_a_a_a", secretWordPattern(secretWordAnswer(banana), once))
        assertEquals(0, secretWordWrongCount(once))
    }

    @Test
    fun repeatedWrongGuessThrowsAndPreservesFirstGuess() {
        val once = secretWordGuess(engine.initialState(banana), 'z')
        assertThrows(IllegalArgumentException::class.java) { secretWordGuess(once, 'z') }
        assertEquals(1, secretWordWrongCount(once))
        assertFalse(engine.isLost(banana, once))
    }

    @Test
    fun shortestAnswerWinsWhenEveryLetterIsGuessed() {
        // Edge size: three letters, `tea`. Guessing t, e, a reveals `tea` and wins.
        val tea = secretWordPuzzle("tea")
        val state = secretWordGuessAll(engine.initialState(tea), "tea")
        assertEquals("tea", secretWordPattern(secretWordAnswer(tea), state))
        assertTrue(engine.isWon(tea, state))
    }

    @Test
    fun longestAnswerWinsWhenEveryLetterIsGuessed() {
        // Edge size: twelve letters, all different, `abcdefghijkl`. Guessing all twelve wins.
        val longest = secretWordPuzzle("abcdefghijkl")
        val state = secretWordGuessAll(engine.initialState(longest), "abcdefghijkl")
        assertEquals("abcdefghijkl", secretWordPattern(secretWordAnswer(longest), state))
        assertTrue(engine.isWon(longest, state))
        assertFalse(engine.isLost(longest, state))
    }
}
