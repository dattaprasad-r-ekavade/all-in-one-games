package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val futoshikiHintRegistry: Map<String, Int> = mapOf(
    "hint_futoshiki_naked_single" to R.string.hint_futoshiki_naked_single,
    "hint_futoshiki_hidden_single" to R.string.hint_futoshiki_hidden_single,
    "hint_futoshiki_naked_conclusion" to R.string.hint_futoshiki_naked_conclusion,
    "hint_futoshiki_hidden_conclusion" to R.string.hint_futoshiki_hidden_conclusion,
    "hint_futoshiki_multi_conclusion" to R.string.hint_futoshiki_multi_conclusion,
    "hint_futoshiki_sign_bounds_less" to R.string.hint_futoshiki_sign_bounds_less,
    "hint_futoshiki_sign_bounds_greater" to R.string.hint_futoshiki_sign_bounds_greater,
    "hint_futoshiki_sign_chain_less_single_given" to R.string.hint_futoshiki_sign_chain_less_single_given,
    "hint_futoshiki_sign_chain_less_single_max" to R.string.hint_futoshiki_sign_chain_less_single_max,
    "hint_futoshiki_sign_chain_less_multiple_given" to R.string.hint_futoshiki_sign_chain_less_multiple_given,
    "hint_futoshiki_sign_chain_less_multiple_max" to R.string.hint_futoshiki_sign_chain_less_multiple_max,
    "hint_futoshiki_sign_chain_greater_single_given" to R.string.hint_futoshiki_sign_chain_greater_single_given,
    "hint_futoshiki_sign_chain_greater_single_min" to R.string.hint_futoshiki_sign_chain_greater_single_min,
    "hint_futoshiki_sign_chain_greater_multiple_given" to R.string.hint_futoshiki_sign_chain_greater_multiple_given,
    "hint_futoshiki_sign_chain_greater_multiple_min" to R.string.hint_futoshiki_sign_chain_greater_multiple_min,
    "hint_futoshiki_naked_pair" to R.string.hint_futoshiki_naked_pair,
    "hint_futoshiki_row_label" to R.string.hint_futoshiki_row_label,
    "hint_futoshiki_column_label" to R.string.hint_futoshiki_column_label,
    "hint_futoshiki_digit" to R.string.hint_futoshiki_digit,
    "hint_futoshiki_cell_reference" to R.string.hint_futoshiki_cell_reference,
    "hint_futoshiki_list_and" to R.string.hint_futoshiki_list_and,
    "hint_futoshiki_deduction_joiner" to R.string.hint_futoshiki_deduction_joiner,
)
internal val futoshikiTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_futoshiki_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_futoshiki_hidden_single,
    Technique("sign-bounds", "Sign bounds", 2) to R.string.hint_technique_futoshiki_sign_bounds,
    Technique("sign-chains", "Sign chains", 3) to R.string.hint_technique_futoshiki_sign_chains,
    Technique("naked-pair", "Naked pair", 4) to R.string.hint_technique_futoshiki_naked_pair,
)
