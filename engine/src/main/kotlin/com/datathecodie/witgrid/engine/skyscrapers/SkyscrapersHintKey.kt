package com.datathecodie.witgrid.engine.skyscrapers

import com.datathecodie.witgrid.engine.core.HintKey

/** Stable, translatable message templates used by Skyscrapers deductions. */
enum class SkyscrapersHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    EDGE_ONE(
        "hint_skyscrapers_edge_one",
        "Clue %1\$s on the %2\$s edge of %3\$s means %4\$s must be building %5\$s.",
    ),
    EDGE_MAX(
        "hint_skyscrapers_edge_max",
        "Clue %1\$s on the %2\$s edge of %3\$s means buildings must increase in order, so %4\$s must be %5\$s.",
    ),
    TOP_EDGE("hint_skyscrapers_top_edge", "top"),
    BOTTOM_EDGE("hint_skyscrapers_bottom_edge", "bottom"),
    LEFT_EDGE("hint_skyscrapers_left_edge", "left"),
    RIGHT_EDGE("hint_skyscrapers_right_edge", "right"),
    ROW_LABEL("hint_skyscrapers_row_label", "row %1\$s"),
    COLUMN_LABEL("hint_skyscrapers_column_label", "column %1\$s"),
    CELL_LABEL("hint_skyscrapers_cell_label", "r%1\$sc%2\$s"),
    NAKED_SINGLE("hint_skyscrapers_naked_single", "Only building %1\$s fits %2\$s."),
    HIDDEN_SINGLE(
        "hint_skyscrapers_hidden_single",
        "Building %1\$s can go in only one cell in %2\$s: %3\$s.",
    ),
    HEIGHT_CLUE_REASON(
        "hint_skyscrapers_height_clue_reason",
        "clue %1\$s on the %2\$s edge of %3\$s requires at least %1\$s visible buildings, so %4\$s cannot exceed %5\$s",
    ),
    HEIGHT_CLUE_REASON_CAPITALIZED(
        "hint_skyscrapers_height_clue_reason_capitalized",
        "Clue %1\$s on the %2\$s edge of %3\$s requires at least %1\$s visible buildings, so %4\$s cannot exceed %5\$s",
    ),
    PERMUTATION_REASON(
        "hint_skyscrapers_permutation_reason",
        "checking %1\$s on %2\$s against the remaining candidates rules out %3\$s",
    ),
    PERMUTATION_REASON_CAPITALIZED(
        "hint_skyscrapers_permutation_reason_capitalized",
        "Checking %1\$s on %2\$s against the remaining candidates rules out %3\$s",
    ),
    CLUE_LABEL("hint_skyscrapers_clue_label", "the %1\$s clue %2\$s"),
    RULED_OUT_HEIGHT("hint_skyscrapers_ruled_out_height", "%1\$s at %2\$s"),
    NUMBER("hint_skyscrapers_number", "%1\$s"),
    HEIGHT_OR("hint_skyscrapers_height_or", "%1\$s or %2\$s"),
    LIST_COMMA("hint_skyscrapers_list_comma", "%1\$s, %2\$s"),
    LIST_AND("hint_skyscrapers_list_and", "%1\$s and %2\$s"),
    LIST_SEMICOLON_AND("hint_skyscrapers_list_semicolon_and", "%1\$s; and %2\$s"),
    HEIGHT_FINAL_ONE("hint_skyscrapers_height_final_one", "%1\$s; %2\$s."),
    HEIGHT_FINAL_MANY(
        "hint_skyscrapers_height_final_many",
        "%1\$s; and %2\$s; %3\$s.",
    ),
    CONCLUSION_FRAGMENT(
        "hint_skyscrapers_conclusion_fragment",
        "this leaves %1\$s with only building %2\$s",
    ),
    HIDDEN_CONCLUSION_FRAGMENT(
        "hint_skyscrapers_hidden_conclusion_fragment",
        "this leaves %1\$s as the only place for building %2\$s in %3\$s",
    ),
}
