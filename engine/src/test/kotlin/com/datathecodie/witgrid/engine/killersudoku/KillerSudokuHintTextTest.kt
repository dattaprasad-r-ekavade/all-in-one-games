package com.datathecodie.witgrid.engine.killersudoku

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KillerSudokuHintTextTest {
    @Test
    fun templatesRenderThePreviousEnglishSentences() {
        val cell = HintText(KillerSudokuHintKey.CELL_REFERENCE, listOf(HintArg.Number(2), HintArg.Number(4)))
        val otherCell = HintText(KillerSudokuHintKey.CELL_REFERENCE, listOf(HintArg.Number(3), HintArg.Number(5)))
        val row = HintText(KillerSudokuHintKey.ROW, listOf(HintArg.Number(2)))
        val twoCellCage = HintText(
            KillerSudokuHintKey.CAGE,
            listOf(HintArg.Nested(HintText(KillerSudokuHintKey.LIST_DASH, listOf(HintArg.Nested(cell), HintArg.Nested(otherCell))))),
        )
        val firstDigit = HintText(KillerSudokuHintKey.DIGIT, listOf(HintArg.Number(1)))
        val secondDigit = HintText(KillerSudokuHintKey.DIGIT, listOf(HintArg.Number(2)))
        val thirdDigit = HintText(KillerSudokuHintKey.DIGIT, listOf(HintArg.Number(3)))
        fun nested(text: HintText) = HintArg.Nested(text)
        fun number(value: Int) = HintArg.Number(value)
        val digits = HintText(
            KillerSudokuHintKey.LIST_AND,
            listOf(
                HintArg.Nested(HintText(KillerSudokuHintKey.LIST_COMMA_PREFIX, listOf(HintArg.Nested(firstDigit), HintArg.Nested(secondDigit)))),
                HintArg.Nested(thirdDigit),
            ),
        )

        assertEquals("Only digit 7 fits r2c4.", HintText(KillerSudokuHintKey.NAKED_SINGLE, listOf(HintArg.Number(7), HintArg.Nested(cell))).english())
        assertEquals("Digit 7 can go in only one cell in row 2: r2c4.", HintText(KillerSudokuHintKey.HIDDEN_SINGLE, listOf(HintArg.Number(7), HintArg.Nested(row), HintArg.Nested(cell))).english())
        assertEquals("Cage r2c4 has sum 7, so r2c4 must be 7.", HintText(KillerSudokuHintKey.CAGE_DIRECT_SINGLE, listOf(HintArg.Nested(cell), HintArg.Number(7), HintArg.Number(7))).english())
        assertEquals("cage r2c4-r3c5 sums to 16 with 9 already placed, so r2c4 must be 7.", HintText(KillerSudokuHintKey.CAGE_DIRECT_MULTI, listOf(HintArg.Nested(twoCellCage), HintArg.Number(16), HintArg.Number(9), HintArg.Nested(cell), HintArg.Number(7))).english())
        assertEquals("cage r2c4-r3c5 leaves only digit 7 for r2c4", HintText(KillerSudokuHintKey.CAGE_SINGLE, listOf(HintArg.Nested(twoCellCage), HintArg.Number(7), HintArg.Nested(cell))).english())
        assertEquals("cage r2c4-r3c5 with remaining sum 7 restricts r2c4 to digits 1 and 2", HintText(KillerSudokuHintKey.CAGE_RESTRICT_ONE, listOf(HintArg.Nested(twoCellCage), HintArg.Number(7), HintArg.Nested(cell), HintArg.Nested(HintText(KillerSudokuHintKey.LIST_AND, listOf(HintArg.Nested(firstDigit), HintArg.Nested(secondDigit)))))).english())
        assertEquals("cage r2c4-r3c5 with remaining sum 7 eliminates digit 1 from r2c4 and r3c5", HintText(KillerSudokuHintKey.CAGE_ELIMINATE, listOf(nested(twoCellCage), number(7), nested(HintText(KillerSudokuHintKey.NOUN_DIGIT)), nested(firstDigit), nested(HintText(KillerSudokuHintKey.LIST_AND, listOf(nested(cell), nested(otherCell)))))).english())
        assertEquals("digit 1 must appear in cage r2c4-r3c5 within row 2, so it is removed from the other cells in row 2", HintText(KillerSudokuHintKey.CAGE_LOCKED, listOf(nested(HintText(KillerSudokuHintKey.NOUN_DIGIT)), nested(firstDigit), nested(twoCellCage), nested(row), nested(HintText(KillerSudokuHintKey.PRONOUN_IT_IS)), nested(row))).english())
        assertEquals("the 45 rule on row 2 forces r2c4 to be 7", HintText(KillerSudokuHintKey.RULE45_FORCE, listOf(HintArg.Nested(row), HintArg.Nested(cell), HintArg.Number(7))).english())
        assertEquals("By the 45 rule on row 2, r2c4 must be 7.", HintText(KillerSudokuHintKey.RULE45_DIRECT, listOf(nested(row), nested(cell), number(7))).english())
        assertEquals("By the 45 rule on row 2, outie r2c4 must be 7.", HintText(KillerSudokuHintKey.RULE45_DIRECT_OUTIE, listOf(nested(row), nested(cell), number(7))).english())
        assertEquals("digit 1 in box 2 is confined to row 2, so it is removed from the other cells in that row", HintText(KillerSudokuHintKey.LOCKED_ROW, listOf(HintArg.Number(1), HintArg.Number(2), HintArg.Number(2))).english())
        assertEquals("r2c4 and r3c5 form a naked pair in row 2, so digits 1 and 2 are removed from the other cells in that unit", HintText(KillerSudokuHintKey.NAKED_PAIR, listOf(HintArg.Nested(cell), HintArg.Nested(otherCell), HintArg.Nested(row), HintArg.Nested(HintText(KillerSudokuHintKey.LIST_AND, listOf(HintArg.Nested(firstDigit), HintArg.Nested(secondDigit)))))).english())
        assertEquals("the innie/outie rule on row 2 forces outie r2c4 to be 7", HintText(KillerSudokuHintKey.INNIE_OUTIE_OUTIE, listOf(HintArg.Nested(row), HintArg.Nested(cell), HintArg.Number(7))).english())
        assertEquals("By the innie/outie rule on row 2, r2c4 must be 7.", HintText(KillerSudokuHintKey.INNIE_DIRECT, listOf(nested(row), nested(cell), number(7))).english())
        assertEquals("in row 2, r2c4 minus r3c5 must equal 2", HintText(KillerSudokuHintKey.INNIE_OUTIE_DIFF, listOf(nested(row), nested(cell), nested(otherCell), number(2))).english())
        assertEquals("the innies r2c4-r3c5 in rows 2 and 3 sum to 16 and restrict r2c4 to digits 1 and 2", HintText(KillerSudokuHintKey.SUM_RESTRICT_ONE, listOf(HintArg.Nested(HintText(KillerSudokuHintKey.INNIES, listOf(HintArg.Nested(HintText(KillerSudokuHintKey.LIST_DASH, listOf(HintArg.Nested(cell), HintArg.Nested(otherCell)))), HintArg.Nested(HintText(KillerSudokuHintKey.ROWS_TWO, listOf(HintArg.Number(2), HintArg.Number(3)))))), HintArg.Number(16), HintArg.Nested(cell), HintArg.Nested(HintText(KillerSudokuHintKey.LIST_AND, listOf(HintArg.Nested(firstDigit), HintArg.Nested(secondDigit)))))).english())
        assertEquals("digits 1, 2 and 3", digits.english())
        assertEquals("digits 1 and 2 form a hidden pair in row 2 at r2c4 and r3c5, so other candidates are removed from those cells", HintText(KillerSudokuHintKey.HIDDEN_PAIR, listOf(number(1), number(2), nested(row), nested(cell), nested(otherCell))).english())
        assertEquals("r2c4, r3c5 and r2c4 form a naked triple in row 2, so digits 1 and 2 are removed from the other cells in that unit", HintText(KillerSudokuHintKey.NAKED_TRIPLE, listOf(nested(cell), nested(otherCell), nested(cell), nested(row), nested(HintText(KillerSudokuHintKey.LIST_AND, listOf(nested(firstDigit), nested(secondDigit)))))).english())
        assertEquals("digit 1 forms an X-Wing on rows 2 and 3 in columns 4 and 5, so it is removed from the other cells in those columns", HintText(KillerSudokuHintKey.X_WING, listOf(number(1), nested(HintText(KillerSudokuHintKey.LINE_ROWS)), number(2), number(3), nested(HintText(KillerSudokuHintKey.LINE_COLUMNS)), number(4), number(5))).english())
        assertEquals("r2c4; and r3c5", HintText(KillerSudokuHintKey.CHAIN_JOINER, listOf(HintArg.Nested(cell), HintArg.Nested(otherCell))).english())
        assertEquals("Digit 7 can go in only one cell in row 2: r2c4; this leaves r2c4 as the only place for digit 7 in row 2.", HintText(
            KillerSudokuHintKey.CHAIN,
            listOf(
                HintArg.Nested(HintText(KillerSudokuHintKey.HIDDEN_SINGLE, listOf(HintArg.Number(7), HintArg.Nested(row), HintArg.Nested(cell)))),
                HintArg.Nested(HintText(KillerSudokuHintKey.CONCLUSION_HIDDEN, listOf(HintArg.Nested(cell), HintArg.Number(7), HintArg.Nested(row)))),
            ),
        ).english())
    }
}
