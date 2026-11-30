package com.datathecodie.witgrid.engine.chainburst

/** Complete immutable position; player IDs are 1 for the human and 2 for the computer. */
data class ChainBurstState(
    val match: ChainBurstMatch,
    val owners: List<Int>,
    val orbs: List<Int>,
    val turnPlayerId: Int,
    val moveCount: Int,
)
