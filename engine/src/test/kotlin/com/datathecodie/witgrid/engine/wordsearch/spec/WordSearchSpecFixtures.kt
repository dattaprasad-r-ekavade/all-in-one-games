package com.datathecodie.witgrid.engine.wordsearch.spec

import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchAction
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState

/**
 * Hand-made Word Search boards for the independent spec tests (plan 17.5, WS3).
 *
 * Every engine call the tests make goes through this file, so a name change in WS1 or WS2 is
 * a one-line fix here. Assumed API (the lead confirms or fixes it when WS1 lands):
 * - package `com.datathecodie.witgrid.engine.wordsearch`, engine object `WordSearchEngine`,
 *   a `PlayEngine<WordSearchPuzzle, WordSearchState, WordSearchAction>`;
 * - `WordSearchPuzzle(rows: List<String>, words: List<String>)` builds a fixed board. Rows are
 *   lowercase or uppercase letters, all the same width;
 * - `WordSearchAction.Select(start: Int, end: Int)` takes cell indexes, index = row * width + column;
 * - the state exposes the grid letters and the found words only through [foundWords] and [gridRows] below.
 * - `WordSearchEngine.blockedWordsIn(puzzle)` lists every word from the block list (plan 17.2, F5)
 *   that can be read in any of the eight directions on the grid. An empty list means no extra block-list word.
 *
 * Plan rules the fixtures rely on (plan 17.5): a grid with hidden words in eight directions, drag to
 * select, theme lists from the word asset, and filler letters that do not make extra block-list words.
 */
internal object WordSearchSpecFixtures {

    /** Shared engine under test, typed through the public contract only. */
    val engine: PlayEngine<WordSearchPuzzle, WordSearchState, WordSearchAction> = WordSearchEngine

    /**
     * 6x6 board. Each listed word sits in exactly one of the eight directions, with its
     * start and end cell given as index = row * 6 + column. Filler letters are Q, X, Z, J, V
     * (no listed word can be read from them).
     *
     * Row 0:  C A T E D Q
     * Row 1:  X X U X O X
     * Row 2:  S H X Z G T
     * Row 3:  R U Z O E Q
     * Row 4:  I J N A B Q
     * Row 5:  F V P M A L
     *
     * Direction check (row, column of the first letter; the word runs in the stated direction):
     * - CAT   East        start (0,0) =  0, end (0,2) =  2
     * - HUE   North-East  start (2,1) = 13, end (0,3) =  3
     * - FIR   North       start (5,0) = 30, end (3,0) = 18
     * - BOX   North-West  start (4,4) = 28, end (2,2) = 14
     * - LAMP  West        start (5,5) = 35, end (5,2) = 32
     * - TEA   South-West  start (2,5) = 17, end (4,3) = 27
     * - DOG   South       start (0,4) =  4, end (2,4) = 16
     * - SUN   South-East  start (2,0) = 12, end (4,2) = 26
     */
    val allDirectionRows: List<String> = listOf(
        "CATEDQ",
        "XXUXOX",
        "SHXZGT",
        "RUZOEQ",
        "IJNABQ",
        "FVPMAL",
    )

    val allDirectionWords: List<String> = listOf("CAT", "HUE", "FIR", "BOX", "LAMP", "TEA", "DOG", "SUN")

    /** Start and end indexes for each word of [allDirectionWords], in the same order. */
    val allDirectionSelections: Map<String, Pair<Int, Int>> = mapOf(
        "CAT" to (0 to 2),
        "HUE" to (13 to 3),
        "FIR" to (30 to 18),
        "BOX" to (28 to 14),
        "LAMP" to (35 to 32),
        "TEA" to (17 to 27),
        "DOG" to (4 to 16),
        "SUN" to (12 to 26),
    )

    /** Width of [allDirectionRows]. */
    const val WIDTH = 6

    /** Index of the cell at [row] and [column] on the 6x6 board. */
    fun index(row: Int, column: Int): Int = row * WIDTH + column

    fun puzzleOf(rows: List<String>, words: List<String>): WordSearchPuzzle = WordSearchPuzzle(rows, words)

    fun allDirectionPuzzle(): WordSearchPuzzle = puzzleOf(allDirectionRows, allDirectionWords)

    fun select(start: Int, end: Int): WordSearchAction = WordSearchAction.Select(start, end)

    /** Words the player has found so far in [state]. */
    fun foundWords(state: WordSearchState): Set<String> = state.foundWords

    /** Board letters as rows, read from [state] or the puzzle, for checking the fixture itself. */
    fun gridRows(puzzle: WordSearchPuzzle): List<String> = puzzle.rows

    /** Applies a selection and returns the new state; the found set after it is what the tests compare. */
    fun applySelection(state: WordSearchState, start: Int, end: Int): WordSearchState =
        engine.applyAction(state, select(start, end))

    /**
     * Applies a selection that the rules should reject. Returns the state after the attempt:
     * the same state if the engine rejected it with an exception, or the returned state otherwise.
     * Both outcomes are accepted by the "changes nothing" tests (see the handoff note).
     */
    fun attemptSelection(state: WordSearchState, start: Int, end: Int): WordSearchState =
        try {
            applySelection(state, start, end)
        } catch (rejected: IllegalArgumentException) {
            state
        }
}
