package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack

/**
 * Deal specification for Spider Solitaire, defined by a 64-bit seed and pack difficulty.
 */
data class SpiderPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val seed: Long,
    val size: Int = SpiderDeal.DECK_SIZE,
) {
    init {
        require(size == SpiderDeal.DECK_SIZE) {
            "Expected Spider size ${SpiderDeal.DECK_SIZE}, got $size"
        }
    }
}
