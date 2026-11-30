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
            var candidates = 0
            var generationNanos = 0L
            repeat(10) {
                val started = System.nanoTime()
                val puzzle = SpiderGenerator.generate(rng, pack) { candidates++ }
                generationNanos += System.nanoTime() - started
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
            println("$pack seed 1: 10/$candidates solver wins in ${generationNanos / 1_000_000} ms")
        }
    }

    @Test
    fun decodedFourSuitDealCanResumeWinningHintsWithAFreshHintSession() {
        val generated = SpiderEngine.generate(SplitMix64(1L), Pack.EXPERT)
        val puzzle = SpiderEngine.decodePuzzle(SpiderEngine.encodePuzzle(generated))
        val initial = SpiderEngine.initialState(puzzle)
        assertEquals(puzzle.seed, generated.seed)
        assertEquals(initial, SpiderEngine.initialState(generated))
        val firstSession = SpiderHints()
        var state = initial
        repeat(5) {
            state = SpiderEngine.applyAction(state, requireNotNull(firstSession.hintAction(state)))
        }

        state = SpiderEngine.decodeState(SpiderEngine.encodeState(state))
        assertEquals(puzzle, state.puzzle)
        val resumedSession = SpiderHints()
        repeat(1_000) {
            if (SpiderEngine.isWon(puzzle, state)) return
            val hint = resumedSession.hintAction(state)
            assertNotNull(hint, "No hint after restoring Expert seed ${puzzle.seed} at move ${state.moveCount}")
            state = SpiderEngine.applyAction(state, requireNotNull(hint))
        }
        assertTrue(SpiderEngine.isWon(puzzle, state))
    }

    @Test
    fun sameSeedAndPackGenerateTheSamePuzzle() {
        val first = SpiderEngine.generate(SplitMix64(1L), Pack.EASY)
        val second = SpiderEngine.generate(SplitMix64(1L), Pack.EASY)
        assertEquals(first, second)
    }
}
