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
     * Shortest-win lengths for each pack. Measured on 1 Dec 2026 over 80 winnable seed-1 deals per
     * pack (40 for Expert): Easy 4 to 9, Medium 6 to 12, Hard 11 to 18, Expert 17 to 24. The bands
     * do not overlap and accept 74 %, 86 %, 91 % and 100 % of these deals.
     */
    fun solutionLengths(pack: Pack): IntRange = when (pack) {
        Pack.EASY -> 4..7
        Pack.MEDIUM -> 8..11
        Pack.HARD -> 12..16
        Pack.EXPERT -> 17..26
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

    /** True when the deal has the pack's bolts and its shortest win is in the pack's band. */
    fun isInPack(puzzle: NutsBoltsPuzzle): Boolean {
        val config = configFor(puzzle.pack)
        return puzzle.initialBolts.size == config.boltCount &&
            puzzle.initialBolts.flatten().distinct().size == config.colorCount &&
            acceptsDeal(puzzle.pack, puzzle.initialBolts, config.capacity)
    }

    internal fun acceptsDeal(pack: Pack, bolts: List<List<Int>>, capacity: Int): Boolean =
        NutsBoltsSolver.solve(bolts, capacity)?.let { it.size in solutionLengths(pack) } ?: false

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
