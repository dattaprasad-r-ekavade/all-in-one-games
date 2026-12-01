package com.datathecodie.witgrid.games.spades

import com.datathecodie.witgrid.engine.spades.SpadesRules
import kotlin.math.ceil

internal data class SpadesBoardMetrics(
    val boardPaddingDp: Float,
    val sectionGapDp: Float,
    val scoreRowHeightDp: Float,
    val seatWidthDp: Float,
    val seatHeightDp: Float,
    val seatGapDp: Float,
    val showTrickArea: Boolean,
    val trickCardWidthDp: Float,
    val trickCardHeightDp: Float,
    val trickGapDp: Float,
    val showBidControls: Boolean,
    val bidPromptHeightDp: Float,
    val bidPromptGapDp: Float,
    val bidRows: Int,
    val bidScrollable: Boolean,
    val bidButtonWidthDp: Float,
    val bidButtonHeightDp: Float,
    val bidGapDp: Float,
    val bidControlsHeightDp: Float,
    val handColumns: Int,
    val handRows: Int,
    val handCardWidthDp: Float,
    val handCardHeightDp: Float,
    val handHorizontalGapDp: Float,
    val handVerticalGapDp: Float,
    val handHeightDp: Float,
    val contentHeightDp: Float,
)

/**
 * Pure sizing calculation for the Spades board so score, seats, bid controls or trick area,
 * and all 13 cards in the player's hand fit within compact play-route bounds.
 */
internal object SpadesBoardLayout {
    const val MIN_TOUCH_TARGET_DP = 48f
    private const val COMPACT_THRESHOLD_DP = 360f
    private const val COMPACT_PADDING_DP = 4f
    private const val REGULAR_PADDING_DP = 8f
    private const val CARD_ASPECT = 1.4f
    private const val MAX_SEAT_WIDTH_DP = 76f
    private const val MAX_TRICK_CARD_WIDTH_DP = 58f
    private const val MAX_TRICK_CARD_HEIGHT_DP = 82f
    private const val MAX_HAND_CARD_WIDTH_DP = 64f
    private const val MAX_HAND_COLUMNS = 7
    private const val MIN_TWO_ROW_HAND_HEIGHT_DP = 110f

