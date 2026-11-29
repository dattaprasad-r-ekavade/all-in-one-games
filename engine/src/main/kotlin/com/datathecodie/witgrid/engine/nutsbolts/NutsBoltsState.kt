package com.datathecodie.witgrid.engine.nutsbolts

/** In-progress play; bolts may grow after Continue adds empty capacity. */
data class NutsBoltsState(
    val puzzle: NutsBoltsPuzzle,
    /** Current stacks bottom-first; length is at least the deal bolt count. */
    val bolts: List<List<Int>>,
    /** Becomes true after the first legal move; drives stuck detection on a fresh deal. */
    val moveCount: Int,
)
