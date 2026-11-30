package com.datathecodie.witgrid.engine.numbermerge

/** Current board and deterministic spawn position for one deal. */
data class NumberMergeState(
    val puzzle: NumberMergePuzzle,
    /** Rows from top to bottom; zero marks an empty cell. */
    val tiles: List<List<Int>>,
    val moveCount: Int,
    /** Number of raw SplitMix64 values consumed for tile spawns. */
    val randomDrawCount: Int,
)
