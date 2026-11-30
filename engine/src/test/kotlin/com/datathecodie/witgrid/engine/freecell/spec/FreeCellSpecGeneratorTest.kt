package com.datathecodie.witgrid.engine.freecell.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.freecell.FreeCellDeal
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Generator and hint checks for FreeCell (plan 17.3: seed deal, solver must win).
 */
class FreeCellSpecGeneratorTest {
    @Test
    fun seedOneGivesTenWinnableLevelsInEachPack() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) { index ->
                val puzzle = FreeCellEngine.generate(rng, pack)
                assertEquals(pack, puzzle.pack, "pack $pack level ${index + 1}")
                val solution = FreeCellSolver.solve(FreeCellDeal.deal(puzzle))
                assertNotNull(solution, "pack $pack level ${index + 1} must be winnable from its deal")
            }
        }
    }

    @Test
    fun sameSeedGivesTheSameGeneratedLevel() {
        val first = FreeCellEngine.generate(SplitMix64(1L), Pack.EASY)
        val second = FreeCellEngine.generate(SplitMix64(1L), Pack.EASY)
        assertEquals(first, second)
        assertEquals(FreeCellDeal.deal(first).tableau, FreeCellDeal.deal(second).tableau)
    }

    @Test
    fun followingHintsAloneReachesAWinOnTheFirstEasyLevel() {
        // Take the first Easy level from seed 1 and play only the hinted move each turn.
        val puzzle = FreeCellEngine.generate(SplitMix64(1L), Pack.EASY)
        var state = FreeCellEngine.initialState(puzzle)
        var steps = 0
        val maximumSteps = 5000
        while (!FreeCellEngine.isWon(puzzle, state)) {
            val hint = FreeCellEngine.hintAction(puzzle, state)
                ?: throw AssertionError("No hint after $steps moves, and the level is not won yet")
            state = FreeCellEngine.applyAction(state, hint)
            steps++
            assertTrue(steps <= maximumSteps, "Hints did not reach a win within $maximumSteps moves")
        }
        assertTrue(FreeCellEngine.isWon(puzzle, state))
        assertFalse(FreeCellEngine.isLost(puzzle, state))
    }
}
