package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val shikakuHintRegistry: Map<String, Int> = mapOf(
    "hint_shikaku_single" to R.string.hint_shikaku_single,
    "hint_shikaku_reachability" to R.string.hint_shikaku_reachability,
    "hint_shikaku_overlap" to R.string.hint_shikaku_overlap,
)

internal val shikakuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("single-fitting-rectangle", "Single fitting rectangle", 0) to R.string.hint_technique_shikaku_single_fitting_rectangle,
    Technique("cell-reachability", "Cell reachable by one clue", 1) to R.string.hint_technique_shikaku_cell_reachability,
    Technique("placement-overlap", "Overlap of all placements", 2) to R.string.hint_technique_shikaku_placement_overlap,
)
