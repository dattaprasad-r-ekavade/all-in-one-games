package com.datathecodie.witgrid.engine.nonogram

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NonogramHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        val row = text(NonogramHintKey.ROW, HintArg.Number(2))
        val positionList = text(NonogramHintKey.POSITIONS_TWO, HintArg.Number(1), HintArg.Number(3))
        val positions = text(NonogramHintKey.POSITIONS_COLUMNS, HintArg.Nested(positionList))
        assertEquals("Row 2 has no filled runs, so every cell must be crossed.", text(NonogramHintKey.EMPTY_LINE, HintArg.Nested(row)).english())
        assertEquals("Every placement of the runs in Row 2 fills columns 1 and 3, so the overlap must be filled.", text(NonogramHintKey.OVERLAP, HintArg.Nested(row), HintArg.Nested(positions)).english())
        assertEquals("rows 1 and 3", text(NonogramHintKey.POSITIONS_ROWS, HintArg.Nested(positionList)).english())
        assertEquals("A completed run on Column 4 fixes its neighboring empty cells as crossed.", text(NonogramHintKey.EDGE_RULE, HintArg.Nested(text(NonogramHintKey.COLUMN, HintArg.Number(4)))).english())
        assertEquals("The remaining valid placements on Row 2 force the highlighted cells to match their clues.", text(NonogramHintKey.LINE_BY_LINE, HintArg.Nested(row)).english())
    }

    private fun text(key: NonogramHintKey, vararg args: HintArg) = HintText(key, args.toList())
}
