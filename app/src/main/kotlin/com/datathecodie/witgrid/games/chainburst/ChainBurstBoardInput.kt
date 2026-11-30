package com.datathecodie.witgrid.games.chainburst

import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place

internal fun chainBurstActionForTap(state: ChainBurstState, cell: Int, enabled: Boolean): Place? {
    val action = Place(cell)
    return action.takeIf { enabled && it in ChainBurstRules.legalActions(state) }
}
