package com.datathecodie.witgrid.engine.wordsearch.spec

import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.WIDTH
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.allDirectionPuzzle
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.allDirectionRows
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.allDirectionSelections
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.allDirectionWords
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.applySelection
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.attemptSelection
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.engine
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.foundWords
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.index
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.puzzleOf
import kotlin.math.sign
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Independent Word Search rules from plan 17.5 (selection, found words, win, lost), on hand-made boards. */
class WordSearchPlaySpecTest {

    @Test
    fun selectingAWordInEachOfTheEightDirectionsMarksItFound() {
        val puzzle = allDirectionPuzzle()
        for (word in allDirectionWords) {
            val (start, end) = allDirectionSelections.getValue(word)
            val initial = engine.initialState(puzzle)
            val next = applySelection(initial, start, end)

            // Expected: the cells from start to end spell the listed word, so only that word is found.
            assertEquals(setOf(word), foundWords(next), "direction case for $word")
        }
    }

    @Test
    fun theFixtureCoversEightDistinctDirections() {
        // Sanity check on the fixture itself: eight words, eight different (row step, column step) pairs.
        val steps = allDirectionWords.map { word ->
            val (start, end) = allDirectionSelections.getValue(word)
            val rowStep = (end / WIDTH - start / WIDTH).sign
            val columnStep = (end % WIDTH - start % WIDTH).sign
            rowStep to columnStep
        }
        assertEquals(8, steps.toSet().size)
        assertFalse((0 to 0) in steps)
    }

    @Test
    fun reversedSelectionOfAPlacedWordAlsoMarksItFound() {
        // Plan 17.5 does not fix this. Decision for the lead: a drag from the last letter to the
        // first counts, because the player sees the same letters on the same line.
        val puzzle = allDirectionPuzzle()
        val (start, end) = allDirectionSelections.getValue("CAT")
        val next = applySelection(engine.initialState(puzzle), end, start)

        assertEquals(setOf("CAT"), foundWords(next))
    }

    @Test
    fun notAStraightLineChangesNothing() {
        val puzzle = allDirectionPuzzle()
        val before = engine.initialState(puzzle)

        // From row 0 column 0 to row 1 column 2: a knight-like step, not a line of cells.
        val after = attemptSelection(before, index(0, 0), index(1, 2))

        assertEquals(emptySet<String>(), foundWords(after))
    }

    @Test
    fun aStraightLineThatSpellsNoListedWordChangesNothing() {
        val puzzle = allDirectionPuzzle()
        val before = engine.initialState(puzzle)

        // Row 1 columns 0 to 2 reads X X U: a straight line, but not a listed word.
        val after = attemptSelection(before, index(1, 0), index(1, 2))

        assertEquals(emptySet<String>(), foundWords(after))
        assertFalse(engine.isWon(puzzle, after))
    }

    @Test
    fun aWordOnTheBoardButNotInTheListIsNotFound() {
        // HUE is on the board, but this level only lists CAT. Selecting HUE must change nothing.
        val puzzle = puzzleOf(allDirectionRows, listOf("CAT"))
        val (start, end) = allDirectionSelections.getValue("HUE")

        val after = attemptSelection(engine.initialState(puzzle), start, end)

        assertEquals(emptySet<String>(), foundWords(after))
    }

    @Test
    fun aSelectionOfTheSameWordTwiceKeepsItFoundOnce() {
        val puzzle = allDirectionPuzzle()
        val (start, end) = allDirectionSelections.getValue("DOG")
        val once = applySelection(engine.initialState(puzzle), start, end)
        val twice = attemptSelection(once, start, end)

        assertEquals(setOf("DOG"), foundWords(twice))
    }

    @Test
    fun winsOnlyWhenEveryListedWordIsFound() {
        val puzzle = allDirectionPuzzle()
        var state = engine.initialState(puzzle)

        // Find seven of eight words: not won yet.
        for (word in allDirectionWords.dropLast(1)) {
            val (start, end) = allDirectionSelections.getValue(word)
            state = applySelection(state, start, end)
        }
        assertEquals(7, foundWords(state).size)
        assertFalse(engine.isWon(puzzle, state))

        // Find the eighth: won.
        val (lastStart, lastEnd) = allDirectionSelections.getValue(allDirectionWords.last())
        state = applySelection(state, lastStart, lastEnd)
        assertEquals(allDirectionWords.toSet(), foundWords(state))
        assertTrue(engine.isWon(puzzle, state))
    }

    @Test
    fun notWonAndNotLostAtTheStartOfALevel() {
        val puzzle = allDirectionPuzzle()
        val start = engine.initialState(puzzle)

        assertEquals(emptySet<String>(), foundWords(start))
        assertFalse(engine.isWon(puzzle, start))
        assertFalse(engine.isLost(puzzle, start))
    }

    @Test
    fun aWordSearchLevelIsNeverLostAfterAnyLegalSelection() {
        // Plan 17.5 gives Word Search no fail state. Pick up a few legal and illegal selections.
        val puzzle = allDirectionPuzzle()
        var state = engine.initialState(puzzle)
        state = attemptSelection(state, index(0, 0), index(1, 2))
        state = attemptSelection(state, index(1, 0), index(1, 2))
        val (start, end) = allDirectionSelections.getValue("SUN")
        state = applySelection(state, start, end)

        assertFalse(engine.isLost(puzzle, state))
    }
}
