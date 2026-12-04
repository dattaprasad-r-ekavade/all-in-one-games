package com.datathecodie.witgrid.engine.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HintTextTest {
    @Test
    fun cellReferenceRendersOneBasedCoordinates() {
        val text = HintText(
            RawEnglish("Evidence at %1\$s."),
            listOf(HintArg.CellRef(row = 0, column = 4)),
        )

        assertEquals("Evidence at row 1, column 5.", text.english())
    }

    @Test
    fun nestedAndJoinedArgumentsKeepTheirOrder() {
        val text = HintText(
            RawEnglish("Check %1\$s, then %2\$s."),
            listOf(
                HintArg.Nested(HintText(RawEnglish("first"))),
                HintArg.Joined(listOf(HintText(RawEnglish("second")), HintText(RawEnglish("third")))),
            ),
        )

        assertEquals("Check first, then second; and third.", text.english())
    }
}
