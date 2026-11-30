package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Generates deterministic Nuts & Bolts deals by reverse-shuffling from solved full bolts.
 *
 * Each colour starts as one full bolt of [PackConfig.capacity] nuts so a win requires sorting
 * every colour into its own bolt rather than leaving partial same-colour stacks.
 */
object NutsBoltsGenerator {
    private const val MAX_ATTEMPTS = 2000

    data class PackConfig(
        val boltCount: Int,
        val colorCount: Int,
        val emptyBoltCount: Int,
        val capacity: Int,
        val difficulty: String,
        val minShuffleSteps: Int,
        val maxShuffleSteps: Int,
    )

    /**
     * Inclusive shortest-win band for a pack. Adjacent bands do not overlap.
     * [SolutionLengthBand.measured] stays false until the edges are measured; until then a
     * winnable deal is accepted and these numbers are not treated as measurements.
     */
    data class SolutionLengthBand(
        val minLength: Int,
        val maxLength: Int,
        val measured: Boolean,
    )

    fun solutionLengthBand(pack: Pack): SolutionLengthBand = when (pack) {
        Pack.EASY -> SolutionLengthBand(minLength = 1, maxLength = 8, measured = false)
        Pack.MEDIUM -> SolutionLengthBand(minLength = 9, maxLength = 16, measured = false)
        Pack.HARD -> SolutionLengthBand(minLength = 17, maxLength = 28, measured = false)
        Pack.EXPERT -> SolutionLengthBand(minLength = 29, maxLength = 44, measured = false)
    }

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(
            boltCount = 4,
            colorCount = 3,
            emptyBoltCount = 1,
            capacity = NutsBoltsRules.capacityFor(Pack.EASY),
            difficulty = "d1",
            minShuffleSteps = 10,
            maxShuffleSteps = 25,
        )
        Pack.MEDIUM -> PackConfig(
            boltCount = 6,
            colorCount = 4,
            emptyBoltCount = 2,
            capacity = NutsBoltsRules.capacityFor(Pack.MEDIUM),
            difficulty = "d2",
            minShuffleSteps = 15,
            maxShuffleSteps = 35,
        )
        Pack.HARD -> PackConfig(
            boltCount = 8,
            colorCount = 6,
            emptyBoltCount = 2,
            capacity = NutsBoltsRules.capacityFor(Pack.HARD),
            difficulty = "d3",
            minShuffleSteps = 20,
            maxShuffleSteps = 45,
        )
        Pack.EXPERT -> PackConfig(
            boltCount = 10,
            colorCount = 8,
            emptyBoltCount = 2,
            capacity = NutsBoltsRules.capacityFor(Pack.EXPERT),
            difficulty = "d4",
            minShuffleSteps = 25,
            maxShuffleSteps = 55,
        )
    }

    fun generate(rng: SplitMix64, pack: Pack): NutsBoltsPuzzle {
        val config = configFor(pack)

        repeat(MAX_ATTEMPTS) {
            val candidateBolts = tryGenerateBolts(rng, config)
            if (candidateBolts != null && acceptsDeal(pack, candidateBolts, config.capacity)) {
                val hex = rng.nextLong().toULong().toString(16).padStart(16, '0')
                val id = "NB-${pack.name}-$hex"
                return NutsBoltsPuzzle(
                    bankId = id,
                    pack = pack,
                    difficulty = config.difficulty,
                    initialBolts = candidateBolts,
                )
            }
        }

        throw IllegalStateException("Failed to generate a valid Nuts & Bolts puzzle for pack $pack")
    }

    /**
     * Keeps a winnable deal while the pack band is still to be measured.
     * Once the band is measured, only a finished shortest win inside that band is kept.
     */
    internal fun acceptsDeal(pack: Pack, bolts: List<List<Int>>, capacity: Int): Boolean {
        val band = solutionLengthBand(pack)
        if (!band.measured) {
            return NutsBoltsSolver.isWinnable(bolts, capacity)
        }
        return when (val result = NutsBoltsSolver.solveShortest(bolts, capacity)) {
            is NutsBoltsSolver.SolveResult.Solved ->
                result.actions.size in band.minLength..band.maxLength
            is NutsBoltsSolver.SolveResult.Unsolvable -> false
            is NutsBoltsSolver.SolveResult.LimitReached -> false
        }
    }

    internal fun tryGenerateBolts(rng: SplitMix64, config: PackConfig): List<List<Int>>? {
        val bolts = ArrayList<MutableList<Int>>(config.boltCount)
        for (color in 1..config.colorCount) {
            bolts.add(MutableList(config.capacity) { color })
        }
        repeat(config.emptyBoltCount) {
            bolts.add(mutableListOf())
        }

        val maxSteps = config.maxShuffleSteps + 30
        var lastFrom = -1
        var lastTo = -1

        for (step in 1..maxSteps) {
            val legalMoves = legalReverseMoves(bolts, config.capacity)
            if (legalMoves.isEmpty()) break

            val filtered = legalMoves.filterNot { it.from == lastTo && it.to == lastFrom }
            val candidateMoves = if (filtered.isNotEmpty()) filtered else legalMoves

            val currentEmpty = bolts.count { it.isEmpty() }
            val chosenMove = if (step >= config.minShuffleSteps && currentEmpty < config.emptyBoltCount) {
                // Bias towards moves that empty a bolt so we reach the target empty count cleanly.
                val emptyingMoves = candidateMoves.filter { it.units == bolts[it.from].size }
                if (emptyingMoves.isNotEmpty()) {
                    emptyingMoves[rng.nextInt(emptyingMoves.size)]
                } else {
                    candidateMoves[rng.nextInt(candidateMoves.size)]
                }
            } else if (step >= config.minShuffleSteps && currentEmpty > config.emptyBoltCount) {
                // Bias towards moves that place nuts into an empty bolt when too many bolts are empty.
                val fillingMoves = candidateMoves.filter { bolts[it.to].isEmpty() }
                if (fillingMoves.isNotEmpty()) {
                    fillingMoves[rng.nextInt(fillingMoves.size)]
                } else {
                    candidateMoves[rng.nextInt(candidateMoves.size)]
                }
            } else {
                candidateMoves[rng.nextInt(candidateMoves.size)]
            }

            applyReverseMove(bolts, chosenMove)
            lastFrom = chosenMove.from
            lastTo = chosenMove.to

            if (step >= config.minShuffleSteps) {
                val emptyCount = bolts.count { it.isEmpty() }
                if (emptyCount == config.emptyBoltCount) {
                    val allFullOrEmpty = bolts.all { it.isEmpty() || it.size == config.capacity }
                    val noneSorted = bolts.none {
                        it.isNotEmpty() && NutsBoltsRules.isBoltSorted(it, config.capacity)
                    }
                    if (allFullOrEmpty && noneSorted) {
                        return bolts.map { it.toList() }
                    }
                }
            }
        }

        return null
    }

    internal data class ReverseMove(val from: Int, val to: Int, val units: Int)

    internal fun legalReverseMoves(bolts: List<List<Int>>, capacity: Int): List<ReverseMove> {
        val moves = ArrayList<ReverseMove>()
        for (source in bolts.indices) {
            val sourceBolt = bolts[source]
            if (sourceBolt.isEmpty()) continue
            val maximumUnits = NutsBoltsRules.topRunLength(sourceBolt)
            for (destination in bolts.indices) {
                if (source == destination) continue
                val destinationSpace = NutsBoltsRules.freeSpace(bolts[destination], capacity)
                if (destinationSpace == 0) continue
                val limit = minOf(maximumUnits, destinationSpace)
                for (units in 1..limit) {
                    val candidate = bolts.map { it.toMutableList() }
                    val colour = sourceBolt.last()
                    repeat(units) {
                        candidate[source].removeAt(candidate[source].lastIndex)
                        candidate[destination].add(colour)
                    }
                    val candidateBolts = candidate.map { it.toList() }
                    if (NutsBoltsRules.isMoveLegal(candidateBolts, from = destination, to = source, capacity)) {
                        val moved = NutsBoltsRules.applyMove(candidateBolts, from = destination, to = source, capacity)
                        if (moved == bolts) {
                            moves.add(ReverseMove(from = source, to = destination, units = units))
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun applyReverseMove(bolts: ArrayList<MutableList<Int>>, move: ReverseMove) {
        val colour = bolts[move.from].last()
        repeat(move.units) {
            bolts[move.from].removeAt(bolts[move.from].lastIndex)
            bolts[move.to].add(colour)
        }
    }
}
