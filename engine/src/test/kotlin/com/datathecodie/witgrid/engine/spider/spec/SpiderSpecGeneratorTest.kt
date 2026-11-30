package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Independent spec tests for plan 17.3 (Spider Solitaire) generation.
 * Seed 1 must give 10 winnable levels in each pack (checked by the solver, not by trusting the generator).
 * Hint-play is run on one Easy level only, to keep the test fast.
 */
class SpiderSpecGeneratorTest {
    @Test
    fun seedOneGivesTenWinnableLevelsInEachPack() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) { index ->
                val puzzle = SpiderEngine.generate(rng, pack)
                assertEquals(pack, puzzle.pack)
                val verdict = SpiderSolver.solveVerdict(SpiderEngine.initialState(puzzle))
                assertTrue(
                    verdict is SpiderSolver.SolveVerdict.Win,
                    "Level ${index + 1} of $pack (seed ${puzzle.seed}) is not solved by the solver",
                )
            }
        }
    }

    @Test
    fun hintsAloneFinishTheFirstEasyLevel() {
        val puzzle = SpiderEngine.generate(SplitMix64(1L), Pack.EASY)
        var state = SpiderEngine.initialState(puzzle)
        var moves = 0
        while (!SpiderEngine.isWon(puzzle, state) && moves < 1_000) {
            val hint = SpiderEngine.hintAction(puzzle, state)
            assertNotNull(hint, "No hint after $moves moves on Easy seed ${puzzle.seed}")
            state = SpiderEngine.applyAction(state, requireNotNull(hint))
            moves++
        }
        assertTrue(SpiderEngine.isWon(puzzle, state), "Following hints did not win Easy seed ${puzzle.seed}")
    }
}
