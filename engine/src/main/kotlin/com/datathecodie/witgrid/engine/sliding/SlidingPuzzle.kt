package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack

/** Fixed numbered-tile deal and bank metadata. Zero is the empty cell. */
data class SlidingPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val size: Int,
    val initialTiles: List<Int>,
)
