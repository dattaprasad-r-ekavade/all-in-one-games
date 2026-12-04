package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val pathHintRegistry: Map<String, Int> = mapOf(
    "hint_path_endpoint_common" to R.string.hint_path_endpoint_common,
    "hint_path_endpoint_only" to R.string.hint_path_endpoint_only,
    "hint_path_head_continuation" to R.string.hint_path_head_continuation,
    "hint_path_two_neighbours" to R.string.hint_path_two_neighbours,
    "hint_path_only_pair" to R.string.hint_path_only_pair,
    "hint_path_avoid_dead_end" to R.string.hint_path_avoid_dead_end,
    "hint_path_region" to R.string.hint_path_region,
    "hint_path_cell_name" to R.string.hint_path_cell_name,
    "hint_path_empty_cell" to R.string.hint_path_empty_cell,
)

internal val pathTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("endpoint-extension", "Endpoint extension", 0) to R.string.hint_technique_path_endpoint_extension,
    Technique("forced-neighbour", "Forced neighbour", 1) to R.string.hint_technique_path_forced_neighbour,
    Technique("dead-end-avoidance", "Dead-end avoidance", 2) to R.string.hint_technique_path_dead_end_avoidance,
    Technique("last-empty-cell", "Last empty cell in a region", 3) to R.string.hint_technique_path_last_empty_cell,
)
