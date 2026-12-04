package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val sudokuHintRegistry: Map<String, Int> = mapOf(
    "hint_sudoku_naked_single" to R.string.hint_sudoku_naked_single,
    "hint_sudoku_hidden_single" to R.string.hint_sudoku_hidden_single,
    "hint_sudoku_naked_conclusion" to R.string.hint_sudoku_naked_conclusion,
    "hint_sudoku_hidden_conclusion" to R.string.hint_sudoku_hidden_conclusion,
    "hint_sudoku_multi_deduction_conclusion" to R.string.hint_sudoku_multi_deduction_conclusion,
    "hint_sudoku_locked_box_row" to R.string.hint_sudoku_locked_box_row,
    "hint_sudoku_locked_box_column" to R.string.hint_sudoku_locked_box_column,
    "hint_sudoku_locked_line_box" to R.string.hint_sudoku_locked_line_box,
    "hint_sudoku_naked_pair" to R.string.hint_sudoku_naked_pair,
    "hint_sudoku_hidden_pair" to R.string.hint_sudoku_hidden_pair,
    "hint_sudoku_naked_triple" to R.string.hint_sudoku_naked_triple,
    "hint_sudoku_x_wing" to R.string.hint_sudoku_x_wing,
    "hint_sudoku_row_label" to R.string.hint_sudoku_row_label,
    "hint_sudoku_column_label" to R.string.hint_sudoku_column_label,
    "hint_sudoku_box_label" to R.string.hint_sudoku_box_label,
    "hint_sudoku_two_digits" to R.string.hint_sudoku_two_digits,
    "hint_sudoku_triple_digits" to R.string.hint_sudoku_triple_digits,
    "hint_sudoku_rows_label" to R.string.hint_sudoku_rows_label,
    "hint_sudoku_columns_label" to R.string.hint_sudoku_columns_label,
    "hint_sudoku_cell_reference" to R.string.hint_sudoku_cell_reference,
)
internal val sudokuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_sudoku_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_sudoku_hidden_single,
    Technique("locked-candidates", "Locked candidates", 2) to R.string.hint_technique_sudoku_locked_candidates,
    Technique("naked-pair", "Naked pair", 3) to R.string.hint_technique_sudoku_naked_pair,
    Technique("hidden-pair", "Hidden pair", 4) to R.string.hint_technique_sudoku_hidden_pair,
    Technique("naked-triple", "Naked triple", 5) to R.string.hint_technique_sudoku_naked_triple,
    Technique("x-wing", "X-Wing", 6) to R.string.hint_technique_sudoku_x_wing,
)
