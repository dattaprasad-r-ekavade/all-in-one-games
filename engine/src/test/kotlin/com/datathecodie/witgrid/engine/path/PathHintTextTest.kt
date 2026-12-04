package com.datathecodie.witgrid.engine.path

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PathHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        val c2 = cell(2, 3)
        assertEquals("Endpoints for pair 1 connect through r2c3 as their only route.", text(PathHintKey.ENDPOINT_COMMON, HintArg.Number(1), c2).english())
        assertEquals("The only route between the endpoints of pair 2 passes through r2c3.", text(PathHintKey.ENDPOINT_ONLY, HintArg.Number(2), c2).english())
        assertEquals("The path for pair 1 at r2c3 can only continue to r2c4.", text(PathHintKey.HEAD_CONTINUATION, HintArg.Number(1), c2, cell(2, 4)).english())
        assertEquals("Empty cell r2c3 has only two usable neighbours and must connect to pair 2 at r2c4.", text(PathHintKey.TWO_NEIGHBOURS, c2, HintArg.Number(2), cell(2, 4)).english())
        assertEquals("Only pair 3 can enter empty cell r2c3.", text(PathHintKey.ONLY_PAIR, HintArg.Number(3), c2).english())
        assertEquals("Pair 1 at r2c3 must move to r2c4 to avoid leaving r2c5 with fewer than two usable neighbours.", text(PathHintKey.AVOID_DEAD_END, HintArg.Number(1), c2, cell(2, 4), cell(2, 5)).english())
        assertEquals("The empty region containing r2c3 can only be reached by pair 1, so it must take that colour.", text(PathHintKey.REGION, c2, HintArg.Number(1)).english())
    }

    private fun cell(row: Int, column: Int) = HintArg.Nested(HintText(
        PathHintKey.CELL_NAME, listOf(HintArg.Number(row), HintArg.Number(column)),
    ))

    private fun text(key: PathHintKey, vararg args: HintArg) = HintText(key, args.toList())
}
