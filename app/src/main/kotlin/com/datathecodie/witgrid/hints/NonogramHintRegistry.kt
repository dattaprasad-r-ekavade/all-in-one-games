package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val nonogramHintRegistry: Map<String, Int> = mapOf(
    "hint_nonogram_empty_line" to R.string.hint_nonogram_empty_line,
    "hint_nonogram_overlap" to R.string.hint_nonogram_overlap,
    "hint_nonogram_edge_rule" to R.string.hint_nonogram_edge_rule,
    "hint_nonogram_line_by_line" to R.string.hint_nonogram_line_by_line,
    "hint_nonogram_row" to R.string.hint_nonogram_row,
    "hint_nonogram_column" to R.string.hint_nonogram_column,
    "hint_nonogram_positions_columns" to R.string.hint_nonogram_positions_columns,
    "hint_nonogram_positions_rows" to R.string.hint_nonogram_positions_rows,
    "hint_nonogram_and_separator" to R.string.hint_nonogram_and_separator,
    "hint_nonogram_position" to R.string.hint_nonogram_position,
    "hint_nonogram_positions_two" to R.string.hint_nonogram_positions_two,
    "hint_nonogram_positions_three" to R.string.hint_nonogram_positions_three,
    "hint_nonogram_positions_four" to R.string.hint_nonogram_positions_four,
    "hint_nonogram_positions_five" to R.string.hint_nonogram_positions_five,
    "hint_nonogram_positions_six" to R.string.hint_nonogram_positions_six,
    "hint_nonogram_positions_seven" to R.string.hint_nonogram_positions_seven,
    "hint_nonogram_positions_eight" to R.string.hint_nonogram_positions_eight,
    "hint_nonogram_positions_nine" to R.string.hint_nonogram_positions_nine,
    "hint_nonogram_positions_ten" to R.string.hint_nonogram_positions_ten,
    "hint_nonogram_positions_eleven" to R.string.hint_nonogram_positions_eleven,
    "hint_nonogram_positions_twelve" to R.string.hint_nonogram_positions_twelve,
    "hint_nonogram_positions_thirteen" to R.string.hint_nonogram_positions_thirteen,
    "hint_nonogram_positions_fourteen" to R.string.hint_nonogram_positions_fourteen,
    "hint_nonogram_positions_fifteen" to R.string.hint_nonogram_positions_fifteen,
)

internal val nonogramTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("overlap", "Overlap", 0) to R.string.hint_technique_nonogram_overlap,
    Technique("edge-rules", "Edge rules", 1) to R.string.hint_technique_nonogram_edge_rules,
    Technique("line-by-line", "Line by line", 2) to R.string.hint_technique_nonogram_line_by_line,
)
