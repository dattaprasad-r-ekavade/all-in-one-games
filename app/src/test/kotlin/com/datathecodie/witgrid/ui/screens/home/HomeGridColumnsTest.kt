package com.datathecodie.witgrid.ui.screens.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeGridColumnsTest {
    @Test
    fun phonesKeepTwoColumns() {
        assertEquals(2, homeGridColumns(contentWidthDp = 328f, fontScale = 1f))
        assertEquals(2, homeGridColumns(contentWidthDp = 379f, fontScale = 1.15f))
    }

    @Test
    fun widerWindowsGetMoreColumns() {
        assertEquals(3, homeGridColumns(contentWidthDp = 640f, fontScale = 1f))
        assertEquals(4, homeGridColumns(contentWidthDp = 1008f, fontScale = 1f))
    }

    @Test
    fun largeTextCountsAsLessWidth() {
        assertEquals(2, homeGridColumns(contentWidthDp = 1008f, fontScale = 2f))
        assertEquals(3, homeGridColumns(contentWidthDp = 1008f, fontScale = 1.5f))
    }
}
