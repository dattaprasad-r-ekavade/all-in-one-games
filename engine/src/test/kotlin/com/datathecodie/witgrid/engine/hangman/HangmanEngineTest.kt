package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HangmanEngineTest {
    private val engine: PlayEngine<HangmanPuzzle, HangmanState, HangmanAction> = HangmanEngine
    private val puzzle = HangmanPuzzle("HM-TEST", Pack.MEDIUM, "d2", "BANANA")

    @Test
    fun engineUsesTheStableIdAndCanonicalBankLine() {
        val line = "HM-TEST|6|BANANA|MEDIUM|d2"
        assertEquals("hangman", engine.id)
        assertEquals(puzzle, engine.decodePuzzle(line))
        assertEquals(line, engine.encodePuzzle(puzzle))
    }

    @Test
    fun engineStartsWithNoGuessesAndHintsLeadToAWin() {
        val start = engine.initialState(puzzle)
        assertEquals(puzzle, start.puzzle)
        assertEquals(emptySet<Char>(), start.guessedLetters)
        assertEquals(0, start.extraWrongAllowed)
        assertFalse(engine.isWon(puzzle, start))
        assertFalse(engine.isLost(puzzle, start))
        assertEquals(HangmanAction('A'), engine.hintAction(puzzle, start))

        val progress = engine.applyAction(start, HangmanAction('a'))
        assertEquals(setOf('A'), progress.guessedLetters)
        assertEquals(HangmanAction('B'), engine.hintAction(puzzle, progress))

        val won = guessLetters(progress, "bn")
        assertTrue(engine.isWon(puzzle, won))
        assertFalse(engine.isLost(puzzle, won))
        assertNull(engine.hintAction(puzzle, won))
        assertThrows(IllegalArgumentException::class.java) { engine.applyContinue(won) }
    }

    @Test
    fun builtInGenerationIsDeterministicAndUsesEachPack() {
        val bands = mapOf(Pack.EASY to 3..4, Pack.MEDIUM to 5..6, Pack.HARD to 7..8, Pack.EXPERT to 9..12)
        for ((pack, band) in bands) {
            val generated = engine.generate(SplitMix64(42), pack)
            assertEquals(generated, engine.generate(SplitMix64(42), pack))
            assertEquals(pack, generated.pack)
            assertTrue(generated.word.length in band)
        }
    }

    @Test
    fun generationWithPlayableWordsUsesOnlyTheSuppliedPackBand() {
        val generated = HangmanEngine.generate(SplitMix64(42), Pack.MEDIUM, listOf("owl", "comet", "sunflower"))
        assertEquals("COMET", generated.word)
        assertEquals(Pack.MEDIUM, generated.pack)
        assertEquals("d2", generated.difficulty)
    }

    @Test
    fun continueGrantsOneWrongGuessAtEachFailureAcrossSaves() {
        val start = engine.initialState(puzzle)
        assertThrows(IllegalArgumentException::class.java) { engine.applyContinue(start) }
        val firstLoss = guessLetters(start, "acdefgh")
        assertTrue(engine.isLost(puzzle, firstLoss))
        assertNull(engine.hintAction(puzzle, firstLoss))

        val firstContinue = engine.applyContinue(firstLoss)
        assertEquals(firstLoss.guessedLetters, firstContinue.guessedLetters)
        assertEquals(1, firstContinue.extraWrongAllowed)
        assertFalse(engine.isLost(puzzle, firstContinue))
        assertThrows(IllegalArgumentException::class.java) { engine.applyContinue(firstContinue) }

        val save = engine.encodeState(firstContinue)
        val restored = engine.decodeState(save)
        assertEquals(firstContinue, restored)
        assertFalse(engine.isLost(puzzle, restored))
        assertEquals(HangmanAction('B'), engine.hintAction(puzzle, restored))
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(save.copyOf(save.size - 1)) }

        val secondLoss = engine.applyAction(restored, HangmanAction('i'))
        assertTrue(engine.isLost(puzzle, secondLoss))
        val restoredLoss = engine.decodeState(engine.encodeState(secondLoss))
        assertEquals(secondLoss, restoredLoss)
        assertTrue(engine.isLost(puzzle, restoredLoss))

        val secondContinue = engine.applyContinue(restoredLoss)
        assertEquals(secondLoss.guessedLetters, secondContinue.guessedLetters)
        assertEquals(2, secondContinue.extraWrongAllowed)
        assertFalse(engine.isLost(puzzle, secondContinue))
        assertTrue(engine.isLost(puzzle, engine.applyAction(secondContinue, HangmanAction('j'))))
        assertTrue(engine.isWon(puzzle, guessLetters(secondContinue, "bn")))
    }

    @Test
    fun legacySavesDecodeWithTheOriginalWrongGuessLimit() {
        val legacy = VersionedStateCodec.encode(0x57484D53) { output ->
            output.writeUTF("HM-TEST|6|BANANA|MEDIUM|d2")
            output.writeInt(6)
            "CDEFGH".forEach { letter -> output.writeChar(letter.code) }
        }

        val restored = engine.decodeState(legacy)
        assertEquals(HangmanState(puzzle, setOf('C', 'D', 'E', 'F', 'G', 'H')), restored)
        assertTrue(engine.isLost(puzzle, restored))
        assertArrayEquals(legacy, engine.encodeState(restored))
        assertFalse(engine.isLost(puzzle, engine.applyContinue(restored)))
    }

    private fun guessLetters(state: HangmanState, letters: String): HangmanState =
        letters.fold(state) { current, letter -> engine.applyAction(current, HangmanAction(letter)) }
}
