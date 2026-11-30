package com.datathecodie.witgrid.games.blockescape

internal data class BlockEscapeBoardMetrics(
    val boardSizeDp: Float,
    val cellSizeDp: Float,
)

internal object BlockEscapeBoardLayout {
    fun calculate(boardSize: Int, availableWidthDp: Float, availableHeightDp: Float): BlockEscapeBoardMetrics {
        require(boardSize >= 2) { "Board must have at least two cells" }
        require(availableWidthDp > 0f && availableHeightDp > 0f) { "Available size must be positive" }
        val boardSizeDp = minOf(availableWidthDp, availableHeightDp)
        return BlockEscapeBoardMetrics(boardSizeDp, boardSizeDp / boardSize)
    }
}
