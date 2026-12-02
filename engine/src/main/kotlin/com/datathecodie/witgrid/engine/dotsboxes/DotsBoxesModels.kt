package com.datathecodie.witgrid.engine.dotsboxes

import com.datathecodie.witgrid.engine.core.Pack

/** Immutable definition of one Dots and Boxes match. */
data class DotsBoxesMatch(
    val seed: Long,
    val strength: Pack,
    val boxRows: Int,
) {
    init {
        require(boxRows in MIN_BOX_ROWS..MAX_BOX_ROWS)
    }

    companion object {
        const val MIN_BOX_ROWS = 4
        const val MAX_BOX_ROWS = 6
    }
}

enum class DotsBoxesEdgeOrientation {
    HORIZONTAL,
    VERTICAL,
}

/** [row] and [column] identify a grid edge, not a box. */
data class DotsBoxesEdge(
    val orientation: DotsBoxesEdgeOrientation,
    val row: Int,
    val column: Int,
)

data class DrawLine(val edge: DotsBoxesEdge)

/** Box owners use 0 for unclaimed, 1 for the human, and 2 for the computer. */
data class DotsBoxesState(
    val match: DotsBoxesMatch,
    val drawnEdges: DotsBoxesEdgeSet,
    val boxOwners: List<Int>,
    val playerToMoveId: Int,
    val turnCount: Int,
    /** Edge owner: 0 unknown/neutral, 1 human, 2 computer. Empty is accepted for older callers. */
    val lineOwners: List<Int> = emptyList(),
) {
    init {
        require(drawnEdges.edgeCount == dotsBoxesEdgeCount(match.boxRows))
        require(boxOwners.size == match.boxRows * match.boxRows)
        require(boxOwners.all { it in 0..2 })
        require(playerToMoveId in 0..1)
        require(turnCount >= 0)
        require(lineOwners.isEmpty() || lineOwners.size == dotsBoxesEdgeCount(match.boxRows))
        require(lineOwners.all { it in 0..2 })
    }
}

internal fun dotsBoxesEdgeCount(boxRows: Int): Int = 2 * boxRows * (boxRows + 1)

internal fun dotsBoxesWordCount(edgeCount: Int): Int =
    (edgeCount + Long.SIZE_BITS - 1) / Long.SIZE_BITS
