package com.datathecodie.witgrid.engine.futoshiki

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FutoshikiHintTextTest {
    @Test
    fun everyHintTemplateKeepsItsOriginalEnglishSentence() {
        val r2c3 = cell(2, 3)
        val r2c4 = cell(2, 4)
        val rowFour = text(FutoshikiHintKey.ROW_LABEL, HintArg.Number(4))
        val columnThree = text(FutoshikiHintKey.COLUMN_LABEL, HintArg.Number(3))
        val digits = listOf(2, 5, 7).map { text(FutoshikiHintKey.DIGIT, HintArg.Number(it)) }
            .drop(1).fold(text(FutoshikiHintKey.DIGIT, HintArg.Number(2))) { current, next ->
                HintText(FutoshikiHintKey.LIST_AND, listOf(HintArg.Nested(current), HintArg.Nested(next)))
            }
        val lessSingleGiven = text(
            FutoshikiHintKey.SIGN_CHAIN_LESS_SINGLE_GIVEN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(8), HintArg.Number(7),
        )
        val lessSingleMax = text(
            FutoshikiHintKey.SIGN_CHAIN_LESS_SINGLE_MAX,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(8), HintArg.Number(7),
        )
        val lessMultipleGiven = text(
            FutoshikiHintKey.SIGN_CHAIN_LESS_MULTIPLE_GIVEN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(8), HintArg.Nested(digits),
        )
        val lessMultipleMax = text(
            FutoshikiHintKey.SIGN_CHAIN_LESS_MULTIPLE_MAX,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(8), HintArg.Nested(digits),
        )
        val greaterSingleGiven = text(
            FutoshikiHintKey.SIGN_CHAIN_GREATER_SINGLE_GIVEN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(2), HintArg.Number(1),
        )
        val greaterSingleMin = text(
            FutoshikiHintKey.SIGN_CHAIN_GREATER_SINGLE_MIN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(2), HintArg.Number(1),
        )
        val greaterMultipleGiven = text(
            FutoshikiHintKey.SIGN_CHAIN_GREATER_MULTIPLE_GIVEN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(2), HintArg.Nested(digits),
        )
        val greaterMultipleMin = text(
            FutoshikiHintKey.SIGN_CHAIN_GREATER_MULTIPLE_MIN,
            HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(2), HintArg.Nested(digits),
        )
        val reasons = listOf(lessSingleGiven, lessMultipleGiven, greaterSingleGiven, greaterMultipleGiven)
        val combined = HintText(
            FutoshikiHintKey.MULTI_CONCLUSION,
            listOf(
                HintArg.Nested(HintText(FutoshikiHintKey.DEDUCTION_JOINER, listOf(HintArg.Nested(reasons[0]), HintArg.Nested(reasons[1])))),
                HintArg.Nested(text(FutoshikiHintKey.HIDDEN_CONCLUSION, HintArg.Nested(r2c3), HintArg.Number(6), HintArg.Nested(rowFour))),
            ),
        )

        assertEquals("Only digit 6 fits r2c3.", text(FutoshikiHintKey.NAKED_SINGLE, HintArg.Number(6), HintArg.Nested(r2c3)).english())
        assertEquals("Digit 4 can go in only one cell in row 4: r2c3.", text(FutoshikiHintKey.HIDDEN_SINGLE, HintArg.Number(4), HintArg.Nested(rowFour), HintArg.Nested(r2c3)).english())
        assertEquals("column 3", columnThree.english())
        assertEquals("this leaves r2c3 with only digit 6", text(FutoshikiHintKey.NAKED_CONCLUSION, HintArg.Nested(r2c3), HintArg.Number(6)).english())
        assertEquals("this leaves r2c3 as the only place for digit 6 in row 4", text(FutoshikiHintKey.HIDDEN_CONCLUSION, HintArg.Nested(r2c3), HintArg.Number(6), HintArg.Nested(rowFour)).english())
        assertEquals("r2c3 is less than r2c4, so it cannot be 9", text(FutoshikiHintKey.SIGN_BOUNDS_LESS, HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Number(9)).english())
        assertEquals("r2c4 is greater than r2c3, so it cannot be 1", text(FutoshikiHintKey.SIGN_BOUNDS_GREATER, HintArg.Nested(r2c4), HintArg.Nested(r2c3), HintArg.Number(1)).english())
        assertEquals("r2c3 is less than r2c4 (8), so digit 7 is removed from r2c3", lessSingleGiven.english())
        assertEquals("r2c3 is less than r2c4 with maximum candidate 8, so digit 7 is removed from r2c3", lessSingleMax.english())
        assertEquals("r2c3 is less than r2c4 (8), so digits 2 and 5 and 7 are removed from r2c3", lessMultipleGiven.english())
        assertEquals("r2c3 is less than r2c4 with maximum candidate 8, so digits 2 and 5 and 7 are removed from r2c3", lessMultipleMax.english())
        assertEquals("r2c3 is greater than r2c4 (2), so digit 1 is removed from r2c3", greaterSingleGiven.english())
        assertEquals("r2c3 is greater than r2c4 with minimum candidate 2, so digit 1 is removed from r2c3", greaterSingleMin.english())
        assertEquals("r2c3 is greater than r2c4 (2), so digits 2 and 5 and 7 are removed from r2c3", greaterMultipleGiven.english())
        assertEquals("r2c3 is greater than r2c4 with minimum candidate 2, so digits 2 and 5 and 7 are removed from r2c3", greaterMultipleMin.english())
        assertEquals("r2c3 and r2c4 form a naked pair in row 4, so digits 2 and 5 are removed from the other cells in that unit", text(FutoshikiHintKey.NAKED_PAIR, HintArg.Nested(r2c3), HintArg.Nested(r2c4), HintArg.Nested(rowFour), HintArg.Nested(text(FutoshikiHintKey.LIST_AND, HintArg.Number(2), HintArg.Number(5)))).english())
        assertEquals("r2c3; and r2c4", HintText(FutoshikiHintKey.DEDUCTION_JOINER, listOf(HintArg.Nested(r2c3), HintArg.Nested(r2c4))).english())
        assertEquals(
            "r2c3 is less than r2c4 (8), so digit 7 is removed from r2c3; and r2c3 is less than r2c4 (8), so digits 2 and 5 and 7 are removed from r2c3; this leaves r2c3 as the only place for digit 6 in row 4.",
            combined.english(),
        )
    }

    @Test
    fun realNakedSingleHintMatchesItsOriginalSentence() {
        val solution = listOf(
            1, 5, 2, 3, 4,
            5, 1, 3, 4, 2,
            2, 3, 4, 1, 5,
            3, 4, 5, 2, 1,
            4, 2, 1, 5, 3,
        )
        val givens = solution.toMutableList<Int?>().also { it[0] = null }
        val puzzle = FutoshikiPuzzle(
            id = "FU-HINT-TEXT-NAKED",
            size = 5,
            givens = givens,
            horizontalSigns = List(20) { FutoshikiSign.NONE },
            verticalSigns = List(20) { FutoshikiSign.NONE },
            solution = solution,
            pack = Pack.EASY,
            storedGrade = "naked-single:1",
        )

        val step = requireNotNull(FutoshikiTechniqueSolver.nextStep(puzzle, FutoshikiState.initial(puzzle)))
        assertEquals("Only digit 1 fits r1c1.", step.explanation)
    }

    private fun cell(row: Int, column: Int): HintText = text(
        FutoshikiHintKey.CELL_REFERENCE,
        HintArg.Number(row),
        HintArg.Number(column),
    )

    private fun text(key: FutoshikiHintKey, vararg args: HintArg): HintText = HintText(key, args.toList())
}
