package com.datathecodie.witgrid.games.hangman

/**
 * Sizes the candle row, the blanks and the letter keys from the space the board is given.
 * Keys stay at least 44 dp when four or more columns can hold that, and never use fewer than four
 * or more than nine columns. A short board keeps every candle on one smaller row so the word,
 * the status line and the keys can stay on screen; the board still scrolls when they cannot.
 */
internal object HangmanBoardLayout {
    const val MIN_KEY_COLUMNS = 4
    const val MAX_KEY_COLUMNS = 9
    const val MIN_TOUCH_TARGET_DP = 44f

    /** Below this height the candle row stays on one line and does not grow to [MAX_CANDLE_DP]. */
    const val SHORT_BOARD_DP = 420f

    /** Letter glyph as a fraction of the slot or key. */
    const val LETTER_SIZE_FRACTION = 0.5f

    /** Smallest letter, in dp, before the box itself is smaller than this. */
    const val MIN_LETTER_DP = 14f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.xs]. */
    const val GAP_DP = 4f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.lg]. */
    private const val MIN_CANDLE_DP = 16f

    /** Same dp as [com.datathecodie.witgrid.ui.theme.Spacing.xxl]. */
    private const val MAX_CANDLE_DP = 32f

    fun keys(availableWidthDp: Float): HangmanFlowMetrics {
        val width = availableWidthDp.coerceAtLeast(1f)
        var columns = MAX_KEY_COLUMNS
        while (columns > MIN_KEY_COLUMNS && measure(width, columns).itemSizeDp < MIN_TOUCH_TARGET_DP) {
            columns--
        }
        return measure(width, columns)
    }

    fun slots(availableWidthDp: Float, letterCount: Int): HangmanFlowMetrics {
        require(letterCount >= 1) { "Word must have a letter" }
        val width = availableWidthDp.coerceAtLeast(1f)
        var columns = letterCount
        while (columns > 1 && measure(width, columns).itemSizeDp < MIN_TOUCH_TARGET_DP) {
            columns--
        }
        return measure(width, columns)
    }

    /**
     * Tall boards wrap candles so each stays at least [MIN_CANDLE_DP], then cap them at [MAX_CANDLE_DP].
     * Short boards (under [SHORT_BOARD_DP]) keep a single row no wider than [MIN_CANDLE_DP], because a
     * second row is what pushes the keys off a 320 dp phone.
     */
    fun candles(
        availableWidthDp: Float,
        candleCount: Int,
        availableHeightDp: Float = Float.POSITIVE_INFINITY,
    ): HangmanFlowMetrics {
        require(candleCount >= 1) { "Candle row must have a candle" }
        val width = availableWidthDp.coerceAtLeast(1f)
        if (availableHeightDp < SHORT_BOARD_DP) {
            val measured = measure(width, candleCount)
            return measured.copy(itemSizeDp = measured.itemSizeDp.coerceAtMost(MIN_CANDLE_DP))
        }
        var columns = candleCount
        while (columns > 1 && measure(width, columns).itemSizeDp < MIN_CANDLE_DP) {
            columns--
        }
        val measured = measure(width, columns)
        return measured.copy(itemSizeDp = measured.itemSizeDp.coerceAtMost(MAX_CANDLE_DP))
    }

    /** Dp height of the glyph. Convert with [androidx.compose.ui.platform.LocalDensity] so font scale cannot enlarge it. */
    fun letterSizeDp(boxDp: Float): Float {
        val box = boxDp.coerceAtLeast(1f)
        val preferred = box * LETTER_SIZE_FRACTION
        val floor = MIN_LETTER_DP.coerceAtMost(box)
        return maxOf(preferred, floor).coerceAtMost(box)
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
