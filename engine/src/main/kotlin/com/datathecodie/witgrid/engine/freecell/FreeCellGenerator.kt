package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Builds deterministic deals and keeps only candidates with a solver-found winning line.
 *
 * Measured on 30 Nov 2026 over 60 `SplitMix64(1)` deals: the solver wins all 60. Winning lines
 * have 71 to 100 moves (median 86). The fewest empty free cells are 0 for 42 deals, 1 for 12 and
 * 2 for 6. The packs do not overlap:
 * - [Pack.EASY]: always a spare free cell, at most 91 moves (15 of 60).
 * - [Pack.MEDIUM]: a spare free cell with a longer line, or no spare cell and at most 83 moves (19 of 60).
 * - [Pack.HARD]: no spare free cell, 84 to 88 moves (17 of 60).
 * - [Pack.EXPERT]: no spare free cell, at least 89 moves (9 of 60).
 */
object FreeCellGenerator {
    private const val MAX_ATTEMPTS = 200
    private const val EASY_MAXIMUM_MOVES = 91
    private const val MEDIUM_MAXIMUM_MOVES = 83
    private const val HARD_MAXIMUM_MOVES = 88

    internal data class GeneratedDeal(
        val puzzle: FreeCellPuzzle,
        val solution: FreeCellSolver.SolveResult,
    )

    fun generate(rng: SplitMix64, pack: Pack): FreeCellPuzzle =
        generateVerified(rng, pack).puzzle

    internal fun generateVerified(rng: SplitMix64, pack: Pack): GeneratedDeal {
        repeat(MAX_ATTEMPTS) {
            val seed = rng.nextLong()
            val candidate = FreeCellPuzzle(
                bankId = "FC-${pack.name}-pending",
                pack = pack,
                difficulty = difficultyFor(pack),
                seed = seed,
                size = FreeCellCodec.DECK_SIZE,
            )
            val initialState = FreeCellDeal.deal(candidate)
            val solution = FreeCellSolver.solveForGeneration(initialState) ?: return@repeat
            if (!matchesPack(pack, solution.moves.size, solution.fewestEmptyFreeCells)) return@repeat

            val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
            return GeneratedDeal(
                puzzle = candidate.copy(bankId = "FC-${pack.name}-$idSuffix"),
                solution = solution,
            )
        }
        throw IllegalStateException(
            "Failed to generate a winnable FreeCell deal for pack $pack after $MAX_ATTEMPTS attempts",
        )
    }

    /** True when the generation solver wins the deal and its line has the pack's length and spare cells. */
    fun isInPack(puzzle: FreeCellPuzzle): Boolean {
        val solution = FreeCellSolver.solveForGeneration(FreeCellDeal.deal(puzzle)) ?: return false
        return matchesPack(puzzle.pack, solution.moves.size, solution.fewestEmptyFreeCells)
    }

    internal fun matchesPack(pack: Pack, moveCount: Int, fewestEmptyFreeCells: Int): Boolean =
        if (fewestEmptyFreeCells > 0) {
            pack == if (moveCount <= EASY_MAXIMUM_MOVES) Pack.EASY else Pack.MEDIUM
        } else {
            pack == when {
                moveCount <= MEDIUM_MAXIMUM_MOVES -> Pack.MEDIUM
                moveCount <= HARD_MAXIMUM_MOVES -> Pack.HARD
                else -> Pack.EXPERT
            }
        }

    fun difficultyFor(pack: Pack): String = when (pack) {
        Pack.EASY -> "d1"
        Pack.MEDIUM -> "d2"
        Pack.HARD -> "d3"
        Pack.EXPERT -> "d4"
    }
}
