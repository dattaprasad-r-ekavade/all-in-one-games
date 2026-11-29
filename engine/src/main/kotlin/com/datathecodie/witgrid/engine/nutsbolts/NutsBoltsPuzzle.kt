package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack

/** Fixed deal: initial bolt stacks (bottom-first) and metadata from the bank line. */
data class NutsBoltsPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    /** Initial bolts at deal time; each inner list is bottom to top. */
    val initialBolts: List<List<Int>>,
)
