package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val miniSudokuHintRegistry: Map<String, Int> = mapOf(
    "hint_minisudoku_naked_single" to R.string.hint_minisudoku_naked_single,
    "hint_minisudoku_hidden_single" to R.string.hint_minisudoku_hidden_single,
    "hint_minisudoku_naked_conclusion" to R.string.hint_minisudoku_naked_conclusion,
    "hint_minisudoku_hidden_conclusion" to R.string.hint_minisudoku_hidden_conclusion,
    "hint_minisudoku_multi_deduction_conclusion" to R.string.hint_minisudoku_multi_deduction_conclusion,
    "hint_minisudoku_deduction_joiner" to R.string.hint_minisudoku_deduction_joiner,
    "hint_minisudoku_locked_box_row" to R.string.hint_minisudoku_locked_box_row,
    "hint_minisudoku_locked_box_column" to R.string.hint_minisudoku_locked_box_column,
    "hint_minisudoku_locked_line_box" to R.string.hint_minisudoku_locked_line_box,
    "hint_minisudoku_naked_pair" to R.string.hint_minisudoku_naked_pair,
    "hint_minisudoku_row_label" to R.string.hint_minisudoku_row_label,
    "hint_minisudoku_column_label" to R.string.hint_minisudoku_column_label,
    "hint_minisudoku_box_label" to R.string.hint_minisudoku_box_label,
    "hint_minisudoku_two_digits" to R.string.hint_minisudoku_two_digits,
    "hint_minisudoku_cell_reference" to R.string.hint_minisudoku_cell_reference,
)
internal val miniSudokuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_minisudoku_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_minisudoku_hidden_single,
    Technique("locked-candidates", "Locked candidates", 2) to R.string.hint_technique_minisudoku_locked_candidates,
    Technique("naked-pair", "Naked pair", 3) to R.string.hint_technique_minisudoku_naked_pair,
)
