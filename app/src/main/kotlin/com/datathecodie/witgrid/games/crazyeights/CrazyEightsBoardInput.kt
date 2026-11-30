package com.datathecodie.witgrid.games.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState

/** Resolves a hand tap to the engine action represented by that card and suit choice. */
internal object CrazyEightsBoardInput {
    fun playAction(
        state: CrazyEightsState,
        cardId: Int,
        chosenSuit: Suit? = null,
    ): CrazyEightsAction.Play? {
        val action = CrazyEightsAction.Play(cardId, chosenSuit)
        return action.takeIf { it in CrazyEightsRules.legalActions(state) }
    }

    fun canDraw(state: CrazyEightsState): Boolean =
        CrazyEightsAction.Draw in CrazyEightsRules.legalActions(state)
}
