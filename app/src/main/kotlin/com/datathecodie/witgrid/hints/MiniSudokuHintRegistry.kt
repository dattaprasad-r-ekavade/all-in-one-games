package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val miniSudokuHintRegistry: Map<String, Int> = emptyMap()
internal val miniSudokuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_minisudoku_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_minisudoku_hidden_single,
    Technique("locked-candidates", "Locked candidates", 2) to R.string.hint_technique_minisudoku_locked_candidates,
    Technique("naked-pair", "Naked pair", 3) to R.string.hint_technique_minisudoku_naked_pair,
)