    fun calculate(
        availableWidthDp: Float,
        availableHeightDp: Float,
        isBidding: Boolean,
        handCardCount: Int,
        bidCount: Int = SpadesRules.TRICKS_PER_HAND + 1,
    ): SpadesBoardMetrics {
        require(availableWidthDp > 0f) { "Width must be positive" }
        require(availableHeightDp > 0f) { "Height must be positive" }
        require(handCardCount >= 0) { "Hand card count must not be negative" }
        require(bidCount >= 1) { "Bid count must be at least 1" }

        val boardPaddingDp = if (minOf(availableWidthDp, availableHeightDp) <= COMPACT_THRESHOLD_DP) {
            COMPACT_PADDING_DP
        } else {
            REGULAR_PADDING_DP
        }
        val innerWidth = (availableWidthDp - 2f * boardPaddingDp).coerceAtLeast(1f)
        val innerHeight = (availableHeightDp - 2f * boardPaddingDp).coerceAtLeast(1f)
        val sectionGapDp = when {
            availableHeightDp <= 360f -> 4f
            availableHeightDp <= 460f -> 6f
            else -> 8f
        }
        val scoreRowHeightDp = if (availableHeightDp <= 360f) 20f else 24f

        val seatGapDp = if (innerWidth <= COMPACT_THRESHOLD_DP) 6f else 10f
        val maxSeatWidth = ((innerWidth - (SpadesRules.SEAT_COUNT - 1) * seatGapDp) / SpadesRules.SEAT_COUNT)
            .coerceAtLeast(1f)
        val seatWidthDp = minOf(MAX_SEAT_WIDTH_DP, maxSeatWidth)
        // Compress seats while bidding so the 13-card hand fits above the bottom edge.
        val seatHeightDp = if (isBidding) {
            if (availableHeightDp <= 360f) 42f else 46f
        } else {
            if (availableHeightDp <= 360f) 42f else 46f
        }

        val totalGaps = if (handCardCount > 0) 3f * sectionGapDp else 2f * sectionGapDp

        val showTrickArea: Boolean
        val trickCardWidthDp: Float
        val trickCardHeightDp: Float
        val trickGapDp: Float
        val showBidControls: Boolean
        val bidPromptHeightDp: Float
        val bidPromptGapDp: Float
        val bidRows: Int
        val bidScrollable: Boolean
        val bidButtonWidthDp: Float
        val bidButtonHeightDp: Float
        val bidGapDp: Float
        val bidControlsHeightDp: Float

        if (isBidding) {
            showTrickArea = false
            trickCardWidthDp = 0f
            trickCardHeightDp = 0f
            trickGapDp = 0f

            showBidControls = true
            bidPromptHeightDp = if (availableHeightDp <= 360f) 18f else 22f
            bidPromptGapDp = if (availableHeightDp <= 360f) 4f else 6f
            bidButtonWidthDp = MIN_TOUCH_TARGET_DP
            bidButtonHeightDp = MIN_TOUCH_TARGET_DP
            bidGapDp = if (innerWidth <= COMPACT_THRESHOLD_DP) 6f else 8f

            val twoRowColumns = ceil(bidCount / 2.0).toInt().coerceAtLeast(1)
            val twoRowWidthNeeded = twoRowColumns * bidButtonWidthDp + (twoRowColumns - 1) * bidGapDp
            val twoRowHeightNeeded = bidPromptHeightDp + bidPromptGapDp + 2f * bidButtonHeightDp + bidPromptGapDp
            val remainingAfterTwoRowBids = innerHeight - scoreRowHeightDp - seatHeightDp - totalGaps - twoRowHeightNeeded
            if (innerWidth >= twoRowWidthNeeded && remainingAfterTwoRowBids >= MIN_TWO_ROW_HAND_HEIGHT_DP) {
                bidRows = 2
                bidScrollable = false
                bidControlsHeightDp = twoRowHeightNeeded
            } else {
                bidRows = 1
                bidScrollable = true
                bidControlsHeightDp = bidPromptHeightDp + bidPromptGapDp + bidButtonHeightDp
            }
        } else {
            showBidControls = false
            bidPromptHeightDp = 0f
            bidPromptGapDp = 0f
            bidRows = 0
            bidScrollable = false
            bidButtonWidthDp = 0f
            bidButtonHeightDp = 0f
            bidGapDp = 0f
            bidControlsHeightDp = 0f

            showTrickArea = true
            trickGapDp = if (innerWidth <= COMPACT_THRESHOLD_DP) 8f else 12f
            val remainingForTrickAndHand = (innerHeight - scoreRowHeightDp - seatHeightDp - totalGaps).coerceAtLeast(1f)
            val maxTrickWidth = ((innerWidth - (SpadesRules.SEAT_COUNT - 1) * trickGapDp) / SpadesRules.SEAT_COUNT)
                .coerceAtLeast(1f)
            val preferredTrickWidth = minOf(MAX_TRICK_CARD_WIDTH_DP, maxTrickWidth)
            val preferredTrickHeight = preferredTrickWidth * CARD_ASPECT
            val maxTrickHeight = if (handCardCount > 0) {
                (remainingForTrickAndHand * 0.36f - TRICK_SEAT_LABEL_HEIGHT_DP).coerceAtLeast(1f)
            } else {
                remainingForTrickAndHand
            }
            trickCardHeightDp = minOf(preferredTrickHeight, MAX_TRICK_CARD_HEIGHT_DP, maxTrickHeight)
            trickCardWidthDp = minOf(preferredTrickWidth, trickCardHeightDp / CARD_ASPECT)
        }

        val middleHeightDp = if (isBidding) bidControlsHeightDp else trickCardHeightDp + TRICK_SEAT_LABEL_HEIGHT_DP
        val availableHandHeight = (innerHeight - scoreRowHeightDp - seatHeightDp - middleHeightDp - totalGaps)
            .coerceAtLeast(0f)

        val handColumns: Int
        val handRows: Int
        val handCardWidthDp: Float
        val handCardHeightDp: Float
        val handHorizontalGapDp: Float
        val handVerticalGapDp: Float
        val handHeightDp: Float

        if (handCardCount == 0) {
            handColumns = 0
            handRows = 0
            handCardWidthDp = 0f
            handCardHeightDp = 0f
            handHorizontalGapDp = 0f
            handVerticalGapDp = 0f
            handHeightDp = 0f
        } else {
            handRows = if (handCardCount <= MAX_HAND_COLUMNS) 1 else 2
            handColumns = ceil(handCardCount.toDouble() / handRows).toInt().coerceAtLeast(1)
            handHorizontalGapDp = if (innerWidth <= COMPACT_THRESHOLD_DP) 4f else 6f
            handVerticalGapDp = if (availableHeightDp <= 360f) 4f else 6f

            val maxCardWidth = ((innerWidth - (handColumns - 1) * handHorizontalGapDp) / handColumns)
                .coerceAtLeast(1f)
            val preferredCardWidth = maxOf(MIN_TOUCH_TARGET_DP, minOf(MAX_HAND_CARD_WIDTH_DP, maxCardWidth))
            val preferredCardHeight = preferredCardWidth * CARD_ASPECT
            val maxHeightPerRow = ((availableHandHeight - (handRows - 1) * handVerticalGapDp) / handRows)
                .coerceAtLeast(1f)
            handCardHeightDp = maxOf(MIN_TOUCH_TARGET_DP, minOf(preferredCardHeight, maxHeightPerRow))
            handCardWidthDp = maxOf(MIN_TOUCH_TARGET_DP, minOf(preferredCardWidth, handCardHeightDp / CARD_ASPECT))
            handHeightDp = handRows * handCardHeightDp + (handRows - 1) * handVerticalGapDp
        }

        val contentHeightDp = 2f * boardPaddingDp +
            scoreRowHeightDp +
            seatHeightDp +
            middleHeightDp +
            totalGaps +
            handHeightDp

        return SpadesBoardMetrics(
            boardPaddingDp = boardPaddingDp,
            sectionGapDp = sectionGapDp,
            scoreRowHeightDp = scoreRowHeightDp,
            seatWidthDp = seatWidthDp,
            seatHeightDp = seatHeightDp,
            seatGapDp = seatGapDp,
            showTrickArea = showTrickArea,
            trickCardWidthDp = trickCardWidthDp,
            trickCardHeightDp = trickCardHeightDp,
            trickGapDp = trickGapDp,
            showBidControls = showBidControls,
            bidPromptHeightDp = bidPromptHeightDp,
            bidPromptGapDp = bidPromptGapDp,
            bidRows = bidRows,
            bidScrollable = bidScrollable,
            bidButtonWidthDp = bidButtonWidthDp,
            bidButtonHeightDp = bidButtonHeightDp,
            bidGapDp = bidGapDp,
            bidControlsHeightDp = bidControlsHeightDp,
            handColumns = handColumns,
            handRows = handRows,
            handCardWidthDp = handCardWidthDp,
            handCardHeightDp = handCardHeightDp,
            handHorizontalGapDp = handHorizontalGapDp,
            handVerticalGapDp = handVerticalGapDp,
            handHeightDp = handHeightDp,
            contentHeightDp = contentHeightDp,
        )
    }

    private const val TRICK_SEAT_LABEL_HEIGHT_DP = 18f
}
