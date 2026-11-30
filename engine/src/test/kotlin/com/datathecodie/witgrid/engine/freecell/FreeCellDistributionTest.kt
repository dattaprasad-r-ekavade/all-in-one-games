package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellDistributionTest {
    @Test
    fun sixtySeededDealsSolveAtLeastSeventyPercentAndReportDistribution() {
        val dealCount = 60
        val rng = SplitMix64(1L)
        var solvedCount = 0
        val acceptedByPack = IntArray(Pack.entries.size)

        for (index in 1..dealCount) {
            val puzzle = FreeCellPuzzle(
                bankId = "fc-dist-$index",
                pack = Pack.MEDIUM,
                difficulty = "d2",
                seed = rng.nextLong(),
            )
            val initial = FreeCellDeal.deal(puzzle)
            val result = FreeCellSolver.solveForGeneration(initial)
            if (result != null) {
                solvedCount++
                for (pack in Pack.entries) {
                    if (FreeCellGenerator.matchesPack(pack, result.moves.size, result.fewestEmptyFreeCells)) {
                        acceptedByPack[pack.ordinal]++
                    }
                }
                var state = initial
                for (move in result.moves) {
                    state = FreeCellRules.applyAction(state, move)
                }
                assertTrue(FreeCellRules.isWon(state), "Solved line for deal $index must win")
                println("fc ${result.moves.size} ${result.fewestEmptyFreeCells} ${result.exploredNodes}")
            } else {
                println("fc unsolved")
            }
        }

        val requiredSolved = (dealCount * 70) / 100
        assertTrue(
            solvedCount >= requiredSolved,
            "Expected at least 70% ($requiredSolved/$dealCount) solved deals, got $solvedCount/$dealCount",
        )
        for (pack in Pack.entries) {
            assertTrue(acceptedByPack[pack.ordinal] * 10 >= dealCount, "$pack accepts fewer than 1 deal in 10")
        }
    }

    @Test
    fun solverWinsAgainFromDecodedMidGameStatesWithoutCachedHints() {
        val rng = SplitMix64(2L)
        repeat(10) { index ->
            val puzzle = FreeCellPuzzle("fc-resume-$index", Pack.HARD, "d3", rng.nextLong())
            var state = FreeCellDeal.deal(puzzle)
            val line = requireNotNull(FreeCellSolver.solveForGeneration(state)) { "Deal $index must be solved" }
            for ((step, move) in line.moves.withIndex()) {
                if (step % 8 == 0) {
                    // Generation solving never reads the hint cache, like a first hint after a restart.
                    var resumed = FreeCellEngine.decodeState(FreeCellEngine.encodeState(state))
                    val rest = FreeCellSolver.solveForGeneration(resumed)
                    assertTrue(rest != null, "Deal $index is not solved again after $step moves")
                    requireNotNull(rest).moves.forEach { resumed = FreeCellRules.applyAction(resumed, it) }
                    assertTrue(FreeCellRules.isWon(resumed))
                }
                state = FreeCellRules.applyAction(state, move)
            }
        }
    }
}
