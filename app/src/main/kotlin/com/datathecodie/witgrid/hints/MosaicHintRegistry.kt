package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val mosaicHintRegistry: Map<String, Int> = mapOf(
    "hint_mosaic_empty_area" to R.string.hint_mosaic_empty_area,
    "hint_mosaic_full_area" to R.string.hint_mosaic_full_area,
    "hint_mosaic_remaining_zero" to R.string.hint_mosaic_remaining_zero,
    "hint_mosaic_remaining_all" to R.string.hint_mosaic_remaining_all,
    "hint_mosaic_overlap_equal" to R.string.hint_mosaic_overlap_equal,
    "hint_mosaic_overlap_fill" to R.string.hint_mosaic_overlap_fill,
    "hint_mosaic_overlap_suffix" to R.string.hint_mosaic_overlap_suffix,
    "hint_mosaic_period" to R.string.hint_mosaic_period,
)

internal val mosaicTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("empty-area", "Empty area", 0) to R.string.hint_technique_mosaic_empty_area,
    Technique("full-area", "Full area", 1) to R.string.hint_technique_mosaic_full_area,
    Technique("remaining-count", "Remaining count", 2) to R.string.hint_technique_mosaic_remaining_count,
    Technique("clue-overlap", "Clue overlap", 3) to R.string.hint_technique_mosaic_clue_overlap,
)
