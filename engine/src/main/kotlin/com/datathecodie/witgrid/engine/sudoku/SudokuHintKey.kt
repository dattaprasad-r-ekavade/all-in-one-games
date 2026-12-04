package com.datathecodie.witgrid.engine.sudoku

import com.datathecodie.witgrid.engine.core.HintKey

/** Stable Sudoku hint IDs shared with the app's explicit resource registry. */
enum class SudokuHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    NAKED_SINGLE("hint_sudoku_naked_single", "Only digit %1\$s fits %2\$s."),
    HIDDEN_SINGLE("hint_sudoku_hidden_single", "Digit %1\$s can go in only one cell in %2\$s: %3\$s."),
    NAKED_CONCLUSION("hint_sudoku_naked_conclusion", "this leaves %1\$s with only digit %2\$s"),
    HIDDEN_CONCLUSION("hint_sudoku_hidden_conclusion", "this leaves %1\$s as the only place for digit %2\$s in %3\$s"),
    MULTI_DEDUCTION_CONCLUSION("hint_sudoku_multi_deduction_conclusion", "%1\$s; %2\$s."),
    LOCKED_BOX_ROW(
        "hint_sudoku_locked_box_row",
        "digit %1\$s in box %2\$s is confined to row %3\$s, so it is removed from the other cells in that row",
    ),
    LOCKED_BOX_COLUMN(
        "hint_sudoku_locked_box_column",
        "digit %1\$s in box %2\$s is confined to column %3\$s, so it is removed from the other cells in that column",
    ),
    LOCKED_LINE_BOX(
        "hint_sudoku_locked_line_box",
        "digit %1\$s in %2\$s is confined to box %3\$s, so it is removed from the other cells in that box",
    ),
    NAKED_PAIR(
        "hint_sudoku_naked_pair",
        "%1\$s and %2\$s form a naked pair in %3\$s, so digits %4\$s are removed from the other cells in that unit",
    ),
    HIDDEN_PAIR(
        "hint_sudoku_hidden_pair",
        "digits %1\$s and %2\$s form a hidden pair in %3\$s at %4\$s and %5\$s, so other candidates are removed from those cells",
    ),
    NAKED_TRIPLE(
        "hint_sudoku_naked_triple",
        "%1\$s, %2\$s and %3\$s form a naked triple in %4\$s, so digits %5\$s are removed from the other cells in that unit",
    ),
    X_WING(
        "hint_sudoku_x_wing",
        "digit %1\$s forms an X-Wing on %2\$s %3\$s and %4\$s in %5\$s %6\$s and %7\$s, so it is removed from the other cells in those %5\$s",
    ),
    ROW_LABEL("hint_sudoku_row_label", "row %1\$s"),
    COLUMN_LABEL("hint_sudoku_column_label", "column %1\$s"),
    BOX_LABEL("hint_sudoku_box_label", "box %1\$s"),
    TWO_DIGITS("hint_sudoku_two_digits", "%1\$s and %2\$s"),
    TRIPLE_DIGITS("hint_sudoku_triple_digits", "%1\$s, %2\$s and %3\$s"),
    ROWS_LABEL("hint_sudoku_rows_label", "rows"),
    COLUMNS_LABEL("hint_sudoku_columns_label", "columns"),
    CELL_REFERENCE("hint_sudoku_cell_reference", "r%1\$sc%2\$s"),
}
