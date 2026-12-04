package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val sudokuHintRegistry: Map<String, Int> = emptyMap()
internal val sudokuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_sudoku_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_sudoku_hidden_single,
    Technique("locked-candidates", "Locked candidates", 2) to R.string.hint_technique_sudoku_locked_candidates,
    Technique("naked-pair", "Naked pair", 3) to R.string.hint_technique_sudoku_naked_pair,
    Technique("hidden-pair", "Hidden pair", 4) to R.string.hint_technique_sudoku_hidden_pair,
    Technique("naked-triple", "Naked triple", 5) to R.string.hint_technique_sudoku_naked_triple,
    Technique("x-wing", "X-Wing", 6) to R.string.hint_technique_sudoku_x_wing,
)
