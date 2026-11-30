package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds deterministic deals and keeps only candidates with a solver-found winning line. */
internal object FreeCellGenerator {
    private const val MAX_ATTEMPTS = 10_000

    internal data class GeneratedDeal(
        val puzzle: FreeCellPuzzle,
        val solution: FreeCellSolver.SolveResult,
    )

    private data class PackRange(
        val minimumMoves: Int,
        val maximumMoves: Int,
        val maximumFewestEmptyFreeCells: Int? = null,
    )

    fun generate(rng: SplitMix64, pack: Pack): FreeCellPuzzle =
        generateVerified(rng, pack).puzzle

    internal fun generateVerified(rng: SplitMix64, pack: Pack): GeneratedDeal {
        val range = rangeFor(pack)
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
            if (!matchesRange(range, solution)) return@repeat

            val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
            return GeneratedDeal(
                puzzle = candidate.copy(bankId = "FC-${pack.name}-$idSuffix"),
                solution = solution,
            )
        }
        throw IllegalStateException("Failed to generate a winnable FreeCell deal for pack $pack")
    }

    private fun rangeFor(pack: Pack): PackRange = when (pack) {
        Pack.EASY -> PackRange(minimumMoves = 0, maximumMoves = 95)
        Pack.MEDIUM -> PackRange(minimumMoves = 96, maximumMoves = 120)
        Pack.HARD -> PackRange(minimumMoves = 121, maximumMoves = Int.MAX_VALUE)
        Pack.EXPERT -> PackRange(
            minimumMoves = 0,
            maximumMoves = Int.MAX_VALUE,
            maximumFewestEmptyFreeCells = 1,
        )
    }

    private fun difficultyFor(pack: Pack): String = when (pack) {
        Pack.EASY -> "d1"
        Pack.MEDIUM -> "d2"
        Pack.HARD -> "d3"
        Pack.EXPERT -> "d4"
    }

    private fun matchesRange(range: PackRange, solution: FreeCellSolver.SolveResult): Boolean =
        solution.moves.size in range.minimumMoves..range.maximumMoves &&
            (range.maximumFewestEmptyFreeCells == null ||
                solution.fewestEmptyFreeCells <= range.maximumFewestEmptyFreeCells)
}
