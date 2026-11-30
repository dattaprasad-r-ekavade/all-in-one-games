package com.datathecodie.witgrid.games.nutsbolts

import kotlin.math.ceil
import kotlin.math.floor

internal data class BoltGridMetrics(
    val rows: List<List<Int>>,
    val boltWidthDp: Float,
    val boltHeightDp: Float,
    val horizontalGapDp: Float,
    val verticalGapDp: Float,
    val selectionLiftDp: Float,
)

/** Balances bolts into rows while preserving practical touch targets on narrow screens. */
internal object NutsBoltsBoardLayout {
    const val MIN_TOUCH_TARGET_DP = 48f
    private const val MAX_BOLT_WIDTH_DP = 84f
    private const val MAX_BOLT_HEIGHT_DP = 236f
    private const val PREFERRED_ASPECT_RATIO = 2.6f
    private const val MIN_HORIZONTAL_GAP_DP = 8f
    private const val PREFERRED_HORIZONTAL_GAP_DP = 14f
    private const val SELECTION_LIFT_DP = 10f

    fun calculate(boltCount: Int, availableWidthDp: Float, availableHeightDp: Float): BoltGridMetrics {
        require(boltCount >= 1) { "Nuts & Bolts requires at least one bolt" }
        val safeWidth = availableWidthDp.coerceAtLeast(MIN_TOUCH_TARGET_DP)
        val safeHeight = availableHeightDp.coerceAtLeast(MIN_TOUCH_TARGET_DP * 2f)
        val maxColumns = floor(((safeWidth + MIN_HORIZONTAL_GAP_DP) /
            (MIN_TOUCH_TARGET_DP + MIN_HORIZONTAL_GAP_DP)).toDouble()).toInt().coerceAtLeast(1)
        val rowCount = if (boltCount <= maxColumns) 1 else {
            (2..boltCount).first { rows -> ceil(boltCount.toDouble() / rows).toInt() <= maxColumns }
        }
        val rows = splitIntoRows(boltCount, rowCount)
        val columns = rows.maxOf { it.size }
        val horizontalGap = if (columns <= 1) 0f else PREFERRED_HORIZONTAL_GAP_DP
        val boltWidth = ((safeWidth - (columns - 1) * horizontalGap) / columns)
            .coerceAtMost(MAX_BOLT_WIDTH_DP).coerceAtLeast(1f)
        val verticalGap = if (rowCount > 1 && safeHeight >= rowCount * 120f) 14f else 8f
        val rowHeight = ((safeHeight - (rowCount - 1) * verticalGap) / rowCount).coerceAtLeast(48f)
        val boltHeight = (rowHeight - SELECTION_LIFT_DP).coerceAtLeast(48f)
            .coerceAtMost(MAX_BOLT_HEIGHT_DP).coerceAtMost(boltWidth * PREFERRED_ASPECT_RATIO)
        return BoltGridMetrics(rows, boltWidth, boltHeight, horizontalGap, verticalGap, SELECTION_LIFT_DP)
    }

    private fun splitIntoRows(boltCount: Int, rowCount: Int): List<List<Int>> {
        val baseCount = boltCount / rowCount
        val extraCount = boltCount % rowCount
        var nextIndex = 0
        return (0 until rowCount).map { row ->
            val count = baseCount + if (row < extraCount) 1 else 0
            (nextIndex until nextIndex + count).toList().also { nextIndex += count }
        }
    }
}
