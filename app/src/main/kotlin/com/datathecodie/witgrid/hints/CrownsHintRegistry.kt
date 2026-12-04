package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val crownsHintRegistry: Map<String, Int> = mapOf(
    "hint_crowns_touch" to R.string.hint_crowns_touch,
    "hint_crowns_region_single" to R.string.hint_crowns_region_single,
    "hint_crowns_region_line" to R.string.hint_crowns_region_line,
    "hint_crowns_regions_rows" to R.string.hint_crowns_regions_rows,
    "hint_crowns_regions_columns" to R.string.hint_crowns_regions_columns,
    "hint_crowns_and_separator" to R.string.hint_crowns_and_separator,
    "hint_crowns_row" to R.string.hint_crowns_row,
    "hint_crowns_column" to R.string.hint_crowns_column,
    "hint_crowns_line_number" to R.string.hint_crowns_line_number,
    "hint_crowns_region_a" to R.string.hint_crowns_region_a,
    "hint_crowns_region_b" to R.string.hint_crowns_region_b,
    "hint_crowns_region_c" to R.string.hint_crowns_region_c,
    "hint_crowns_region_d" to R.string.hint_crowns_region_d,
    "hint_crowns_region_e" to R.string.hint_crowns_region_e,
    "hint_crowns_region_f" to R.string.hint_crowns_region_f,
    "hint_crowns_region_g" to R.string.hint_crowns_region_g,
    "hint_crowns_region_h" to R.string.hint_crowns_region_h,
    "hint_crowns_region_i" to R.string.hint_crowns_region_i,
    "hint_crowns_region_j" to R.string.hint_crowns_region_j,
    "hint_crowns_list_two" to R.string.hint_crowns_list_two,
    "hint_crowns_list_three" to R.string.hint_crowns_list_three,
    "hint_crowns_list_four" to R.string.hint_crowns_list_four,
    "hint_crowns_list_five" to R.string.hint_crowns_list_five,
    "hint_crowns_list_six" to R.string.hint_crowns_list_six,
    "hint_crowns_list_seven" to R.string.hint_crowns_list_seven,
    "hint_crowns_list_eight" to R.string.hint_crowns_list_eight,
    "hint_crowns_list_nine" to R.string.hint_crowns_list_nine,
)

internal val crownsTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("touch-exclusion", "Touch exclusion", 0) to R.string.hint_technique_crowns_touch_exclusion,
    Technique("region-line", "Region confined to one line", 1) to R.string.hint_technique_crowns_region_line,
    Technique("k-regions-k-lines", "k regions in k lines", 2) to R.string.hint_technique_crowns_k_regions_k_lines,
)
