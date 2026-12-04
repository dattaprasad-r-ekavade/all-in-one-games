package com.datathecodie.witgrid.engine.minisudoku

import com.datathecodie.witgrid.engine.core.HintKey

/** Stable Mini Sudoku hint IDs shared with the app's explicit resource registry. */
enum class MiniSudokuHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    NAKED_SINGLE("hint_minisudoku_naked_single", "Only digit %1\$s fits %2\$s."),
    HIDDEN_SINGLE("hint_minisudoku_hidden_single", "Digit %1\$s can go in only one cell in %2\$s: %3\$s."),
    NAKED_CONCLUSION("hint_minisudoku_naked_conclusion", "this leaves %1\$s with only digit %2\$s"),
    HIDDEN_CONCLUSION(
        "hint_minisudoku_hidden_conclusion",
        "this leaves %1\$s as the only place for digit %2\$s in %3\$s",
    ),
    MULTI_DEDUCTION_CONCLUSION("hint_minisudoku_multi_deduction_conclusion", "%1\$s; %2\$s."),
    DEDUCTION_JOINER("hint_minisudoku_deduction_joiner", "%1\$s; and %2\$s"),
    LOCKED_BOX_ROW(
        "hint_minisudoku_locked_box_row",
        "digit %1\$s in box %2\$s is confined to row %3\$s, so it is removed from the other cells in that row",
    ),
    LOCKED_BOX_COLUMN(
        "hint_minisudoku_locked_box_column",
        "digit %1\$s in box %2\$s is confined to column %3\$s, so it is removed from the other cells in that column",
    ),
    LOCKED_LINE_BOX(
        "hint_minisudoku_locked_line_box",
        "digit %1\$s in %2\$s is confined to box %3\$s, so it is removed from the other cells in that box",
    ),
    NAKED_PAIR(
        "hint_minisudoku_naked_pair",
        "%1\$s and %2\$s form a naked pair in %3\$s, so digits %4\$s are removed from the other cells in that unit",
    ),
    ROW_LABEL("hint_minisudoku_row_label", "row %1\$s"),
    COLUMN_LABEL("hint_minisudoku_column_label", "column %1\$s"),
    BOX_LABEL("hint_minisudoku_box_label", "box %1\$s"),
    TWO_DIGITS("hint_minisudoku_two_digits", "%1\$s and %2\$s"),
    CELL_REFERENCE("hint_minisudoku_cell_reference", "r%1\$sc%2\$s"),
}
