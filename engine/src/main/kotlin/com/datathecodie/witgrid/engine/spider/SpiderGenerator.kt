package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Generates deterministic Spider deals from a known winning line. */
object SpiderGenerator {
    private const val SOLVER_VERIFICATION_BUDGET = 2_000

    data class PackConfig(val difficulty: String)

    /** Difficulty metadata for the four stable pack ids. */
    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig("d1")
        Pack.MEDIUM -> PackConfig("d2")
        Pack.HARD -> PackConfig("d3")
        Pack.EXPERT -> PackConfig("d4")
    }

    /** Builds a legal starting position backwards from a completed game. */
    fun generate(rng: SplitMix64, pack: Pack): SpiderPuzzle {
        val seed = rng.nextLong()
        val suffix = seed.toULong().toString(16).padStart(16, '0')
        val puzzle = SpiderPuzzle(
            bankId = "SP-${pack.name}-$suffix",
            pack = pack,
            difficulty = configFor(pack).difficulty,
            seed = seed,
        )
        val constructed = SpiderReverseDealBuilder.construct(puzzle)
        val verdict = SpiderSolver.solveVerdict(constructed.state, SOLVER_VERIFICATION_BUDGET)
        if (verdict is SpiderSolver.SolveVerdict.Win) {
            SpiderSolver.rememberKnownWinningLine(constructed.state, verdict.result.moves)
        } else {
            SpiderSolver.rememberKnownWinningLine(constructed.state, constructed.winningMoves)
        }
        return puzzle
    }
}
