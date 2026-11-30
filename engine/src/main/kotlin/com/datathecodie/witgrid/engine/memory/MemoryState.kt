package com.datathecodie.witgrid.engine.memory

/** Immutable in-progress deal. Face-up mismatch cards remain visible until the next flip. */
data class MemoryState(
    val puzzle: MemoryPuzzle,
    val faceUp: List<Boolean>,
    val matched: List<Boolean>,
    val flipCount: Int,
    val extraFlips: Int = 0,
)
