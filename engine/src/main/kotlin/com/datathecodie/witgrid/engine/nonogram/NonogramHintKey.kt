package com.datathecodie.witgrid.engine.nonogram

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class NonogramHintKey(override val id: String, override val english: String) : HintKey {
    EMPTY_LINE("hint_nonogram_empty_line", "%1\$s has no filled runs, so every cell must be crossed."),
    OVERLAP("hint_nonogram_overlap", "Every placement of the runs in %1\$s fills %2\$s, so the overlap must be filled."),
    EDGE_RULE("hint_nonogram_edge_rule", "A completed run on %1\$s fixes its neighboring empty cells as crossed."),
    LINE_BY_LINE("hint_nonogram_line_by_line", "The remaining valid placements on %1\$s force the highlighted cells to match their clues."),
    ROW("hint_nonogram_row", "Row %1\$s"),
    COLUMN("hint_nonogram_column", "Column %1\$s"),
    POSITIONS_COLUMNS("hint_nonogram_positions_columns", "columns %1\$s"),
    POSITIONS_ROWS("hint_nonogram_positions_rows", "rows %1\$s"),
    AND_SEPARATOR("hint_nonogram_and_separator", " and ");
}
