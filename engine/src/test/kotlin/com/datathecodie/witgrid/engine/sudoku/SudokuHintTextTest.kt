package com.datathecodie.witgrid.engine.sudoku

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SudokuHintTextTest {
    @Test
    fun everyHintShapeRendersThePreviousEnglishSentence() {
        val row = HintText(SudokuHintKey.ROW_LABEL, listOf(HintArg.Number(4)))
        val column = HintText(SudokuHintKey.COLUMN_LABEL, listOf(HintArg.Number(7)))
        val box = HintText(SudokuHintKey.BOX_LABEL, listOf(HintArg.Number(5)))
        val cellA = HintText(
            SudokuHintKey.CELL_REFERENCE,
            listOf(HintArg.Number(2), HintArg.Number(3)),
        )
        val cellB = HintText(
            SudokuHintKey.CELL_REFERENCE,
            listOf(HintArg.Number(2), HintArg.Number(8)),
        )
        val twoDigits = HintText(
            SudokuHintKey.TWO_DIGITS,
            listOf(HintArg.Number(3), HintArg.Number(8)),
        )
        val tripleDigits = HintText(
            SudokuHintKey.TRIPLE_DIGITS,
            listOf(HintArg.Number(2), HintArg.Number(5), HintArg.Number(9)),
        )

        val actual = listOf(
            HintText(SudokuHintKey.NAKED_SINGLE, listOf(HintArg.Number(6), HintArg.Nested(cellA))),
            HintText(
                SudokuHintKey.HIDDEN_SINGLE,
                listOf(HintArg.Number(4), HintArg.Nested(row), HintArg.Nested(cellB)),
            ),
            HintText(
                SudokuHintKey.LOCKED_BOX_ROW,
                listOf(HintArg.Number(7), HintArg.Number(5), HintArg.Number(4)),
            ),
            HintText(
                SudokuHintKey.LOCKED_BOX_COLUMN,
                listOf(HintArg.Number(7), HintArg.Number(5), HintArg.Number(7)),
            ),
            HintText(
                SudokuHintKey.LOCKED_LINE_BOX,
                listOf(HintArg.Number(7), HintArg.Nested(column), HintArg.Number(5)),
            ),
            HintText(
                SudokuHintKey.NAKED_PAIR,
                listOf(HintArg.Nested(cellA), HintArg.Nested(cellB), HintArg.Nested(row), HintArg.Nested(twoDigits)),
            ),
            HintText(
                SudokuHintKey.HIDDEN_PAIR,
                listOf(HintArg.Number(3), HintArg.Number(8), HintArg.Nested(box), HintArg.Nested(cellA), HintArg.Nested(cellB)),
            ),
            HintText(
                SudokuHintKey.NAKED_TRIPLE,
                listOf(
                    HintArg.Nested(cellA),
                    HintArg.Nested(cellB),
                    HintArg.Nested(HintText(SudokuHintKey.CELL_REFERENCE, listOf(HintArg.Number(5), HintArg.Number(1)))),
                    HintArg.Nested(row),
                    HintArg.Nested(tripleDigits),
                ),
            ),
            HintText(
                SudokuHintKey.X_WING,
                listOf(
                    HintArg.Number(9),
                    HintArg.Nested(HintText(SudokuHintKey.ROWS_LABEL)),
                    HintArg.Number(2),
                    HintArg.Number(8),
                    HintArg.Nested(HintText(SudokuHintKey.COLUMNS_LABEL)),
                    HintArg.Number(3),
                    HintArg.Number(6),
                ),
            ),
            HintText(
                SudokuHintKey.MULTI_DEDUCTION_CONCLUSION,
                listOf(
                    HintArg.Joined(
                        listOf(
                            HintText(SudokuHintKey.LOCKED_BOX_ROW, listOf(HintArg.Number(7), HintArg.Number(5), HintArg.Number(4))),
                            HintText(SudokuHintKey.LOCKED_LINE_BOX, listOf(HintArg.Number(2), HintArg.Nested(row), HintArg.Number(5))),
                        ),
                    ),
                    HintArg.Nested(HintText(SudokuHintKey.NAKED_CONCLUSION, listOf(HintArg.Nested(cellA), HintArg.Number(6)))),
                ),
            ),
        ).map(HintText::english)

        assertEquals(
            listOf(
                "Only digit 6 fits r2c3.",
                "Digit 4 can go in only one cell in row 4: r2c8.",
                "digit 7 in box 5 is confined to row 4, so it is removed from the other cells in that row",
                "digit 7 in box 5 is confined to column 7, so it is removed from the other cells in that column",
                "digit 7 in column 7 is confined to box 5, so it is removed from the other cells in that box",
                "r2c3 and r2c8 form a naked pair in row 4, so digits 3 and 8 are removed from the other cells in that unit",
                "digits 3 and 8 form a hidden pair in box 5 at r2c3 and r2c8, so other candidates are removed from those cells",
                "r2c3, r2c8 and r5c1 form a naked triple in row 4, so digits 2, 5 and 9 are removed from the other cells in that unit",
                "digit 9 forms an X-Wing on rows 2 and 8 in columns 3 and 6, so it is removed from the other cells in those columns",
                "digit 7 in box 5 is confined to row 4, so it is removed from the other cells in that row; and digit 2 in row 4 is confined to box 5, so it is removed from the other cells in that box; this leaves r2c3 with only digit 6.",
            ),
            actual,
        )
    }
}
