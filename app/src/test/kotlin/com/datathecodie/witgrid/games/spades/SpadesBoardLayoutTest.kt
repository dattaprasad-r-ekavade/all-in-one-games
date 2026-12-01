package com.datathecodie.witgrid.games.spades

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesBoardLayoutTest {
    @Test
    fun biddingAndPlayFitPhoneSquareCompactPortraitAndTabletViewports() {
        val viewports = listOf(
            320f to 400f, // narrow phone
            411f to 440f, // regular phone
            328f to 328f, // 360 dp portrait phone play route
            360f to 440f, // compact phone board viewport
            520f to 520f, // tablet board viewport
        )

        for ((width, height) in viewports) {
            val bidding = SpadesBoardLayout.calculate(
                availableWidthDp = width,
                availableHeightDp = height,
                isBidding = true,
                handCardCount = 13,
            )
            val play = SpadesBoardLayout.calculate(
                availableWidthDp = width,
                availableHeightDp = height,
                isBidding = false,
                handCardCount = 13,
            )

            assertBiddingLayoutFits(bidding, width, height)
            assertPlayLayoutFits(play, width, height, cardCount = 13)
            assertTrue(bidding.seatHeightDp >= 42f)
            assertTrue(play.seatHeightDp >= 42f)
        }
    }

    @Test
    fun narrowPhoneKeepsThirteenCardTargetsWideAndScrollable() {
        val metrics = SpadesBoardLayout.calculate(320f, 400f, isBidding = false, handCardCount = 13)
        val innerWidth = 320f - 2f * metrics.boardPaddingDp
        val rowWidth = metrics.handColumns * metrics.handCardWidthDp +
            (metrics.handColumns - 1) * metrics.handHorizontalGapDp

        assertTrue(metrics.handCardWidthDp >= SpadesBoardLayout.MIN_TOUCH_TARGET_DP)
        assertTrue(metrics.handCardHeightDp >= SpadesBoardLayout.MIN_TOUCH_TARGET_DP)
        assertTrue(rowWidth > innerWidth)
    }

    @Test
    fun biddingUsesScrollableRowOnCompactPhonesAndTwoRowsOnTablet() {
        val compact = SpadesBoardLayout.calculate(328f, 328f, isBidding = true, handCardCount = 13)
        assertTrue(compact.bidScrollable)
        assertEquals(1, compact.bidRows)

        val phone = SpadesBoardLayout.calculate(360f, 440f, isBidding = true, handCardCount = 13)
        assertTrue(phone.bidScrollable)
        assertEquals(1, phone.bidRows)

        val tablet = SpadesBoardLayout.calculate(520f, 520f, isBidding = true, handCardCount = 13)
        assertFalse(tablet.bidScrollable)
        assertEquals(2, tablet.bidRows)
        val innerTabletWidth = 520f - 2f * tablet.boardPaddingDp
        val sevenBidsWidth = 7 * tablet.bidButtonWidthDp + 6 * tablet.bidGapDp
        assertTrue(sevenBidsWidth <= innerTabletWidth + 0.05f)
    }

    @Test
    fun handReflowsFromTwoRowsToOneRowAsCardsArePlayed() {
        val fullHand = SpadesBoardLayout.calculate(328f, 328f, isBidding = false, handCardCount = 13)
        assertEquals(2, fullHand.handRows)
        assertEquals(7, fullHand.handColumns)

        val sevenCards = SpadesBoardLayout.calculate(328f, 328f, isBidding = false, handCardCount = 7)
        assertEquals(1, sevenCards.handRows)
        assertEquals(7, sevenCards.handColumns)
        assertPlayLayoutFits(sevenCards, 328f, 328f, cardCount = 7)

        val emptyHand = SpadesBoardLayout.calculate(328f, 328f, isBidding = false, handCardCount = 0)
        assertEquals(0, emptyHand.handRows)
        assertEquals(0f, emptyHand.handHeightDp)
        assertTrue(emptyHand.contentHeightDp <= 328f + 0.05f)
    }

    @Test
    fun invalidDimensionsOrCountsThrow() {
        assertThrows(IllegalArgumentException::class.java) {
            SpadesBoardLayout.calculate(0f, 328f, isBidding = true, handCardCount = 13)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesBoardLayout.calculate(328f, 0f, isBidding = true, handCardCount = 13)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesBoardLayout.calculate(328f, 328f, isBidding = true, handCardCount = -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesBoardLayout.calculate(328f, 328f, isBidding = true, handCardCount = 13, bidCount = 0)
        }
    }

    private fun assertBiddingLayoutFits(metrics: SpadesBoardMetrics, width: Float, height: Float) {
        assertFalse(metrics.showTrickArea)
        assertEquals(0f, metrics.trickCardHeightDp)
        assertTrue(metrics.showBidControls)
        assertTrue(metrics.bidControlsHeightDp > 0f)
        assertTrue(metrics.bidButtonWidthDp >= SpadesBoardLayout.MIN_TOUCH_TARGET_DP)
        assertTrue(metrics.bidButtonHeightDp >= SpadesBoardLayout.MIN_TOUCH_TARGET_DP)
        assertHandAndTotalHeightFit(metrics, width, height, cardCount = 13)
    }

    private fun assertPlayLayoutFits(metrics: SpadesBoardMetrics, width: Float, height: Float, cardCount: Int) {
        assertTrue(metrics.showTrickArea)
        assertTrue(metrics.trickCardHeightDp > 0f)
        assertFalse(metrics.showBidControls)
        assertEquals(0f, metrics.bidControlsHeightDp)
        val innerWidth = width - 2f * metrics.boardPaddingDp
        val trickWidth = 4 * metrics.trickCardWidthDp + 3 * metrics.trickGapDp
        assertTrue(trickWidth <= innerWidth + 0.05f, "Trick row width $trickWidth exceeds $innerWidth")
        assertHandAndTotalHeightFit(metrics, width, height, cardCount = cardCount)
    }

    private fun assertHandAndTotalHeightFit(
        metrics: SpadesBoardMetrics,
        width: Float,
        height: Float,
        cardCount: Int,
    ) {
        assertTrue(metrics.handHeightDp > 0f)
        assertTrue(metrics.handCardWidthDp > 0f)
        assertTrue(metrics.handCardHeightDp > 0f)
        assertTrue(metrics.handRows * metrics.handColumns >= cardCount)
        assertTrue(
            metrics.contentHeightDp <= height + 0.05f,
            "Content height ${metrics.contentHeightDp} exceeds $height on ${width}x$height",
        )
        val innerWidth = width - 2f * metrics.boardPaddingDp
        val rowWidth = metrics.handColumns * metrics.handCardWidthDp +
            (metrics.handColumns - 1).coerceAtLeast(0) * metrics.handHorizontalGapDp
        assertTrue(metrics.handCardWidthDp >= SpadesBoardLayout.MIN_TOUCH_TARGET_DP)
        val seatRowWidth = 4 * metrics.seatWidthDp + 3 * metrics.seatGapDp
        assertTrue(
            seatRowWidth <= innerWidth + 0.05f,
            "Seat row width $seatRowWidth exceeds $innerWidth on ${width}x$height",
        )
    }
}
