package com.datathecodie.witgrid.games.hangman

/**
 * Sizes the candle row, the blanks and the letter keys from the width the board is given.
 * Keys and blanks stay at least 44 dp when that width can hold them.
 */
internal object HangmanBoardLayout {
    const val KEY_COLUMNS = 6
    const val MIN_TOUCH_TARGET_DP = 44f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.xs]. */
    const val GAP_DP = 4f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.lg]. */
    private const val MIN_CANDLE_DP = 16f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.xxl]. */
    private const val MAX_CANDLE_DP = 32f

    fun keys(availableWidthDp: Float): HangmanFlowMetrics =
        measure(availableWidthDp.coerceAtLeast(1f), KEY_COLUMNS)

    fun slots(availableWidthDp: Float, letterCount: Int): HangmanFlowMetrics {
        require(letterCount >= 1) { "Word must have a letter" }
        val width = availableWidthDp.coerceAtLeast(1f)
        var columns = letterCount
        while (columns > 1 && measure(width, columns).itemSizeDp < MIN_TOUCH_TARGET_DP) {
            columns--
        }
        return measure(width, columns)
    }

    fun candles(availableWidthDp: Float, candleCount: Int): HangmanFlowMetrics {
        require(candleCount >= 1) { "Candle row must have a candle" }
        val width = availableWidthDp.coerceAtLeast(1f)
        var columns = candleCount
        while (columns > 1 && measure(width, columns).itemSizeDp < MIN_CANDLE_DP) {
            columns--
        }
        val measured = measure(width, columns)
        return measured.copy(itemSizeDp = measured.itemSizeDp.coerceAtMost(MAX_CANDLE_DP))
    }

    private fun measure(availableWidthDp: Float, columns: Int): HangmanFlowMetrics {
        val gap = GAP_DP.coerceAtMost(availableWidthDp / (columns * 4f))
        val size = ((availableWidthDp - (columns - 1) * gap) / columns).coerceAtLeast(1f)
        return HangmanFlowMetrics(itemSizeDp = size, gapDp = gap, columns = columns)
    }
}

internal data class HangmanFlowMetrics(
    val itemSizeDp: Float,
    val gapDp: Float,
    val columns: Int,
)
