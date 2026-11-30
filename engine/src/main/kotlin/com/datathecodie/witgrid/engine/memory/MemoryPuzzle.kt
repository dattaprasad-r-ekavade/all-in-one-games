package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.Pack

/** Seeded Memory Pairs deal and its bank metadata. */
data class MemoryPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val width: Int,
    val height: Int,
    val seed: Long,
    /** Maximum number of individual card flips, or null when the deal has no limit. */
    val flipLimit: Int? = null,
) {
    val cellCount: Int get() = width * height
    val pairCount: Int get() = cellCount / 2

    init {
        require(bankId.isNotBlank() && bankId.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid bankId: $bankId"
        }
        require(difficulty.isNotBlank() && difficulty.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid difficulty: $difficulty"
        }
        require(width in 4..6 && height in 4..6 && cellCount % 2 == 0) {
            "Memory board dimensions must be 4..6 and contain an even number of cells"
        }
        require(flipLimit == null || flipLimit > 0) { "Flip limit must be positive" }
    }
}
