package com.datathecodie.witgrid.ui.board

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FittedBoardTextTest {
    @Test
    fun leavesRoomyLabelsAtTheirOriginalSize() {
        assertEquals(1f, boardTextScale(120f, 40f, 90, 30))
    }

    @Test
    fun fitsTheMeasuredWidthOrHeightWhicheverIsTighter() {
        assertEquals(0.5f, boardTextScale(60f, 40f, 120, 30))
        assertEquals(0.5f, boardTextScale(150f, 15f, 120, 30))
    }

    @Test
    fun anEmptySlotHasNoRoomForText() {
        assertEquals(0f, boardTextScale(0f, 25f, 30, 20))
        assertEquals(0f, boardTextScale(25f, 0f, 30, 20))
    }
}
