package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderGeneratorTest {
    @Test
    fun seedOneGeneratesTenWinnableDealsPerPackThatHintsCanFinish() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) {
                val puzzle = SpiderEngine.generate(rng, pack)
                assertEquals(pack, puzzle.pack)
                var state = SpiderEngine.initialState(puzzle)
                var moveCount = 0
                while (!SpiderEngine.isWon(puzzle, state) && moveCount < 1_000) {
                    val hint = SpiderEngine.hintAction(puzzle, state)
                    assertNotNull(hint, "No winning hint for $pack seed ${puzzle.seed}")
                    state = SpiderEngine.applyAction(state, requireNotNull(hint))
                    moveCount++
                }
                assertTrue(SpiderEngine.isWon(puzzle, state), "Hints did not finish $pack seed ${puzzle.seed}")
            }
        }
    }

    @Test
    fun sameSeedAndPackGenerateTheSamePuzzle() {
        val first = SpiderEngine.generate(SplitMix64(1L), Pack.EASY)
        val second = SpiderEngine.generate(SplitMix64(1L), Pack.EASY)
        assertEquals(first, second)
    }
}
