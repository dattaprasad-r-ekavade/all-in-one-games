package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.core.Pack

/** Immutable setup for one human-versus-computer match. */
data class ChainBurstMatch(val seed: Long, val strength: Pack)
