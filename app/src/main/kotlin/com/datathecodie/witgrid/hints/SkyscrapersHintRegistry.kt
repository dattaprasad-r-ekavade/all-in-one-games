package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersHintKey

internal val skyscrapersHintRegistry: Map<String, Int> = mapOf(
    SkyscrapersHintKey.EDGE_ONE.id to R.string.hint_skyscrapers_edge_one,
    SkyscrapersHintKey.EDGE_MAX.id to R.string.hint_skyscrapers_edge_max,
    SkyscrapersHintKey.TOP_EDGE.id to R.string.hint_skyscrapers_top_edge,
    SkyscrapersHintKey.BOTTOM_EDGE.id to R.string.hint_skyscrapers_bottom_edge,
    SkyscrapersHintKey.LEFT_EDGE.id to R.string.hint_skyscrapers_left_edge,
    SkyscrapersHintKey.RIGHT_EDGE.id to R.string.hint_skyscrapers_right_edge,
    SkyscrapersHintKey.ROW_LABEL.id to R.string.hint_skyscrapers_row_label,
    SkyscrapersHintKey.COLUMN_LABEL.id to R.string.hint_skyscrapers_column_label,
    SkyscrapersHintKey.CELL_LABEL.id to R.string.hint_skyscrapers_cell_label,
    SkyscrapersHintKey.NAKED_SINGLE.id to R.string.hint_skyscrapers_naked_single,
    SkyscrapersHintKey.HIDDEN_SINGLE.id to R.string.hint_skyscrapers_hidden_single,
    SkyscrapersHintKey.HEIGHT_CLUE_REASON.id to R.string.hint_skyscrapers_height_clue_reason,
    SkyscrapersHintKey.HEIGHT_CLUE_REASON_CAPITALIZED.id to R.string.hint_skyscrapers_height_clue_reason_capitalized,
    SkyscrapersHintKey.PERMUTATION_REASON.id to R.string.hint_skyscrapers_permutation_reason,
    SkyscrapersHintKey.PERMUTATION_REASON_CAPITALIZED.id to R.string.hint_skyscrapers_permutation_reason_capitalized,
    SkyscrapersHintKey.CLUE_LABEL.id to R.string.hint_skyscrapers_clue_label,
    SkyscrapersHintKey.RULED_OUT_HEIGHT.id to R.string.hint_skyscrapers_ruled_out_height,
    SkyscrapersHintKey.HEIGHT_OR.id to R.string.hint_skyscrapers_height_or,
    SkyscrapersHintKey.LIST_COMMA.id to R.string.hint_skyscrapers_list_comma,
    SkyscrapersHintKey.LIST_AND.id to R.string.hint_skyscrapers_list_and,
    SkyscrapersHintKey.LIST_SEMICOLON_AND.id to R.string.hint_skyscrapers_list_semicolon_and,
    SkyscrapersHintKey.HEIGHT_FINAL_ONE.id to R.string.hint_skyscrapers_height_final_one,
    SkyscrapersHintKey.HEIGHT_FINAL_MANY.id to R.string.hint_skyscrapers_height_final_many,
    SkyscrapersHintKey.CONCLUSION_FRAGMENT.id to R.string.hint_skyscrapers_conclusion_fragment,
    SkyscrapersHintKey.HIDDEN_CONCLUSION_FRAGMENT.id to R.string.hint_skyscrapers_hidden_conclusion_fragment,
    SkyscrapersHintKey.NUMBER.id to R.string.hint_skyscrapers_number,
)

internal val skyscrapersTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("clue-1-and-n", "Clue 1 and clue n on an edge", 0) to R.string.hint_technique_skyscrapers_clue_1_and_n,
    Technique("naked-single", "Naked single", 1) to R.string.hint_technique_skyscrapers_naked_single,
    Technique("hidden-single", "Hidden single", 2) to R.string.hint_technique_skyscrapers_hidden_single,
    Technique("height-bounds", "Height bounds from clues", 3) to R.string.hint_technique_skyscrapers_height_bounds,
)
