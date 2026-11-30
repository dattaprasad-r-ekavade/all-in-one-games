package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds deterministic deals and keeps only candidates with a solver-found winning line. */
internal object FreeCellGenerator {
    private const val MAX_ATTEMPTS = 200

    internal data class GeneratedDeal(
        val puzzle: FreeCellPuzzle,
        val solution: FreeCellSolver.SolveResult,
    )

    private data class PackRange(
        val minimumMoves: Int,
        val maximumMoves: Int,
        val minimumFewestEmptyFreeCells: Int? = null,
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
        throw IllegalStateException(
            "Failed to generate a winnable FreeCell deal for pack $pack after $MAX_ATTEMPTS attempts",
        )
    }

    /**
     * The deterministic priority solver is intended to return lines around 80-130 moves. Easy,
     * Medium, and Hard split that expected range at 104 and 119 moves. Easy leaves one free cell
     * available throughout; Medium uses two or three together; Hard uses at least one with the
     * longest move band; Expert may need three or four. These resource thresholds keep each pack
     * distinct by both solution length and free-cell pressure.
     */
    private fun rangeFor(pack: Pack): PackRange = when (pack) {
        Pack.EASY -> PackRange(
            minimumMoves = 0,
            maximumMoves = 104,
            minimumFewestEmptyFreeCells = 1,
        )
        Pack.MEDIUM -> PackRange(
            minimumMoves = 105,
            maximumMoves = 119,
            minimumFewestEmptyFreeCells = 1,
            maximumFewestEmptyFreeCells = 2,
        )
        Pack.HARD -> PackRange(
            minimumMoves = 120,
            maximumMoves = Int.MAX_VALUE,
            maximumFewestEmptyFreeCells = 3,
        )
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
            (range.minimumFewestEmptyFreeCells == null ||
                solution.fewestEmptyFreeCells >= range.minimumFewestEmptyFreeCells) &&
            (range.maximumFewestEmptyFreeCells == null ||
                solution.fewestEmptyFreeCells <= range.maximumFewestEmptyFreeCells)
}
