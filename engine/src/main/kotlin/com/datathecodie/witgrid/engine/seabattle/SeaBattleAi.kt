package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Deterministic hunt-and-target shot selection using counts of compatible ship placements. */
object SeaBattleAi {
    /** Returns an untried cell, weighting placements that can explain a previous hit. */
    fun chooseShot(shots: Set<Int>, hits: Set<Int>, strength: Pack, seed: Long): Int? {
        require(shots.all { it in 0 until SeaBattleState.BOARD_CELLS })
        require(hits.all(shots::contains))
        val unfired = (0 until SeaBattleState.BOARD_CELLS).filterNot(shots::contains)
        if (unfired.isEmpty()) return null

        val rng = SplitMix64(seed)
        if (rng.nextInt(100) < randomShotPercent(strength)) {
            return unfired[rng.nextInt(unfired.size)]
        }

        val scores = IntArray(SeaBattleState.BOARD_CELLS)
        val targetScores = IntArray(SeaBattleState.BOARD_CELLS)
        val misses = shots - hits
        for (length in SeaBattleState.SHIP_LENGTHS) {
            for (placement in placementsOf(length)) {
                if (placement.any(misses::contains)) continue
                val targetsHit = placement.any(hits::contains)
                for (cell in placement) {
                    if (cell !in shots) {
                        scores[cell]++
                        if (targetsHit) targetScores[cell]++
                    }
                }
            }
        }
        val activeHits = hits.sorted().filter { hit ->
            orthogonalNeighbours(hit).any { neighbour -> neighbour !in shots }
        }
        val targetCells = activeHits
            .flatMap(::orthogonalNeighbours)
            .filterNot(shots::contains)
            .distinct()
            .sorted()
        val candidateCells = if (targetCells.isNotEmpty()) targetCells else unfired
        val candidates = candidateCells.map { cell ->
            val row = cell / SeaBattleState.BOARD_SIZE
            val column = cell % SeaBattleState.BOARD_SIZE
            val centerPreference = 10 - kotlin.math.abs(row * 2 - 9) - kotlin.math.abs(column * 2 - 9)
            val probability = scores[cell] + targetScores[cell] * TARGET_WEIGHT
            val linePriority = if (inLineWithTwoHits(cell, activeHits)) 1 else 0
            ScoredCell(cell, probability * SCORE_SCALE + centerPreference, linePriority)
        }
        val best = candidates.maxWithOrNull(compareBy<ScoredCell> { it.linePriority }.thenBy { it.score })
            ?: return null
        val bestCells = candidates
            .filter { it.linePriority == best.linePriority && it.score == best.score }
            .map(ScoredCell::cell)
        return bestCells[rng.nextInt(bestCells.size)]
    }

    private fun randomShotPercent(strength: Pack): Int = when (strength) {
        Pack.EASY -> 90
        Pack.MEDIUM -> 60
        Pack.HARD -> 35
        Pack.EXPERT -> 0
    }

    private fun orthogonalNeighbours(cell: Int): List<Int> {
        val row = cell / SeaBattleState.BOARD_SIZE
        val column = cell % SeaBattleState.BOARD_SIZE
        return buildList {
            if (row > 0) add(cell - SeaBattleState.BOARD_SIZE)
            if (row < SeaBattleState.BOARD_SIZE - 1) add(cell + SeaBattleState.BOARD_SIZE)
            if (column > 0) add(cell - 1)
            if (column < SeaBattleState.BOARD_SIZE - 1) add(cell + 1)
        }
    }

    private fun inLineWithTwoHits(cell: Int, hits: List<Int>): Boolean {
        val row = cell / SeaBattleState.BOARD_SIZE
        val column = cell % SeaBattleState.BOARD_SIZE
        val rowHits = hits.count { it / SeaBattleState.BOARD_SIZE == row }
        val columnHits = hits.count { it % SeaBattleState.BOARD_SIZE == column }
        return rowHits >= 2 || columnHits >= 2
    }

    private fun placementsOf(length: Int): List<Set<Int>> {
        val placements = mutableListOf<Set<Int>>()
        for (row in 0 until SeaBattleState.BOARD_SIZE) {
            for (column in 0 until SeaBattleState.BOARD_SIZE) {
                if (column + length <= SeaBattleState.BOARD_SIZE) {
                    placements += (0 until length).mapTo(mutableSetOf()) { offset ->
                        row * SeaBattleState.BOARD_SIZE + column + offset
                    }
                }
                if (row + length <= SeaBattleState.BOARD_SIZE) {
                    placements += (0 until length).mapTo(mutableSetOf()) { offset ->
                        (row + offset) * SeaBattleState.BOARD_SIZE + column
                    }
                }
            }
        }
        return placements
    }

    private data class ScoredCell(val cell: Int, val score: Int, val linePriority: Int)

    private const val SCORE_SCALE = 100
    private const val TARGET_WEIGHT = 4
}
