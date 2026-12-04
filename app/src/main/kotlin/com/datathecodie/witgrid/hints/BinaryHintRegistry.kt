package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.binary.BinaryHintKey
import com.datathecodie.witgrid.engine.core.Technique

internal val binaryHintRegistry: Map<String, Int> = mapOf(
    BinaryHintKey.PAIR_CAP.id to R.string.hint_binary_pair_cap,
    BinaryHintKey.GAP_FILL.id to R.string.hint_binary_gap_fill,
    BinaryHintKey.COUNT_COMPLETION.id to R.string.hint_binary_count_completion,
    BinaryHintKey.LINE_COMPARISON.id to R.string.hint_binary_line_comparison,
    BinaryHintKey.ROW_LABEL.id to R.string.hint_binary_row_label,
    BinaryHintKey.COLUMN_LABEL.id to R.string.hint_binary_column_label,
    BinaryHintKey.ROW_POSITIONS.id to R.string.hint_binary_row_positions,
    BinaryHintKey.COLUMN_POSITIONS.id to R.string.hint_binary_column_positions,
    BinaryHintKey.SYMBOL_A.id to R.string.hint_binary_symbol_a,
    BinaryHintKey.SYMBOL_B.id to R.string.hint_binary_symbol_b,
    BinaryHintKey.SYMBOL_EMPTY.id to R.string.hint_binary_symbol_empty,
)

internal val binaryTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("pair-cap", "Pair cap", 0) to R.string.hint_technique_binary_pair_cap,
    Technique("gap-fill", "Gap fill", 1) to R.string.hint_technique_binary_gap_fill,
    Technique("count-completion", "Count completion", 2) to R.string.hint_technique_binary_count_completion,
    Technique("line-comparison", "Row and column comparison", 3) to R.string.hint_technique_binary_line_comparison,
)
