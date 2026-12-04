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
)

internal val nonogramTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("overlap", "Overlap", 0) to R.string.hint_technique_nonogram_overlap,
    Technique("edge-rules", "Edge rules", 1) to R.string.hint_technique_nonogram_edge_rules,
    Technique("line-by-line", "Line by line", 2) to R.string.hint_technique_nonogram_line_by_line,
)
