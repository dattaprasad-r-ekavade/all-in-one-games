package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Generates deterministic Spider deals only after the bounded solver finds a winning line. */
object SpiderGenerator {
    private const val MAX_ATTEMPTS = 400
    private const val SOLVER_NODE_BUDGET = 40_000

    data class PackConfig(val difficulty: String)

    /** Difficulty metadata for the four stable pack ids. */
    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig("d1")
        Pack.MEDIUM -> PackConfig("d2")
        Pack.HARD -> PackConfig("d3")
        Pack.EXPERT -> PackConfig("d4")
    }

    /** Consumes seeded deals until it finds one the Spider solver can win. */
    fun generate(rng: SplitMix64, pack: Pack): SpiderPuzzle {
        val config = configFor(pack)
        repeat(MAX_ATTEMPTS) {
            val seed = rng.nextLong()
            val candidate = SpiderPuzzle(
                bankId = "SP-${pack.name}-pending",
                pack = pack,
                difficulty = config.difficulty,
                seed = seed,
            )
            val state = SpiderDeal.deal(candidate)
            val verdict = SpiderSolver.solveVerdict(state, SOLVER_NODE_BUDGET)
            if (verdict is SpiderSolver.SolveVerdict.Win) {
                val suffix = seed.toULong().toString(16).padStart(16, '0')
                return candidate.copy(bankId = "SP-${pack.name}-$suffix")
            }
        }
        throw IllegalStateException("Failed to generate a solver-winnable Spider deal for pack $pack")
    }
}
