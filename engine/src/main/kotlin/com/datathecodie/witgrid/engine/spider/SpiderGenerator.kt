package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Keeps deterministic shuffled deals that the solver can win. */
object SpiderGenerator {
    private const val MAX_ATTEMPTS = 500

    data class PackConfig(val difficulty: String)

    /** Difficulty metadata for the four stable pack ids. */
    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig("d1")
        Pack.MEDIUM -> PackConfig("d2")
        Pack.HARD -> PackConfig("d3")
        Pack.EXPERT -> PackConfig("d4")
    }

    fun generate(rng: SplitMix64, pack: Pack): SpiderPuzzle =
        generate(rng, pack, onCandidate = {})

    internal fun generate(rng: SplitMix64, pack: Pack, onCandidate: () -> Unit): SpiderPuzzle {
        val difficulty = configFor(pack).difficulty
        repeat(MAX_ATTEMPTS) {
            val seed = rng.nextLong()
            val suffix = seed.toULong().toString(16).padStart(16, '0')
            val puzzle = SpiderPuzzle(
                bankId = "SP-${pack.name}-$suffix",
                pack = pack,
                difficulty = difficulty,
                seed = seed,
            )
            onCandidate()
            if (SpiderSolver.solveVerdict(SpiderDeal.deal(puzzle)) is SpiderSolver.SolveVerdict.Win) {
                return puzzle
            }
        }
        error("Failed to find a winnable Spider deal for $pack after $MAX_ATTEMPTS seeds")
    }
}
