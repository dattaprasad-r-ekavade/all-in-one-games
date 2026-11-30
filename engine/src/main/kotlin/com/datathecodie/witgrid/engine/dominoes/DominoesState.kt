package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.Pack

data class DominoesMatch(val seed: Long, val strength: Pack)

/** Complete match position; hidden information is retained for deterministic save/resume. */
data class DominoesState(
    val match: DominoesMatch,
    val hands: List<List<DominoTile>>,
    val chain: List<DominoPlacement>,
    val boneyard: List<DominoTile>,
    val turn: Int,
    val winnerSeat: Int? = null,
    val actionCount: Int = 0,
)
