package com.datathecodie.witgrid.engine.wordsearch.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchDirection
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import org.junit.jupiter.api.Assertions.assertThrows

/** Hand-made boards and an asset-free theme for the independent Word Search spec tests. */
internal object WordSearchSpecFixtures {

    /** Shared engine under test, typed through the public contract only. */
    val engine: PlayEngine<WordSearchPuzzle, WordSearchState, Select> = WordSearchEngine

    private val themeWords = listOf(
        "BADGER", "BEAR", "CAMEL", "CRANE", "DONKEY", "EAGLE", "FALCON", "HERON",
        "JAGUAR", "LIZARD", "OTTER", "PANDA", "ROBIN", "TIGER",
    )
    private val forbiddenWords = setOf("FOX", "ELK", "OWL")

    /**
     * 6x6 board. Each listed word sits in exactly one of the eight directions, with its
     * start and end cell given as index = row * 6 + column.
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

    fun puzzleOf(rows: List<String>, words: List<String>): WordSearchPuzzle = WordSearchPuzzle(
        bankId = "WS-SPEC",
        pack = Pack.EXPERT,
        difficulty = "d4",
        rows = rows,
        words = words,
        allowedDirections = WordSearchDirection.entries.toSet(),
    )

    fun allDirectionPuzzle(): WordSearchPuzzle = puzzleOf(allDirectionRows, allDirectionWords)

    fun foundWords(state: WordSearchState): Set<String> = state.foundWords

    fun applySelection(state: WordSearchState, start: Int, end: Int): WordSearchState =
        engine.applyAction(state, Select(start, end))

    fun attemptSelection(state: WordSearchState, start: Int, end: Int): WordSearchState {
        assertThrows(IllegalArgumentException::class.java) {
            applySelection(state, start, end)
        }
        return state
    }

    fun generateWithBlockList(rng: SplitMix64, pack: Pack): WordSearchPuzzle =
        WordSearchEngine.generate(rng, pack, themeWords, forbiddenWords)

    fun blockedWordsIn(puzzle: WordSearchPuzzle): List<String> = forbiddenWords.filter { word ->
        (0 until puzzle.cellCount).any { start ->
            puzzle.allowedDirections.any { direction ->
                word.indices.all { offset ->
                    val row = start / puzzle.width + direction.rowStep * offset
                    val column = start % puzzle.width + direction.columnStep * offset
                    puzzle.rows.getOrNull(row)?.getOrNull(column) == word[offset]
                }
            }
        }
    }
}
