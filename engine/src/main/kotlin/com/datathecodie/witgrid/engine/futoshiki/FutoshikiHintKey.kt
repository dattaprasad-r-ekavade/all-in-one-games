package com.datathecodie.witgrid.engine.futoshiki

import com.datathecodie.witgrid.engine.core.HintKey

/** Stable Futoshiki hint IDs shared with the app's explicit resource registry. */
enum class FutoshikiHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    NAKED_SINGLE("hint_futoshiki_naked_single", "Only digit %1\$s fits %2\$s."),
    HIDDEN_SINGLE("hint_futoshiki_hidden_single", "Digit %1\$s can go in only one cell in %2\$s: %3\$s."),
    NAKED_CONCLUSION("hint_futoshiki_naked_conclusion", "this leaves %1\$s with only digit %2\$s"),
    HIDDEN_CONCLUSION("hint_futoshiki_hidden_conclusion", "this leaves %1\$s as the only place for digit %2\$s in %3\$s"),
    MULTI_CONCLUSION("hint_futoshiki_multi_conclusion", "%1\$s; %2\$s."),
    SIGN_BOUNDS_LESS("hint_futoshiki_sign_bounds_less", "%1\$s is less than %2\$s, so it cannot be %3\$s"),
    SIGN_BOUNDS_GREATER("hint_futoshiki_sign_bounds_greater", "%1\$s is greater than %2\$s, so it cannot be %3\$s"),
    SIGN_CHAIN_LESS_SINGLE_GIVEN(
        "hint_futoshiki_sign_chain_less_single_given",
        "%1\$s is less than %2\$s (%3\$s), so digit %4\$s is removed from %1\$s",
    ),
    SIGN_CHAIN_LESS_SINGLE_MAX(
        "hint_futoshiki_sign_chain_less_single_max",
        "%1\$s is less than %2\$s with maximum candidate %3\$s, so digit %4\$s is removed from %1\$s",
    ),
    SIGN_CHAIN_LESS_MULTIPLE_GIVEN(
        "hint_futoshiki_sign_chain_less_multiple_given",
        "%1\$s is less than %2\$s (%3\$s), so digits %4\$s are removed from %1\$s",
    ),
    SIGN_CHAIN_LESS_MULTIPLE_MAX(
        "hint_futoshiki_sign_chain_less_multiple_max",
        "%1\$s is less than %2\$s with maximum candidate %3\$s, so digits %4\$s are removed from %1\$s",
    ),
    SIGN_CHAIN_GREATER_SINGLE_GIVEN(
        "hint_futoshiki_sign_chain_greater_single_given",
        "%1\$s is greater than %2\$s (%3\$s), so digit %4\$s is removed from %1\$s",
    ),
    SIGN_CHAIN_GREATER_SINGLE_MIN(
        "hint_futoshiki_sign_chain_greater_single_min",
        "%1\$s is greater than %2\$s with minimum candidate %3\$s, so digit %4\$s is removed from %1\$s",
    ),
    SIGN_CHAIN_GREATER_MULTIPLE_GIVEN(
        "hint_futoshiki_sign_chain_greater_multiple_given",
        "%1\$s is greater than %2\$s (%3\$s), so digits %4\$s are removed from %1\$s",
    ),
    SIGN_CHAIN_GREATER_MULTIPLE_MIN(
        "hint_futoshiki_sign_chain_greater_multiple_min",
        "%1\$s is greater than %2\$s with minimum candidate %3\$s, so digits %4\$s are removed from %1\$s",
    ),
    NAKED_PAIR(
        "hint_futoshiki_naked_pair",
        "%1\$s and %2\$s form a naked pair in %3\$s, so digits %4\$s are removed from the other cells in that unit",
    ),
    ROW_LABEL("hint_futoshiki_row_label", "row %1\$s"),
    COLUMN_LABEL("hint_futoshiki_column_label", "column %1\$s"),
    DIGIT("hint_futoshiki_digit", "%1\$s"),
    CELL_REFERENCE("hint_futoshiki_cell_reference", "r%1\$sc%2\$s"),
    LIST_AND("hint_futoshiki_list_and", "%1\$s and %2\$s"),
    DEDUCTION_JOINER("hint_futoshiki_deduction_joiner", "%1\$s; and %2\$s"),
}
