package com.datathecodie.witgrid.engine.binary

import com.datathecodie.witgrid.engine.core.HintKey

/** Stable Binary hint IDs shared with the app's explicit resource registry. */
enum class BinaryHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    PAIR_CAP(
        "hint_binary_pair_cap",
        "%1\$s has a pair of %2\$s symbols, so the adjacent cell must be %3\$s.",
    ),
    GAP_FILL(
        "hint_binary_gap_fill",
        "%1\$s has two %2\$s symbols around one empty cell, so the middle must be %3\$s.",
    ),
    COUNT_COMPLETION(
        "hint_binary_count_completion",
        "%1\$s already has %2\$s %3\$s symbols, so every empty cell must be %4\$s.",
    ),
    LINE_COMPARISON(
        "hint_binary_line_comparison",
        "%1\$s matches %2\$s except at %3\$s, so its empty cells must use the opposite order to keep lines distinct.",
    ),
    ROW_LABEL("hint_binary_row_label", "Row %1\$s"),
    COLUMN_LABEL("hint_binary_column_label", "Column %1\$s"),
    ROW_POSITIONS("hint_binary_row_positions", "rows %1\$s and %2\$s"),
    COLUMN_POSITIONS("hint_binary_column_positions", "columns %1\$s and %2\$s"),
    SYMBOL_A("hint_binary_symbol_a", "A"),
    SYMBOL_B("hint_binary_symbol_b", "B"),
    SYMBOL_EMPTY("hint_binary_symbol_empty", "an empty"),
}
