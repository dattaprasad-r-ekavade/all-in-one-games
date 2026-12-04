package com.datathecodie.witgrid.engine.path

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class PathHintKey(override val id: String, override val english: String) : HintKey {
    ENDPOINT_COMMON("hint_path_endpoint_common", "Endpoints for pair %1\$s connect through %2\$s as their only route."),
    ENDPOINT_ONLY("hint_path_endpoint_only", "The only route between the endpoints of pair %1\$s passes through %2\$s."),
    HEAD_CONTINUATION("hint_path_head_continuation", "The path for pair %1\$s at %2\$s can only continue to %3\$s."),
    TWO_NEIGHBOURS("hint_path_two_neighbours", "Empty cell %1\$s has only two usable neighbours and must connect to pair %2\$s at %3\$s."),
    ONLY_PAIR("hint_path_only_pair", "Only pair %1\$s can enter empty cell %2\$s."),
    AVOID_DEAD_END("hint_path_avoid_dead_end", "Pair %1\$s at %2\$s must move to %3\$s to avoid leaving %4\$s with fewer than two usable neighbours."),
    REGION("hint_path_region", "The empty region containing %1\$s can only be reached by pair %2\$s, so it must take that colour."),
    CELL_NAME("hint_path_cell_name", "r%1\$sc%2\$s"),
    EMPTY_CELL("hint_path_empty_cell", "an empty cell");
}
