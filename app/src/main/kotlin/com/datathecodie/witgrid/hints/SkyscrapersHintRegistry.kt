package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val skyscrapersHintRegistry: Map<String, Int> = emptyMap()

internal val skyscrapersTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("clue-1-and-n", "Clue 1 and clue n on an edge", 0) to R.string.hint_technique_skyscrapers_clue_1_and_n,
    Technique("naked-single", "Naked single", 1) to R.string.hint_technique_skyscrapers_naked_single,
    Technique("hidden-single", "Hidden single", 2) to R.string.hint_technique_skyscrapers_hidden_single,
    Technique("height-bounds", "Height bounds from clues", 3) to R.string.hint_technique_skyscrapers_height_bounds,
)
