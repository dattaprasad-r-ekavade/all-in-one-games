package com.datathecodie.witgrid.engine.wordsearch.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.allDirectionPuzzle
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.engine
import com.datathecodie.witgrid.engine.wordsearch.spec.WordSearchSpecFixtures.puzzleOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Independent Word Search grid rules from plan 17.5: determinism and filler letters. */
class WordSearchGridSpecTest {

    @Test
    fun sameSeedGivesTheSameGridOnEveryPack() {
        // Plan 17.1 and 7.3: the same seed gives the same layout, whatever the machine.
        for (pack in Pack.entries) {
            for (seed in listOf(1L, 42L, 20261130L)) {
                val first = engine.encodePuzzle(engine.generate(SplitMix64(seed), pack))
                val second = engine.encodePuzzle(engine.generate(SplitMix64(seed), pack))

                assertEquals(first, second, "pack $pack, seed $seed")
            }
        }
    }

    @Test
    fun sameSeedGivesTheSameGridAsAFreshEngineCall() {
        // Repeated calls to the same object must not leak state between seeds.
        val fromFirstCall = engine.encodePuzzle(engine.generate(SplitMix64(7L), Pack.MEDIUM))
        engine.encodePuzzle(engine.generate(SplitMix64(8L), Pack.MEDIUM))
        val fromThirdCall = engine.encodePuzzle(engine.generate(SplitMix64(7L), Pack.MEDIUM))

        assertEquals(fromFirstCall, fromThirdCall)
    }

    @Test
    fun handMadeBoardHasNoExtraBlockListWordInAnyDirection() {
        // Hand-checked: the 6x6 fixture uses filler Q, X, Z, J, V, so no word of the block list can
        // be read from them. Only the listed words sit on the board, so the block-list scan is empty.
        assertEquals(emptyList<String>(), WordSearchEngine.blockedWordsIn(allDirectionPuzzle()))
    }

    @Test
    fun tinyBoardOfFillerLettersHasNoBlockListWord() {
        // A 3x3 board of Z, Q and J cannot spell any word of three or more letters, so the scan is empty.
        val tiny = puzzleOf(listOf("ZQJ", "QZJ", "JQZ"), listOf("CAT"))

        assertEquals(emptyList<String>(), WordSearchEngine.blockedWordsIn(tiny))
    }

    @Test
    fun generatedBoardsNeverShowAnExtraBlockListWord() {
        // Filler letters are drawn from the seed; the block-list scan must stay empty for every seed tried.
        for (pack in Pack.entries) {
            for (seed in 1L..10L) {
                val puzzle = engine.generate(SplitMix64(seed), pack)

                assertTrue(
                    WordSearchEngine.blockedWordsIn(puzzle).isEmpty(),
                    "pack $pack, seed $seed has an extra block-list word",
                )
            }
        }
    }
}
