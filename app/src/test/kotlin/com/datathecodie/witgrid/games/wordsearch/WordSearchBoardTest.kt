package com.datathecodie.witgrid.games.wordsearch

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchDirection
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WordSearchBoardTest {
    @Test
    fun inputSelectionPlaysFixtureToTheEnd() {
        val puzzle = playPuzzle()
        val level = GameLevel(
            ref = LevelRef("wordsearch", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.cellCount,
            puzzle = puzzle,
        )
        var state = WordSearchGameModule.newState(level)

        val across = requireNotNull(WordSearchBoardInput.selection(state, 0, 2))
        assertEquals(Select(0, 2), across)
        state = WordSearchGameModule.applyAction(state, across)
        assertEquals(setOf("CAT"), state.foundWords)
        assertEquals(listOf(0, 1, 2), WordSearchBoardInput.foundLines(state).single())

        val backward = requireNotNull(WordSearchBoardInput.selection(state, 10, 8))
        assertEquals(Select(10, 8), backward)
        state = WordSearchGameModule.applyAction(state, backward)

        assertTrue(WordSearchGameModule.isWon(level, state))
        assertFalse(WordSearchGameModule.isLost(level, state))
        assertNull(WordSearchBoardInput.selection(state, 0, 2))
        assertNull(WordSearchBoardInput.selection(state, 8, 10))
    }

    @Test
    fun dragCommitUsesReleaseCellAfterFingerReturnsAlongThePath() {
        val state = WordSearchState(playPuzzle(), emptySet())
        val drag = WordSearchDrag(start = 0, current = 2, release = 2)
        assertEquals(Select(0, 2), WordSearchBoardInput.selection(state, drag))
        assertEquals(listOf(0, 1, 2), WordSearchBoardInput.snappedCells(state.puzzle, drag.start, drag.current))
    }

    @Test
    fun foundWordDisplaysThePlacementSelectedByThePlayer() {
        val puzzle = playPuzzle().copy(rows = listOf("CATX", "XXXX", "CATX", "XXXX"), words = listOf("CAT"))
        val state = WordSearchState(puzzle, emptySet())
        val selected = requireNotNull(WordSearchBoardInput.selection(state, 8, 10))
        val found = WordSearchGameModule.applyAction(state, selected)
        assertEquals(listOf(8, 9, 10), WordSearchBoardInput.foundLines(found).single())
        assertTrue(WordSearchBoardInput.cellSpeech(found, 9).found)
        assertFalse(WordSearchBoardInput.cellSpeech(found, 1).found)
    }

    @Test
    fun wrongAndRepeatSelectionsClearWithoutAnAction() {
        val state = WordSearchState(playPuzzle(), emptySet())
        assertNull(WordSearchBoardInput.selection(state, 0, 3))
        assertEquals(emptyList<Int>(), WordSearchBoardInput.snappedCells(state.puzzle, -1, 0))
        assertNull(WordSearchBoardInput.selection(state, 0, 0))
    }

    @Test
    fun snapUsesTheNearestPermittedDirectionAndStaysOnTheGrid() {
        val orthogonal = gridPuzzle(setOf(WordSearchDirection.EAST, WordSearchDirection.SOUTH))
        assertEquals(listOf(0, 1, 2), WordSearchBoardInput.snappedCells(orthogonal, 0, 2))
        // Equal east and south components keep east, the earlier direction.
        assertEquals(listOf(6, 7, 8), WordSearchBoardInput.snappedCells(orthogonal, 6, 18))
        assertEquals(listOf(6, 11, 16), WordSearchBoardInput.snappedCells(orthogonal, 6, 16))

        val diagonalOnly = gridPuzzle(setOf(WordSearchDirection.SOUTH_EAST))
        assertEquals(listOf(6, 12, 18), WordSearchBoardInput.snappedCells(diagonalOnly, 6, 9))
        // North-east from the top row would leave the grid, so the line is dropped.
        val upward = gridPuzzle(setOf(WordSearchDirection.NORTH_EAST))
        assertEquals(emptyList<Int>(), WordSearchBoardInput.snappedCells(upward, 0, 4))

        val all = gridPuzzle(WordSearchDirection.entries.toSet())
        assertEquals(listOf(0, 6, 12), WordSearchBoardInput.snappedCells(all, 0, 12))
    }

    @Test
    fun cellAndWordLabelsNameLetterPlaceAndFoundState() {
        var state = WordSearchState(playPuzzle(), emptySet())
        val hidden = WordSearchBoardInput.cellSpeech(state, 0)
        assertEquals(WordSearchCellSpeech('C', row = 1, column = 1, found = false), hidden)
        assertEquals(
            WordSearchCellLabel(R.string.wordsearch_cell_not_found, "C", 1, 1),
            wordSearchCellLabel(hidden),
        )
        assertEquals(
            WordSearchWordLabel(R.string.wordsearch_word_not_found, "DOG"),
            wordSearchWordLabel(WordSearchBoardInput.wordSpeech(state, "DOG")),
        )

        state = state.copy(foundWords = setOf("CAT"))
        val found = WordSearchBoardInput.cellSpeech(state, 2)
        assertEquals(WordSearchCellSpeech('T', row = 1, column = 3, found = true), found)
        assertEquals(
            WordSearchCellLabel(R.string.wordsearch_cell_found, "T", 1, 3),
            wordSearchCellLabel(found),
        )
        assertFalse(WordSearchBoardInput.cellSpeech(state, 3).found)
        assertEquals(
            WordSearchWordLabel(R.string.wordsearch_word_found, "CAT"),
            wordSearchWordLabel(WordSearchBoardInput.wordSpeech(state, "CAT")),
        )
        assertThrows(IllegalArgumentException::class.java) {
            WordSearchBoardInput.wordSpeech(state, "BIRD")
        }
    }

    private fun playPuzzle(): WordSearchPuzzle = WordSearchPuzzle(
        bankId = "ws-play",
        pack = Pack.EASY,
        difficulty = "d1",
        rows = listOf(
            "CATX",
            "XXXX",
            "DOGX",
            "XXXX",
        ),
        words = listOf("CAT", "DOG"),
        allowedDirections = setOf(WordSearchDirection.EAST, WordSearchDirection.SOUTH),
    )

    private fun gridPuzzle(directions: Set<WordSearchDirection>): WordSearchPuzzle = WordSearchPuzzle(
        bankId = "ws-snap",
        pack = Pack.EASY,
        difficulty = "d1",
        rows = List(5) { "ABCDE" },
        words = listOf("ABC"),
        allowedDirections = directions,
    )
}
