package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.Pack

/** Seeded solo score attack; [targetScore] is the level's win threshold. */
data class YatzyPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val seed: Long,
    val targetScore: Int,
)
