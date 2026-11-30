package com.datathecodie.witgrid.engine.sliding

/** Current board and number of legal tile slides made in this level. */
data class SlidingState(
    val puzzle: SlidingPuzzle,
    val tiles: List<Int>,
    val moveCount: Int,
)
