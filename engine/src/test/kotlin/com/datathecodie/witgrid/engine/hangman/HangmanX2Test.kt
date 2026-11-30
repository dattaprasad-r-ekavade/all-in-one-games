package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HangmanX2Test {
    private val playableWords = listOf(
        "ant", "bird", "candle", "garden", "harvest", "journey", "watermelon", "wonderfully",
    )

    @Test
    fun everyPackGeneratesTenDeterministicWinnableLevelsAndHintsWin() {
        for (pack in Pack.entries) {
            repeat(10) { index ->
                val first = HangmanGenerator.generate(SplitMix64(index.toLong()), pack, playableWords)
                val repeated = HangmanGenerator.generate(SplitMix64(index.toLong()), pack, playableWords)
                assertEquals(first, repeated)
                assertEquals(HangmanGenerator.configFor(pack).difficulty, first.difficulty)

                var state = HangmanRules.initialState(first)
                var hintCount = 0
                while (!HangmanRules.isWon(first, state)) {
                    val action = HangmanSolver.hintAction(first, state)
                    assertTrue(action != null)
                    state = HangmanRules.applyGuess(state, action!!)
                    hintCount++
                }
                assertTrue(hintCount <= first.word.toSet().size)
                assertEquals(0, HangmanRules.wrongGuessCount(first, state))
                assertNull(HangmanSolver.hintAction(first, state))
                assertFalse(HangmanRules.isLost(first, state))
            }
        }
    }

    @Test
    fun hintContinuesPastGuessedLettersAndRejectsForeignState() {
        val puzzle = HangmanPuzzle("fixture", Pack.EASY, "d1", "CANDLE")
        val state = HangmanRules.applyGuess(HangmanRules.initialState(puzzle), HangmanAction('A'))
        assertEquals(HangmanAction('C'), HangmanSolver.hintAction(puzzle, state))
        assertThrows(IllegalArgumentException::class.java) {
            HangmanSolver.hintAction(puzzle, HangmanRules.initialState(HangmanPuzzle("other", Pack.EASY, "d1", "CANDLE")))
        }
    }

    @Test
    fun generatorRejectsEmptyBandsAndMalformedWords() {
        assertThrows(IllegalArgumentException::class.java) {
            HangmanGenerator.generate(SplitMix64(1), Pack.EASY, listOf("orchard"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HangmanGenerator.generate(SplitMix64(1), Pack.EASY, listOf("ant", "Bad"))
        }
    }
}
