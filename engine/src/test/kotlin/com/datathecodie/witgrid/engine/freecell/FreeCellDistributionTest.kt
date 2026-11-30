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
}
