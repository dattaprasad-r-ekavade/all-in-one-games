package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.selectScoredAction
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Deterministic hunt-and-target shot selection using counts of compatible ship placements. */
object SeaBattleAi {
    /** Returns an untried cell, weighting placements that can explain a previous hit. */
    fun chooseShot(shots: Set<Int>, hits: Set<Int>, strength: Pack, seed: Long): Int? {
        require(shots.all { it in 0 until SeaBattleState.BOARD_CELLS })
        require(hits.all(shots::contains))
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
        val candidates = (0 until SeaBattleState.BOARD_CELLS)
            .filter { it !in shots }
            .map { cell ->
                val row = cell / SeaBattleState.BOARD_SIZE
                val column = cell % SeaBattleState.BOARD_SIZE
                val centerPreference = 10 - kotlin.math.abs(row * 2 - 9) - kotlin.math.abs(column * 2 - 9)
                val probability = scores[cell] + targetScores[cell] * TARGET_WEIGHT
                ScoredCell(cell, probability * SCORE_SCALE + centerPreference)
            }
        return selectScoredAction(
            candidates = candidates,
            scores = compareBy(ScoredCell::score),
            strength = AiStrength.forPack(strength),
            rng = SplitMix64(seed),
        )?.cell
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

    private data class ScoredCell(val cell: Int, val score: Int)

    private const val SCORE_SCALE = 100
    private const val TARGET_WEIGHT = 4
}
