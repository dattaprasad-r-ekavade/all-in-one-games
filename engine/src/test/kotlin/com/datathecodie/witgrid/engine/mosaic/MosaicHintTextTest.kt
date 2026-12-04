package com.datathecodie.witgrid.engine.mosaic

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MosaicHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        assertEquals("A clue of 0 means every cell in its 3x3 area must be crossed.", text(MosaicHintKey.EMPTY_AREA).english())
        assertEquals("A clue of 5 in an area of 9 cells means every cell in its 3x3 area must be filled.", text(MosaicHintKey.FULL_AREA, HintArg.Number(5), HintArg.Number(9)).english())
        assertEquals("A clue of 3 already has all its filled cells, so its remaining unknown cells must be crossed.", text(MosaicHintKey.REMAINING_ZERO, HintArg.Number(3)).english())
        assertEquals("A clue of 4 needs 2 more filled cells and has only 2 unknown cells left, so they must all be filled.", text(MosaicHintKey.REMAINING_ALL, HintArg.Number(4), HintArg.Number(2)).english())
        assertEquals("The clues at row 1, column 2 and row 3, column 4 both have a remaining fill count of 2, and all unmarked cells in the first area are shared, so cross the unmarked cells exclusive to the second area.", text(MosaicHintKey.OVERLAP_EQUAL, 1, 2, 3, 4, 2).english())
        assertEquals("The clues at row 1, column 2 and row 3, column 4 overlap, and the second clue needs more fills by exactly the number of unmarked cells exclusive to the second area, so fill all unmarked cells exclusive to the second area and cross all unmarked cells exclusive to the first area.", text(MosaicHintKey.OVERLAP_FILL, 1, 2, 3, 4, HintArg.Nested(text(MosaicHintKey.OVERLAP_SUFFIX))).english())
        assertEquals(".", text(MosaicHintKey.PERIOD).english())
    }

    private fun text(key: MosaicHintKey, vararg args: Any): HintText = HintText(key, args.map {
        when (it) {
            is HintArg -> it
            is HintText -> HintArg.Nested(it)
            is Int -> HintArg.Number(it)
            else -> error("Unsupported hint argument")
        }
    })
}
