package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.RawEnglish
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShikakuHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        assertEquals("Clue 4 has only one fitting rectangle, so assign its remaining cells to rectangle 4.", text(ShikakuHintKey.SINGLE, 4).english())
        assertEquals("Cell r2c3 can be reached only by clue 5, so assign it to rectangle 5.", text(ShikakuHintKey.REACHABILITY, HintArg.Nested(HintText(RawEnglish("r2c3"))), 5).english())
        assertEquals("Every fitting rectangle for clue 2 covers r3c4, so assign it to rectangle 2.", text(ShikakuHintKey.OVERLAP, 2, HintArg.Nested(HintText(RawEnglish("r3c4")))).english())
    }

    private fun text(key: ShikakuHintKey, vararg args: Any): HintText = HintText(key, args.map {
        when (it) {
            is HintArg -> it
            is Int -> HintArg.Number(it)
            else -> error("Unsupported hint argument")
        }
    })
}
