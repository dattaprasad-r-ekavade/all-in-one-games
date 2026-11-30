package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.core.Pack

/** Deterministic match setup. South is the human seat; north is the computer seat. */
data class MancalaMatch(val seed: Long, val strength: Pack)
