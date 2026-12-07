package com.datathecodie.witgrid.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class WholeWordTextTest {
    @Test
    fun aWordThatFitsKeepsItsSize() {
        assertEquals(1f, wholeWordFontScale(longestWordPx = 100, maxWidthPx = 120, fontSize = 16f, minimumFontSize = 5f))
    }

    @Test
    fun aLongWordShrinksToTheWidthWithAMargin() {
        assertEquals(0.475f, wholeWordFontScale(longestWordPx = 200, maxWidthPx = 100, fontSize = 32f, minimumFontSize = 5f), 0.001f)
    }

    @Test
    fun aWordThatOnlyJustFitsStillShrinks() {
        val scale = wholeWordFontScale(longestWordPx = 99, maxWidthPx = 100, fontSize = 16f, minimumFontSize = 5f)
        assertEquals(0.9596f, scale, 0.001f)
    }

    @Test
    fun theSizeNeverGoesBelowTheFloor() {
        assertEquals(0.5f, wholeWordFontScale(longestWordPx = 1000, maxWidthPx = 100, fontSize = 20f, minimumFontSize = 10f), 0.001f)
    }

    @Test
    fun aFloorAboveTheFontSizeNeverGrowsTheText() {
        assertEquals(1f, wholeWordFontScale(longestWordPx = 300, maxWidthPx = 100, fontSize = 8f, minimumFontSize = 10f), 0.001f)
    }
}
