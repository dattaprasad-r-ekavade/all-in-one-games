package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val futoshikiHintRegistry: Map<String, Int> = emptyMap()
internal val futoshikiTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("naked-single", "Naked single", 0) to R.string.hint_technique_futoshiki_naked_single,
    Technique("hidden-single", "Hidden single", 1) to R.string.hint_technique_futoshiki_hidden_single,
    Technique("sign-bounds", "Sign bounds", 2) to R.string.hint_technique_futoshiki_sign_bounds,
    Technique("sign-chains", "Sign chains", 3) to R.string.hint_technique_futoshiki_sign_chains,
    Technique("naked-pair", "Naked pair", 4) to R.string.hint_technique_futoshiki_naked_pair,
)
