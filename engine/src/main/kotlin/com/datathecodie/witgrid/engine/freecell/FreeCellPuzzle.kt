package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack

/**
 * Deal specification for FreeCell, defined by a 64-bit seed and pack difficulty.
 */
data class FreeCellPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val seed: Long,
    val size: Int = FreeCellRules.TOTAL_CARDS,
) {
    init {
        require(size == FreeCellRules.TOTAL_CARDS) {
            "Expected FreeCell size ${FreeCellRules.TOTAL_CARDS}, got $size"
        }
    }
}
