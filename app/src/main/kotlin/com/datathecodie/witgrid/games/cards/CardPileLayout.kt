package com.datathecodie.witgrid.games.cards

import com.datathecodie.witgrid.engine.cards.Card

internal data class CardPileMetrics(
    val columnCount: Int,
    val cardWidthDp: Float,
    val cardHeightDp: Float,
    val columnGapDp: Float,
    val rowGapDp: Float,
    val faceUpPeekDp: Float,
    val faceDownPeekDp: Float,
    val contentWidthDp: Float,
    val topRowHeightDp: Float,
    val pileBandHeightDp: Float,
    val contentHeightDp: Float,
)

/** Vertical placement of one card pile. An empty pile has no card tops and one empty slot. */
internal data class CardPileGeometry(
    val cardTopsDp: List<Float>,
    val cardHeightDp: Float,
    val columnHeightDp: Float,
)

internal object CardPileLayout {
    private const val CARD_ASPECT = 1.45f
    private const val PREFERRED_GAP_DP = 4f
    private const val MIN_GAP_DP = 2f
    private const val FACE_UP_PEEK_FRACTION = 0.34f
    private const val FACE_DOWN_PEEK_FRACTION = 0.16f
    private const val MIN_WIDTH_SHARE = 0.75f

    fun calculate(
        availableWidthDp: Float,
        availableHeightDp: Float,
        tallestPile: Int,
        columnCount: Int,
    ): CardPileMetrics {
        require(availableWidthDp > 0f) { "Width must be positive" }
        require(availableHeightDp > 0f) { "Height must be positive" }
        require(tallestPile >= 1) { "Pile band needs at least one card slot" }
        require(columnCount >= 1) { "Board needs at least one column" }

        val gaps = columnCount - 1
        val preferredRow = columnCount * 40f + gaps * PREFERRED_GAP_DP
        val gap = if (availableWidthDp >= preferredRow) PREFERRED_GAP_DP else MIN_GAP_DP
        val widthFit = ((availableWidthDp - gaps * gap) / columnCount).coerceAtLeast(1f)
        // Top row plus the fanned piles share the height. The factor counts two card faces
        // (top row and the top card in a fanned pile) and one peek for each buried card.
        val factor = 2f + FACE_UP_PEEK_FRACTION * (tallestPile - 1)
        val fittedHeight = ((availableHeightDp - gap) / factor).coerceAtLeast(1f)
        // On wide boards (tablets, landscape) the height runs out first. Narrowing the cards with it keeps
        // them card-shaped and lets the board centre, instead of stretching squat cards across the width.
        // The floor keeps ranks readable on short landscape phones.
        val cardWidth = minOf(widthFit, maxOf(fittedHeight / CARD_ASPECT, widthFit * MIN_WIDTH_SHARE))
        val idealHeight = cardWidth * CARD_ASPECT
        val cardHeight = minOf(idealHeight, fittedHeight)
        val pileBand = (availableHeightDp - cardHeight - gap).coerceAtLeast(cardHeight)
        return CardPileMetrics(
            columnCount = columnCount,
            cardWidthDp = cardWidth,
            cardHeightDp = cardHeight,
            columnGapDp = gap,
            rowGapDp = gap,
            faceUpPeekDp = cardHeight * FACE_UP_PEEK_FRACTION,
            faceDownPeekDp = cardHeight * FACE_DOWN_PEEK_FRACTION,
            contentWidthDp = columnCount * cardWidth + gaps * gap,
            topRowHeightDp = cardHeight,
            pileBandHeightDp = pileBand,
            contentHeightDp = cardHeight + gap + pileBand,
        )
    }

    fun columnLeftDp(column: Int, metrics: CardPileMetrics): Float {
        require(column in 0 until metrics.columnCount) { "Column $column outside board" }
        return column * (metrics.cardWidthDp + metrics.columnGapDp)
    }

    fun columnGeometry(pile: List<Card>, metrics: CardPileMetrics): CardPileGeometry =
        columnGeometry(
            pile = pile,
            cardHeightDp = metrics.cardHeightDp,
            bandHeightDp = metrics.pileBandHeightDp,
            faceUpPeekDp = metrics.faceUpPeekDp,
            faceDownPeekDp = metrics.faceDownPeekDp,
        )

    fun columnGeometry(
        pile: List<Card>,
        cardHeightDp: Float,
        bandHeightDp: Float,
        faceUpPeekDp: Float,
        faceDownPeekDp: Float,
    ): CardPileGeometry {
        require(cardHeightDp > 0f) { "Card height must be positive" }
        if (pile.isEmpty()) {
            return CardPileGeometry(emptyList(), cardHeightDp, cardHeightDp)
        }
        val gaps = FloatArray(pile.lastIndex) { index ->
            if (pile[index].faceUp) faceUpPeekDp else faceDownPeekDp
        }
        val preferred = gaps.sum()
        val room = (bandHeightDp - cardHeightDp).coerceAtLeast(0f)
        if (preferred > room && preferred > 0f) {
            val scale = room / preferred
            for (index in gaps.indices) {
                gaps[index] *= scale
            }
        }
        val tops = ArrayList<Float>(pile.size)
        var cursor = 0f
        for (index in pile.indices) {
            tops += cursor
            if (index < gaps.size) cursor += gaps[index]
        }
        return CardPileGeometry(tops, cardHeightDp, cursor + cardHeightDp)
    }

    /** The card drawn on top wins, so a tap on an overlap selects the upper card. */
    fun cardIndexAt(geometry: CardPileGeometry, yDp: Float): Int? {
        val height = geometry.cardHeightDp
        for (index in geometry.cardTopsDp.indices.reversed()) {
            val top = geometry.cardTopsDp[index]
            if (yDp >= top && yDp < top + height) return index
        }
        return null
    }

    fun containsPileY(geometry: CardPileGeometry, yDp: Float): Boolean =
        yDp >= 0f && yDp < geometry.columnHeightDp

    fun columnIndexAt(xDp: Float, metrics: CardPileMetrics, snapGaps: Boolean): Int? {
        if (xDp < 0f || xDp > metrics.contentWidthDp) return null
        val stride = metrics.cardWidthDp + metrics.columnGapDp
        val column = (xDp / stride).toInt().coerceIn(0, metrics.columnCount - 1)
        if (!snapGaps) {
            val left = columnLeftDp(column, metrics)
            if (xDp < left || xDp > left + metrics.cardWidthDp) return null
        }
        return column
    }
}

/** Keeps the source pile's layout intact while omitting the run shown by the drag overlay. */
internal fun cardIndicesDrawnDuringDrag(cardCount: Int, draggedFromIndex: Int?): IntRange {
    require(cardCount >= 0) { "Card count cannot be negative" }
    if (draggedFromIndex == null || draggedFromIndex !in 0 until cardCount) return 0 until cardCount
    return 0 until draggedFromIndex
}
