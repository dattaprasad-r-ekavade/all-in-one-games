package com.datathecodie.witgrid.games.sliding

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlidingBoardLayoutTest {
    @Test
    fun boardFitsAvailablePhoneAndTabletViewports() {
        val viewports = listOf(328f to 328f, 280f to 280f, 520f to 520f)
        for (size in 3..6) {
            for ((width, height) in viewports) {
                val metrics = SlidingBoardLayout.calculate(size, width, height)
                val boardSide = size * metrics.cellSizeDp + (size - 1) * metrics.gapDp
                assertTrue(metrics.cellSizeDp > 0f)
                assertTrue(boardSide <= minOf(width, height) + 0.5f)
                if (size <= 5) assertTrue(metrics.cellSizeDp >= SlidingBoardLayout.MIN_TOUCH_TARGET_DP)
            }
        }
    }

    @Test
    fun unsupportedSizeThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            SlidingBoardLayout.calculate(7, 328f, 328f)
        }
    }
}
