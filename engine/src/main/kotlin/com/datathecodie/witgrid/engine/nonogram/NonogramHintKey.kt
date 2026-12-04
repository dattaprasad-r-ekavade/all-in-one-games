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
    AND_SEPARATOR("hint_nonogram_and_separator", " and "),
    POSITION("hint_nonogram_position", "%1\$s"),
    POSITIONS_TWO("hint_nonogram_positions_two", "%1\$s and %2\$s"),
    POSITIONS_THREE("hint_nonogram_positions_three", "%1\$s and %2\$s and %3\$s"),
    POSITIONS_FOUR("hint_nonogram_positions_four", "%1\$s and %2\$s and %3\$s and %4\$s"),
    POSITIONS_FIVE("hint_nonogram_positions_five", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s"),
    POSITIONS_SIX("hint_nonogram_positions_six", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s"),
    POSITIONS_SEVEN("hint_nonogram_positions_seven", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s"),
    POSITIONS_EIGHT("hint_nonogram_positions_eight", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s"),
    POSITIONS_NINE("hint_nonogram_positions_nine", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s"),
    POSITIONS_TEN("hint_nonogram_positions_ten", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s"),
    POSITIONS_ELEVEN("hint_nonogram_positions_eleven", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s and %11\$s"),
    POSITIONS_TWELVE("hint_nonogram_positions_twelve", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s and %11\$s and %12\$s"),
    POSITIONS_THIRTEEN("hint_nonogram_positions_thirteen", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s and %11\$s and %12\$s and %13\$s"),
    POSITIONS_FOURTEEN("hint_nonogram_positions_fourteen", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s and %11\$s and %12\$s and %13\$s and %14\$s"),
    POSITIONS_FIFTEEN("hint_nonogram_positions_fifteen", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s and %10\$s and %11\$s and %12\$s and %13\$s and %14\$s and %15\$s");
}
