package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HangmanRulesTest {
    private val puzzle = HangmanPuzzle("hm-fixture-1", Pack.EASY, "d1", "CANDLE")

    @Test
    fun correctGuessesWinWithoutWrongGuesses() {
        var state = HangmanRules.initialState(puzzle)
        assertFalse(HangmanRules.isWon(puzzle, state))
        assertFalse(HangmanRules.isLost(puzzle, state))

        for (letter in "CANDLE") {
            state = HangmanRules.applyGuess(state, HangmanAction(letter.lowercaseChar()))
        }

        assertTrue(HangmanRules.isWon(puzzle, state))
        assertFalse(HangmanRules.isLost(puzzle, state))
        assertEquals(0, HangmanRules.wrongGuessCount(puzzle, state))
    }

    @Test
    fun sixDistinctWrongGuessesLose() {
        var state = HangmanRules.initialState(puzzle)
        for (letter in "BFGHIJ") {
            state = HangmanRules.applyGuess(state, HangmanAction(letter))
        }

        assertEquals(6, HangmanRules.wrongGuessCount(puzzle, state))
        assertTrue(HangmanRules.isLost(puzzle, state))
        assertFalse(HangmanRules.isWon(puzzle, state))
        assertThrows(IllegalArgumentException::class.java) {
            HangmanRules.applyGuess(state, HangmanAction('K'))
        }
    }

    @Test
    fun repeatedAndNonLetterGuessesAreRejected() {
        val state = HangmanRules.applyGuess(HangmanRules.initialState(puzzle), HangmanAction('c'))
        assertThrows(IllegalArgumentException::class.java) {
            HangmanRules.applyGuess(state, HangmanAction('C'))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HangmanRules.applyGuess(state, HangmanAction('1'))
        }
    }

    @Test
    fun bankAndSaveCodecsRoundTripAndRejectMalformedData() {
        val bankLine = HangmanCodec.encodePuzzle(puzzle)
        assertEquals(puzzle, HangmanCodec.decodeLine(bankLine))
        assertThrows(IllegalArgumentException::class.java) {
            HangmanCodec.decodeLine("hm-bad|5|CANDLE|EASY|d1")
        }

        val state = HangmanRules.applyGuess(HangmanRules.initialState(puzzle), HangmanAction('A'))
        assertEquals(state, HangmanStateCodec.decode(HangmanStateCodec.encode(state)))
        assertThrows(IllegalArgumentException::class.java) {
            HangmanStateCodec.decode(byteArrayOf(1, 2, 3))
        }
    }
}
