package com.datathecodie.witgrid.engine.minisudoku

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MiniSudokuHintTextTest {
    @Test
    fun everyHintShapeRendersThePreviousEnglishSentence() {
        val row = HintText(MiniSudokuHintKey.ROW_LABEL, listOf(HintArg.Number(4)))
        val column = HintText(MiniSudokuHintKey.COLUMN_LABEL, listOf(HintArg.Number(2)))
        val box = HintText(MiniSudokuHintKey.BOX_LABEL, listOf(HintArg.Number(5)))
        val cellA = HintText(
            MiniSudokuHintKey.CELL_REFERENCE,
            listOf(HintArg.Number(2), HintArg.Number(3)),
        )
        val cellB = HintText(
            MiniSudokuHintKey.CELL_REFERENCE,
            listOf(HintArg.Number(2), HintArg.Number(5)),
        )
        val twoDigits = HintText(
            MiniSudokuHintKey.TWO_DIGITS,
            listOf(HintArg.Number(2), HintArg.Number(5)),
        )
        val firstDeduction = HintText(
            MiniSudokuHintKey.LOCKED_BOX_ROW,
            listOf(HintArg.Number(3), HintArg.Number(5), HintArg.Number(4)),
        )
        val secondDeduction = HintText(
            MiniSudokuHintKey.LOCKED_LINE_BOX,
            listOf(HintArg.Number(2), HintArg.Nested(row), HintArg.Number(5)),
        )
        val deductions = HintText(
            MiniSudokuHintKey.DEDUCTION_JOINER,
            listOf(HintArg.Nested(firstDeduction), HintArg.Nested(secondDeduction)),
        )

        val actual = listOf(
            HintText(MiniSudokuHintKey.NAKED_SINGLE, listOf(HintArg.Number(6), HintArg.Nested(cellA))),
            HintText(
                MiniSudokuHintKey.HIDDEN_SINGLE,
                listOf(HintArg.Number(4), HintArg.Nested(row), HintArg.Nested(cellB)),
            ),
            HintText(
                MiniSudokuHintKey.NAKED_CONCLUSION,
                listOf(HintArg.Nested(cellA), HintArg.Number(6)),
            ),
            HintText(
                MiniSudokuHintKey.HIDDEN_CONCLUSION,
                listOf(HintArg.Nested(cellB), HintArg.Number(4), HintArg.Nested(column)),
            ),
            HintText(
                MiniSudokuHintKey.LOCKED_BOX_ROW,
                listOf(HintArg.Number(3), HintArg.Number(5), HintArg.Number(4)),
            ),
            HintText(
                MiniSudokuHintKey.LOCKED_BOX_COLUMN,
                listOf(HintArg.Number(3), HintArg.Number(5), HintArg.Number(2)),
            ),
            HintText(
                MiniSudokuHintKey.LOCKED_LINE_BOX,
                listOf(HintArg.Number(2), HintArg.Nested(row), HintArg.Number(5)),
            ),
            HintText(
                MiniSudokuHintKey.NAKED_PAIR,
                listOf(HintArg.Nested(cellA), HintArg.Nested(cellB), HintArg.Nested(box), HintArg.Nested(twoDigits)),
            ),
            HintText(
                MiniSudokuHintKey.MULTI_DEDUCTION_CONCLUSION,
                listOf(
                    HintArg.Nested(deductions),
                    HintArg.Nested(HintText(MiniSudokuHintKey.NAKED_CONCLUSION, listOf(HintArg.Nested(cellA), HintArg.Number(6)))),
                ),
            ),
        ).map(HintText::english)

        assertEquals(
            listOf(
                "Only digit 6 fits r2c3.",
                "Digit 4 can go in only one cell in row 4: r2c5.",
                "this leaves r2c3 with only digit 6",
                "this leaves r2c5 as the only place for digit 4 in column 2",
                "digit 3 in box 5 is confined to row 4, so it is removed from the other cells in that row",
                "digit 3 in box 5 is confined to column 2, so it is removed from the other cells in that column",
                "digit 2 in row 4 is confined to box 5, so it is removed from the other cells in that box",
                "r2c3 and r2c5 form a naked pair in box 5, so digits 2 and 5 are removed from the other cells in that unit",
                "digit 3 in box 5 is confined to row 4, so it is removed from the other cells in that row; and " +
                    "digit 2 in row 4 is confined to box 5, so it is removed from the other cells in that box; " +
                    "this leaves r2c3 with only digit 6.",
            ),
            actual,
        )
    }

    @Test
    fun realNakedAndHiddenSingleFixturesKeepTheirPreviousSentences() {
        val nakedSinglePuzzle = puzzle(nakedSingleClues, Pack.EASY)
        val nakedSingle = MiniSudokuTechniqueSolver.nextStep(
            nakedSinglePuzzle,
            MiniSudokuState.initial(nakedSinglePuzzle),
        )
        assertEquals("Only digit 4 fits r1c4.", nakedSingle?.explanation)

        val hiddenSinglePuzzle = puzzle(hiddenSingleClues, Pack.MEDIUM)
        var state = MiniSudokuState.initial(hiddenSinglePuzzle)
        var hiddenSingle = MiniSudokuTechniqueSolver.nextStep(hiddenSinglePuzzle, state)
        while (hiddenSingle != null && hiddenSingle.technique != MiniSudokuTechniques.HIDDEN_SINGLE) {
            state = hiddenSingle.moves.fold(state) { current, move -> current.withMove(move) }
            hiddenSingle = MiniSudokuTechniqueSolver.nextStep(hiddenSinglePuzzle, state)
        }
        assertEquals(MiniSudokuTechniques.HIDDEN_SINGLE, hiddenSingle?.technique)
        assertTrue(requireNotNull(hiddenSingle).explanation.startsWith("Digit "))
    }

    private fun puzzle(clueIndices: List<Int>, pack: Pack): MiniSudokuPuzzle {
        val clues = clueIndices.toSet()
        return MiniSudokuPuzzle(
            id = "MS-HINT-TEXT-FIXTURE",
            givens = solution.mapIndexed { index, digit -> if (index in clues) digit else null },
            solution = solution,
            pack = pack,
            storedGrade = "pending",
        )
    }

    private companion object {
        val solution = listOf("123456", "456123", "234561", "561234", "345612", "612345")
            .flatMap { row -> row.map(Char::digitToInt) }

        val nakedSingleClues = listOf(0, 1, 2, 4, 9, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25, 27, 30, 31, 34, 35)
        val hiddenSingleClues = listOf(0, 1, 11, 12, 16, 17, 21, 26, 30, 34)
    }
}
