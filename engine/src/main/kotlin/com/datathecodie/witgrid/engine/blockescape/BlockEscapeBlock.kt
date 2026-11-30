package com.datathecodie.witgrid.engine.blockescape

enum class BlockOrientation {
    HORIZONTAL,
    VERTICAL,
}

/** A block occupies [length] consecutive cells from its top-left position. */
data class BlockEscapeBlock(
    val id: Int,
    val row: Int,
    val column: Int,
    val length: Int,
    val orientation: BlockOrientation,
    val isKey: Boolean = false,
)
