package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack

/** A seeded Number Merge deal and its bank metadata. */
data class NumberMergePuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val seed: Long,
)
