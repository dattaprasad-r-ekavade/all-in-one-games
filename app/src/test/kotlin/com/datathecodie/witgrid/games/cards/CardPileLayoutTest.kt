package com.datathecodie.witgrid.games.cards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CardPileLayoutTest {
    @Test
    fun tenColumnsFitAndOnlyDropsSnapInTheGaps() {
        val metrics = CardPileLayout.calculate(360f, 520f, tallestPile = 6, columnCount = 10)
        assertEquals(360f, metrics.contentWidthDp, 0.01f)

        val lastColumnLeft = CardPileLayout.columnLeftDp(9, metrics)
        val gap = lastColumnLeft - metrics.columnGapDp / 2f
        assertNull(CardPileLayout.columnIndexAt(gap, metrics, snapGaps = false))
        assertEquals(8, CardPileLayout.columnIndexAt(gap, metrics, snapGaps = true))
        assertEquals(9, CardPileLayout.columnIndexAt(lastColumnLeft + 1f, metrics, snapGaps = false))
    }

    @Test
    fun heightBoundTabletBoardKeepsCardsCardShapedAndNarrowerThanTheArea() {
        val metrics = CardPileLayout.calculate(848f, 664f, tallestPile = 13, columnCount = 8)

        assertTrue(metrics.contentWidthDp < 848f, "Content ${metrics.contentWidthDp} should leave room to centre")
        assertTrue(metrics.cardHeightDp / metrics.cardWidthDp >= 1.4f, "Cards are squat: ${metrics.cardWidthDp} x ${metrics.cardHeightDp}")
        assertTrue(metrics.contentHeightDp <= 664.01f)
    }

    @Test
    fun widthBoundPhoneBoardStillFillsTheWidth() {
        val metrics = CardPileLayout.calculate(360f, 640f, tallestPile = 7, columnCount = 7)
        assertEquals(360f, metrics.contentWidthDp, 0.01f)
    }

    @Test
    fun shortLandscapeBoardKeepsAtLeastThreeQuartersOfTheWidthFit() {
        val metrics = CardPileLayout.calculate(450f, 300f, tallestPile = 13, columnCount = 7)
        val widthFit = (450f - 6 * 4f) / 7
        assertTrue(metrics.cardWidthDp >= widthFit * 0.75f - 0.01f, "Cards ${metrics.cardWidthDp} too narrow")
    }

    @Test
    fun layoutRequiresAtLeastOneColumn() {
        assertThrows(IllegalArgumentException::class.java) {
            CardPileLayout.calculate(360f, 520f, tallestPile = 6, columnCount = 0)
        }
    }

    @Test
    fun dragLeavesOnlyCardsBelowTheDraggedRunVisible() {
        assertEquals(0 until 5, cardIndicesDrawnDuringDrag(cardCount = 8, draggedFromIndex = 5))
        assertEquals(0 until 8, cardIndicesDrawnDuringDrag(cardCount = 8, draggedFromIndex = null))
        assertEquals(0 until 8, cardIndicesDrawnDuringDrag(cardCount = 8, draggedFromIndex = 8))
    }
}
