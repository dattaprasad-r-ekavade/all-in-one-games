package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WordSearchEngineTest {
    private val fixture = WordSearchPuzzle(
        bankId = "ws-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        rows = listOf("CATX", "XXXX", "DOGS", "XXXX"),
        words = listOf("CAT", "DOG"),
        allowedDirections = setOf(WordSearchDirection.EAST),
    )

    @Test
    fun bankLineRoundTripsWithCanonicalDirections() {
        val puzzle = fixture.copy(allowedDirections = linkedSetOf(WordSearchDirection.SOUTH, WordSearchDirection.EAST))
        val encoded = WordSearchCodec.encodePuzzle(puzzle)
        assertEquals("ws-fixture|16|CATX/XXXX/DOGS/XXXX;CAT,DOG;EAST,SOUTH|EASY|d1", encoded)
        assertEquals(puzzle, WordSearchCodec.decodeLine(encoded))
        assertEquals("wordsearch", WordSearchEngine.id)
        assertEquals(puzzle, WordSearchEngine.decodePuzzle(WordSearchEngine.encodePuzzle(puzzle)))
    }

    @Test
    fun malformedPayloadAndMismatchedBankSizeAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchCodec.decodeLine("ws|16|CATX/XXXX/DOGS/XXXX;CAT,DOG;NOT_A_DIRECTION|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchCodec.decodeLine("ws|15|CATX/XXXX/DOGS/XXXX;CAT,DOG;EAST|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchPuzzle("ws", Pack.EASY, "d1", listOf("CAT"), listOf("DOG"), setOf(WordSearchDirection.EAST))
        }
    }

    @Test
    fun selectionsFindWordsInEitherDragOrientationAndWinTheLevel() {
        var state = WordSearchEngine.initialState(fixture)
        assertFalse(WordSearchEngine.isWon(fixture, state))
        assertFalse(WordSearchEngine.isLost(fixture, state))

        state = WordSearchEngine.applyAction(state, Select(start = 2, end = 0))
        assertEquals(setOf("CAT"), state.foundWords)
        assertFalse(WordSearchEngine.isWon(fixture, state))
        state = WordSearchEngine.applyAction(state, Select(start = 8, end = 10))
        assertTrue(WordSearchEngine.isWon(fixture, state))
        assertFalse(WordSearchEngine.isLost(fixture, state))
    }

    @Test
    fun malformedOrIncorrectSelectionsAreRejected() {
        val state = WordSearchEngine.initialState(fixture)
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.applyAction(state, Select(start = -1, end = 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.applyAction(state, Select(start = 0, end = 5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.applyAction(state, Select(start = 0, end = 3))
        }
        val found = WordSearchEngine.applyAction(state, Select(start = 0, end = 2))
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.applyAction(found, Select(start = 2, end = 0))
        }
    }

    @Test
    fun saveCodecRoundTripsProgressAndRejectsMalformedBytes() {
        val progress = WordSearchEngine.applyAction(WordSearchEngine.initialState(fixture), Select(0, 2))
        assertEquals(progress, WordSearchEngine.decodeState(WordSearchEngine.encodeState(progress)))
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.decodeState(byteArrayOf(1, 2, 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchStateCodec.encode(progress.copy(foundWords = setOf("MISSING")))
        }
    }
}
