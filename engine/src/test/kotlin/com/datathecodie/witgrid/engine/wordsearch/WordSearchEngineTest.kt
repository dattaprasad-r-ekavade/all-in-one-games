package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class WordSearchEngineTest {
    private val fixture = WordSearchPuzzle(
        bankId = "ws-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        rows = listOf("CATX", "XXXX", "DOGS", "XXXX"),
        words = listOf("CAT", "DOG"),
        allowedDirections = setOf(WordSearchDirection.EAST),
    )
    private val themeWithEmbeddedBlockedWord = listOf("SCATTER", "BERRY", "CABIN", "DAISY", "EAGLE")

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
            WordSearchEngine.applyAction(found, Select(start = 0, end = 2))
        }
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

    @Test
    fun selectedSecondPlacementKeepsItsLineAndRoundTrips() {
        val puzzle = fixture.copy(rows = listOf("CATX", "XXXX", "CATX", "XXXX"), words = listOf("CAT"))
        val selected = WordSearchEngine.applyAction(WordSearchEngine.initialState(puzzle), Select(8, 10))
        assertEquals(Select(8, 10), selected.foundLines["CAT"])
        assertEquals(selected, WordSearchEngine.decodeState(WordSearchEngine.encodeState(selected)))
    }

    @Test
    fun oldVersionSaveUsesSolverPlacement() {
        val bytes = ByteArrayOutputStream().also { buffer ->
            DataOutputStream(buffer).use { output ->
                output.writeInt(0x57535053)
                output.writeByte(1)
                output.writeUTF(WordSearchCodec.encodePuzzle(fixture))
                output.writeInt(1)
                output.writeUTF("CAT")
            }
        }.toByteArray()
        val decoded = WordSearchStateCodec.decode(bytes)
        assertEquals(setOf("CAT"), decoded.foundWords)
        assertEquals(WordSearchSolver.findSelection(fixture, "CAT"), decoded.foundLines["CAT"])
    }

    @Test
    fun stateCodecRejectsSavedLineThatDoesNotSpellTheWord() {
        val bytes = ByteArrayOutputStream().also { buffer ->
            DataOutputStream(buffer).use { output ->
                output.writeInt(0x57535053)
                output.writeByte(2)
                output.writeUTF(WordSearchCodec.encodePuzzle(fixture))
                output.writeInt(1)
                output.writeUTF("CAT")
                output.writeInt(0)
                output.writeInt(3)
            }
        }.toByteArray()
        assertThrows(IllegalArgumentException::class.java) { WordSearchStateCodec.decode(bytes) }
    }

    @Test
    fun hintsAloneFindEveryWordAndStopAfterWinning() {
        var state = WordSearchEngine.initialState(fixture)
        while (!WordSearchEngine.isWon(fixture, state)) {
            val hint = WordSearchEngine.hintAction(fixture, state)
            assertTrue(hint != null)
            state = WordSearchEngine.applyAction(state, requireNotNull(hint))
        }

        assertTrue(WordSearchEngine.isWon(fixture, state))
        assertEquals(null, WordSearchEngine.hintAction(fixture, state))
    }

    @Test
    fun seedOneGeneratesTenWinnableLevelsPerPackDeterministically() {
        for (pack in Pack.entries) {
            val firstStream = SplitMix64(1L)
            val secondStream = SplitMix64(1L)
            repeat(10) {
                val first = WordSearchEngine.generate(firstStream, pack)
                val second = WordSearchEngine.generate(secondStream, pack)
                assertEquals(first, second)
                assertEquals(pack, first.pack)
                assertEquals(WordSearchGenerator.configFor(pack).difficulty, first.difficulty)
                var state = WordSearchEngine.initialState(first)
                while (!WordSearchEngine.isWon(first, state)) {
                    val hint = WordSearchEngine.hintAction(first, state)
                    assertTrue(hint != null)
                    state = WordSearchEngine.applyAction(state, requireNotNull(hint))
                }
            }
        }
    }

    @Test
    fun themeGenerationExcludesBlockedWordsFromTheGrid() {
        val puzzle = WordSearchEngine.generate(
            rng = SplitMix64(73L),
            pack = Pack.EASY,
            themeWords = listOf("apple", "berry", "cabin", "daisy", "eagle", "field", "grape", "cat", "dog"),
            forbiddenWords = setOf("cat", "dog"),
        )

        assertFalse(gridContains(puzzle, "CAT"))
        assertFalse(gridContains(puzzle, "DOG"))
    }

    @Test
    fun themeGenerationAllowsABlockedWordInsideOnePlacedWord() {
        val puzzle = WordSearchEngine.generate(
            rng = SplitMix64(73L),
            pack = Pack.EASY,
            themeWords = themeWithEmbeddedBlockedWord,
            forbiddenWords = setOf("cat"),
        )

        assertTrue("SCATTER" in puzzle.words)
        assertTrue(gridContains(puzzle, "CAT"))
    }

    @Test
    fun themeGenerationRejectsBlockedWordsThatUseFillerOrCrossPlacements() {
        // Seed 4 spells INK using two letters of CABIN and one filler cell.
        // Seed 5 spells TEA across SCATTER and EAGLE, sharing one cell with CABIN.
        for ((seed, blockedWord) in listOf(4L to "INK", 5L to "TEA")) {
            val unfiltered = WordSearchEngine.generate(SplitMix64(seed), Pack.EASY, themeWithEmbeddedBlockedWord)
            assertTrue(gridContains(unfiltered, blockedWord), "seed $seed must exercise the block list")

            val filtered = WordSearchEngine.generate(
                rng = SplitMix64(seed),
                pack = Pack.EASY,
                themeWords = themeWithEmbeddedBlockedWord,
                forbiddenWords = setOf(blockedWord),
            )
            assertFalse(gridContains(filtered, blockedWord), "seed $seed must reject $blockedWord")
        }
    }

    @Test
    fun wordsThatAreReversesOfEachOtherCanBothBeFoundOnTheSameLine() {
        val puzzle = fixture.copy(rows = listOf("TAPX", "XXXX", "XXXX", "XXXX"), words = listOf("TAP", "PAT"),
            allowedDirections = setOf(WordSearchDirection.EAST, WordSearchDirection.WEST))
        val first = WordSearchEngine.applyAction(WordSearchEngine.initialState(puzzle), Select(start = 0, end = 2))
        assertEquals(setOf("TAP"), first.foundWords)
        val second = WordSearchEngine.applyAction(first, Select(start = 0, end = 2))
        assertEquals(setOf("TAP", "PAT"), second.foundWords)
        assertTrue(WordSearchEngine.isWon(puzzle, second))
    }

    @Test
    fun wordSearchDoesNotAllowContinue() {
        val state = WordSearchEngine.initialState(fixture)
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchEngine.applyContinue(state)
        }
    }

    private fun gridContains(puzzle: WordSearchPuzzle, word: String): Boolean =
        (0 until puzzle.cellCount).any { start ->
            WordSearchDirection.entries.any { direction ->
                val end = direction.step(start, word.length - 1, puzzle.width, puzzle.height)
                end != null && word.indices.all { offset ->
                    val row = start / puzzle.width + direction.rowStep * offset
                    val column = start % puzzle.width + direction.columnStep * offset
                    puzzle.rows[row][column] == word[offset]
                }
            }
        }
}
