package com.datathecodie.witgrid.games.sliding

/** Square grid sizing, keeping each tile a usable touch target whenever the viewport permits. */
internal object SlidingBoardLayout {
    const val MIN_TOUCH_TARGET_DP = 48f
    private const val MAX_BOARD_SIZE_DP = 520f
    private const val GAP_DP = 5f

    fun calculate(size: Int, availableWidthDp: Float, availableHeightDp: Float): SlidingGridMetrics {
        require(size in 2..6) { "Board size must be from 2 to 6" }
        val side = minOf(availableWidthDp, availableHeightDp, MAX_BOARD_SIZE_DP).coerceAtLeast(1f)
        val gap = GAP_DP.coerceAtMost(side / (size * 4f))
        val cell = maxOf(MIN_TOUCH_TARGET_DP, (side - (size - 1) * gap) / size)
        val gridSide = size * cell + (size - 1) * gap
        return SlidingGridMetrics(cellSizeDp = cell, gapDp = gap, scrollRequired = gridSide > side)
    }
}

internal data class SlidingGridMetrics(
    val cellSizeDp: Float,
    val gapDp: Float,
    val scrollRequired: Boolean,
)
