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
)

internal val crownsTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("touch-exclusion", "Touch exclusion", 0) to R.string.hint_technique_crowns_touch_exclusion,
    Technique("region-line", "Region confined to one line", 1) to R.string.hint_technique_crowns_region_line,
    Technique("k-regions-k-lines", "k regions in k lines", 2) to R.string.hint_technique_crowns_k_regions_k_lines,
)
