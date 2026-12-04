package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val killerSudokuHintRegistry: Map<String, Int> = emptyMap()
internal val killerSudokuTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_killersudoku_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_killersudoku_hidden_single,
    Technique("cage-combinations", "Cage combinations", 2) to R.string.hint_technique_killersudoku_cage_combinations,
    Technique("rule-45", "45 rule", 3) to R.string.hint_technique_killersudoku_rule_45,
    Technique("locked-candidates", "Locked candidates", 4) to R.string.hint_technique_killersudoku_locked_candidates,
    Technique("naked-pair", "Naked pair", 5) to R.string.hint_technique_killersudoku_naked_pair,
    Technique("innie-outie", "Innie/outie", 6) to R.string.hint_technique_killersudoku_innie_outie,
    Technique("hidden-pair", "Hidden pair", 7) to R.string.hint_technique_killersudoku_hidden_pair,
    Technique("naked-triple", "Naked triple", 8) to R.string.hint_technique_killersudoku_naked_triple,
    Technique("x-wing", "X-Wing", 9) to R.string.hint_technique_killersudoku_x_wing,
)
