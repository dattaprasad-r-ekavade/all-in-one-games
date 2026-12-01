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
                assertTrue(metrics.cellSizeDp >= SlidingBoardLayout.MIN_TOUCH_TARGET_DP)
                assertEquals(boardSide > minOf(width, height), metrics.scrollRequired)
            }
        }
    }

    @Test
    fun expertTilesKeepFortyEightDpTargetsAndRequestScrollingOnNarrowPhones() {
        val metrics = SlidingBoardLayout.calculate(size = 6, availableWidthDp = 288f, availableHeightDp = 288f)

        assertTrue(metrics.cellSizeDp >= SlidingBoardLayout.MIN_TOUCH_TARGET_DP)
        assertTrue(metrics.scrollRequired)
    }

    @Test
    fun unsupportedSizeThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            SlidingBoardLayout.calculate(7, 328f, 328f)
        }
    }
}
