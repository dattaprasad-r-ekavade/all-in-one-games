package com.datathecodie.witgrid.engine.skyscrapers

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SkyscrapersHintTextTest {

    @Test
    fun everyHintTemplateRendersItsExactEnglishSentenceShape() {
        val edgeOne = text(
            SkyscrapersHintKey.EDGE_ONE,
            HintArg.Number(1), text(SkyscrapersHintKey.TOP_EDGE), text(SkyscrapersHintKey.COLUMN_LABEL, HintArg.Number(2)),
            text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(1), HintArg.Number(2)), HintArg.Number(4),
        )
        assertEquals("Clue 1 on the top edge of column 2 means r1c2 must be building 4.", edgeOne.english())

        val edgeMaximum = text(
            SkyscrapersHintKey.EDGE_MAX,
            HintArg.Number(4), text(SkyscrapersHintKey.BOTTOM_EDGE), text(SkyscrapersHintKey.ROW_LABEL, HintArg.Number(3)),
            text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(3), HintArg.Number(1)), HintArg.Number(1),
        )
        assertEquals(
            "Clue 4 on the bottom edge of row 3 means buildings must increase in order, so r3c1 must be 1.",
            edgeMaximum.english(),
        )
        assertEquals("Only building 2 fits r1c3.", text(
            SkyscrapersHintKey.NAKED_SINGLE,
            HintArg.Number(2), text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(1), HintArg.Number(3)),
        ).english())
        assertEquals("Building 3 can go in only one cell in column 2: r4c2.", text(
            SkyscrapersHintKey.HIDDEN_SINGLE,
            HintArg.Number(3), text(SkyscrapersHintKey.COLUMN_LABEL, HintArg.Number(2)),
            text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(4), HintArg.Number(2)),
        ).english())

        val cell = text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(2), HintArg.Number(4))
        val row = text(SkyscrapersHintKey.ROW_LABEL, HintArg.Number(2))
        val heightReason = text(
            SkyscrapersHintKey.HEIGHT_CLUE_REASON,
            HintArg.Number(3), text(SkyscrapersHintKey.LEFT_EDGE), row, cell, HintArg.Number(2),
        )
        assertEquals("clue 3 on the left edge of row 2 requires at least 3 visible buildings, so r2c4 cannot exceed 2", heightReason.english())
        val heightReasonCapitalized = text(
            SkyscrapersHintKey.HEIGHT_CLUE_REASON_CAPITALIZED,
            HintArg.Number(3), text(SkyscrapersHintKey.LEFT_EDGE), row, cell, HintArg.Number(2),
        )
        val conclusion = text(SkyscrapersHintKey.CONCLUSION_FRAGMENT, cell, HintArg.Number(2))
        assertEquals("Clue 3 on the left edge of row 2 requires at least 3 visible buildings, so r2c4 cannot exceed 2", heightReasonCapitalized.english())
        assertEquals("this leaves r2c4 with only building 2", conclusion.english())
        assertEquals("Clue 3 on the left edge of row 2 requires at least 3 visible buildings, so r2c4 cannot exceed 2; this leaves r2c4 with only building 2.", text(
            SkyscrapersHintKey.HEIGHT_FINAL_ONE, heightReasonCapitalized, conclusion,
        ).english())
        val secondReason = text(
            SkyscrapersHintKey.HEIGHT_CLUE_REASON,
            HintArg.Number(2), text(SkyscrapersHintKey.TOP_EDGE), text(SkyscrapersHintKey.COLUMN_LABEL, HintArg.Number(4)), cell,
            HintArg.Number(3),
        )
        val deductions = text(SkyscrapersHintKey.LIST_SEMICOLON_AND, heightReason, secondReason)
        assertEquals("clue 3 on the left edge of row 2 requires at least 3 visible buildings, so r2c4 cannot exceed 2; and clue 2 on the top edge of column 4 requires at least 2 visible buildings, so r2c4 cannot exceed 3", deductions.english())
        assertEquals("Clue 3 on the left edge of row 2 requires at least 3 visible buildings, so r2c4 cannot exceed 2; and clue 2 on the top edge of column 4 requires at least 2 visible buildings, so r2c4 cannot exceed 3; this leaves r2c4 with only building 2.", text(
            SkyscrapersHintKey.HEIGHT_FINAL_MANY, heightReasonCapitalized, secondReason, conclusion,
        ).english())
        assertEquals("the right clue 2", text(
            SkyscrapersHintKey.CLUE_LABEL, text(SkyscrapersHintKey.RIGHT_EDGE), HintArg.Number(2),
        ).english())
        assertEquals("2 or 4", text(SkyscrapersHintKey.HEIGHT_OR, HintArg.Number(2), HintArg.Number(4)).english())
        assertEquals("2 at r2c4", text(SkyscrapersHintKey.RULED_OUT_HEIGHT, text(SkyscrapersHintKey.NUMBER, HintArg.Number(2)), cell).english())
        val clues = text(SkyscrapersHintKey.LIST_AND,
            text(SkyscrapersHintKey.CLUE_LABEL, text(SkyscrapersHintKey.LEFT_EDGE), HintArg.Number(3)),
            text(SkyscrapersHintKey.CLUE_LABEL, text(SkyscrapersHintKey.RIGHT_EDGE), HintArg.Number(2)),
        )
        val removals = text(SkyscrapersHintKey.LIST_COMMA,
            text(SkyscrapersHintKey.RULED_OUT_HEIGHT, text(SkyscrapersHintKey.NUMBER, HintArg.Number(2)), cell),
            text(SkyscrapersHintKey.RULED_OUT_HEIGHT, text(SkyscrapersHintKey.NUMBER, HintArg.Number(4)), text(SkyscrapersHintKey.CELL_LABEL, HintArg.Number(2), HintArg.Number(1))),
        )
        val permutation = text(SkyscrapersHintKey.PERMUTATION_REASON, clues, row, removals)
        assertEquals("checking the left clue 3 and the right clue 2 on row 2 against the remaining candidates rules out 2 at r2c4, 4 at r2c1", permutation.english())
        assertEquals("Checking the left clue 3 and the right clue 2 on row 2 against the remaining candidates rules out 2 at r2c4, 4 at r2c1", text(
            SkyscrapersHintKey.PERMUTATION_REASON_CAPITALIZED, clues, row, removals,
        ).english())
        assertEquals("this leaves r2c4 as the only place for building 2 in row 2", text(
            SkyscrapersHintKey.HIDDEN_CONCLUSION_FRAGMENT, cell, HintArg.Number(2), row,
        ).english())
    }

    @Test
    fun actualSolverHintRetainsThePreviousEnglishCopy() {
        val puzzle = SkyscrapersPuzzle(
            id = "SK-HINT-TEXT-TEST",
            size = 4,
            topClues = listOf(4, null, null, null),
            bottomClues = listOf(null, null, null, null),
            leftClues = listOf(null, null, null, null),
            rightClues = listOf(null, null, null, null),
            solution = SkyscrapersTechniqueSolverTest.solution4,
            pack = Pack.EASY,
            storedGrade = "pending",
        )
        val step = requireNotNull(SkyscrapersTechniqueSolver.nextStep(puzzle, SkyscrapersState.initial(puzzle)))

        assertEquals(
            "Clue 4 on the top edge of column 1 means buildings must increase in order, so r1c1 must be 1.",
            step.explanation,
        )
    }

    private fun text(key: SkyscrapersHintKey, vararg args: Any): HintText = HintText(
        key,
        args.map { arg -> if (arg is HintArg) arg else HintArg.Nested(arg as HintText) },
    )
}
