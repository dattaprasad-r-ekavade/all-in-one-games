package com.datathecodie.witgrid.games.numbermerge

import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState

/** A tile's source and destination, expressed as zero-based row and column pairs. */
internal data class NumberMergeTileMove(
    val value: Int,
    val from: Pair<Int, Int>,
    val to: Pair<Int, Int>,
)

/** A merge animation at its resulting cell. */
internal data class NumberMergeMerge(val value: Int, val cell: Pair<Int, Int>)

/** Visual changes between two engine snapshots. */
internal data class NumberMergeMotionPlan(
    val moves: List<NumberMergeTileMove>,
    val merges: List<NumberMergeMerge>,
    val spawnCell: Pair<Int, Int>?,
) {
    val hasMovement: Boolean get() = moves.any { it.from != it.to }
}

/** Matches unchanged tiles first, then identifies doubled values from the two incoming tiles. */
internal fun numberMergeMotionPlan(
    oldState: NumberMergeState,
    newState: NumberMergeState,
): NumberMergeMotionPlan {
    val oldCells = oldState.tiles.flatMapIndexed { row, values ->
        values.mapIndexedNotNull { column, value ->
            if (value > 0) NumberMergeTileMove(value, row to column, row to column) else null
        }
    }.toMutableList()
    val newCells = newState.tiles.flatMapIndexed { row, values ->
        values.mapIndexedNotNull { column, value ->
            if (value > 0) Triple(value, row, column) else null
        }
    }
    val moves = mutableListOf<NumberMergeTileMove>()
    val merges = mutableListOf<NumberMergeMerge>()
    val unmatchedNew = newCells.toMutableList()

    // A merge of two v tiles removes v tiles from the board. With no fewer v tiles after the move,
    // a 2v tile is a spawn or a slide, not a merge; this budget keeps a spawn from posing as a merge.
    val oldCounts = oldCells.groupingBy { it.value }.eachCount()
    val newCounts = newCells.groupingBy { it.first }.eachCount()
    val mergeBudget = oldCounts.mapValues { (value, oldCount) ->
        ((oldCount - newCounts.getOrDefault(value, 0) + 1) / 2).coerceAtLeast(0)
    }.toMutableMap()

    // Reserve doubled results first so a same-valued spawn cannot be mistaken for a slide.
    for (target in unmatchedNew.toList()) {
        val sourceValue = target.first / 2
        if (target.first % 2 != 0 || mergeBudget.getOrDefault(sourceValue, 0) == 0) continue
        val sources = oldCells.filter { it.value * 2 == target.first }
            .sortedWith(compareBy({ kotlin.math.abs(it.from.first - target.second) + kotlin.math.abs(it.from.second - target.third) }, { it.from.first }, { it.from.second }))
            .take(2)
        if (sources.size == 2) {
            sources.forEach { source ->
                moves += source.copy(to = target.second to target.third)
                oldCells.remove(source)
            }
            merges += NumberMergeMerge(target.first, target.second to target.third)
            mergeBudget[sourceValue] = mergeBudget.getValue(sourceValue) - 1
            unmatchedNew.remove(target)
        }
    }

    // Equal values are paired by nearest distance, preserving the identity of sliding tiles.
    for (old in oldCells.sortedWith(compareBy({ it.value }, { it.from.first }, { it.from.second }))) {
        val match = unmatchedNew.withIndex()
            .filter { it.value.first == old.value }
            .minWithOrNull(compareBy<IndexedValue<Triple<Int, Int, Int>>>(
                { kotlin.math.abs(it.value.second - old.from.first) + kotlin.math.abs(it.value.third - old.from.second) },
                { it.value.second },
                { it.value.third },
            )) ?: continue
        moves += old.copy(to = match.value.second to match.value.third)
        unmatchedNew.removeAt(match.index)
        oldCells.remove(old)
    }

    // A value with no incoming source is the deterministic spawn.
    val spawn = unmatchedNew.firstOrNull()?.let { it.second to it.third }
    return NumberMergeMotionPlan(moves, merges, spawn)
}
