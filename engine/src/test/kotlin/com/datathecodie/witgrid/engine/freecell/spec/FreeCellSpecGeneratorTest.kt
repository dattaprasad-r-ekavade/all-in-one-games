package com.datathecodie.witgrid.engine.freecell.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.freecell.FreeCellDeal
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Generator and hint checks for FreeCell (plan 17.3: seed deal, solver must win).
 */
class FreeCellSpecGeneratorTest {
    @Test
    fun seedOneGivesTenReplayedDealsInEveryPack() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) { index ->
                val generated = FreeCellGenerator.generateVerified(rng, pack)
                val puzzle = generated.puzzle
                assertEquals(pack, puzzle.pack, "pack $pack level ${index + 1}")
                var state = FreeCellEngine.initialState(puzzle)
                for (move in generated.solution.moves) {
                    state = FreeCellEngine.applyAction(state, move)
                }
                assertTrue(
                    FreeCellEngine.isWon(puzzle, state),
                    "pack $pack level ${index + 1} must replay to a win",
                )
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
        val maximumSteps = 250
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
