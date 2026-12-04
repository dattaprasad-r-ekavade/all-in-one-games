package com.datathecodie.witgrid.ui.board

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FittedBoardTextTest {
    @Test
    fun keepsFittedFontSizesAtOrAboveElevenSp() {
        val fraction = boardTextScale(20f, 40f, 100, 18)

        assertEquals(11.sp, boardTextFontSize((14 * fraction).sp))
        assertEquals(11.sp, boardTextFontSize(11.sp))
        assertEquals(14.sp, boardTextFontSize(14.sp))
    }

    @Test
    fun usesTheReadableFloorWhenFontSizeIsNotSpecifiedInSp() {
        assertEquals(11.sp, boardTextFontSize(TextUnit.Unspecified))
        assertEquals(11.sp, boardTextFontSize(1.em))
    }

    @Test
    fun boardGridLabelsCanUseTheEightSpFloor() {
        assertEquals(8.sp, boardTextFontSize(7.sp, MinimumBoardGridTextSize))
        assertEquals(8.sp, boardTextFontSize(TextUnit.Unspecified, MinimumBoardGridTextSize))
        assertEquals(9.sp, boardTextFontSize(9.sp, MinimumBoardGridTextSize))
    }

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
