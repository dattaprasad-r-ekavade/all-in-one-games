package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit

sealed interface CrazyEightsAction {
    data class Play(val cardId: Int, val chosenSuit: Suit? = null) : CrazyEightsAction
    data object Draw : CrazyEightsAction
}
