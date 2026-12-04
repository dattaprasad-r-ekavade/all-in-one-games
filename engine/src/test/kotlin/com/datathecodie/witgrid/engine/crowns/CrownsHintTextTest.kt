package com.datathecodie.witgrid.engine.crowns

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CrownsHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        assertEquals("A crown excludes every cell that touches it, including diagonals.", text(CrownsHintKey.TOUCH).english())
        assertEquals("Region A has only one legal cell, so place a crown there.", text(CrownsHintKey.REGION_SINGLE, text(CrownsHintKey.REGION_A)).english())
        assertEquals("Region B is confined to row 3, so other regions cannot use that line.", text(CrownsHintKey.REGION_LINE, text(CrownsHintKey.REGION_B), text(CrownsHintKey.ROW), HintArg.Number(3)).english())
        assertEquals("Regions A and B and C can place their crowns only in rows 1 and 2 and 3, so other regions cannot use those rows.", text(CrownsHintKey.REGIONS_ROWS, list(CrownsHintKey.REGION_A, CrownsHintKey.REGION_B, CrownsHintKey.REGION_C), list(text(CrownsHintKey.LINE_NUMBER, HintArg.Number(1)), text(CrownsHintKey.LINE_NUMBER, HintArg.Number(2)), text(CrownsHintKey.LINE_NUMBER, HintArg.Number(3)))).english())
        assertEquals("Regions A and B can place their crowns only in columns 2 and 4, so other regions cannot use those columns.", text(CrownsHintKey.REGIONS_COLUMNS, list(CrownsHintKey.REGION_A, CrownsHintKey.REGION_B), list(text(CrownsHintKey.LINE_NUMBER, HintArg.Number(2)), text(CrownsHintKey.LINE_NUMBER, HintArg.Number(4)))).english())
    }

    private fun list(vararg parts: HintText): HintText = HintText(
        when (parts.size) {
            2 -> CrownsHintKey.LIST_TWO
            3 -> CrownsHintKey.LIST_THREE
            else -> error("Unexpected test list size")
        },
        parts.map(HintArg::Nested),
    )

    private fun list(first: CrownsHintKey, second: CrownsHintKey): HintText =
        list(text(first), text(second))

    private fun list(first: CrownsHintKey, second: CrownsHintKey, third: CrownsHintKey): HintText =
        list(text(first), text(second), text(third))

    private fun text(key: CrownsHintKey, vararg args: Any): HintText = HintText(key, args.map {
        when (it) {
            is HintArg -> it
            is HintText -> HintArg.Nested(it)
            else -> error("Unsupported hint argument")
        }
    })
}
