package com.datathecodie.witgrid.games.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.engine.spades.SpadesState

internal object SpadesBoardInput {
    fun bidActions(state: SpadesState): List<SpadesAction.Bid> =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Bid>()

    fun playableCards(state: SpadesState): List<Card> =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Play>().map { it.card }

    fun displayedHand(state: SpadesState): List<Card> =
        state.hands[SpadesRules.HUMAN_SEAT].sortedWith(compareBy({ it.suit.ordinal }, { it.rank }))

    fun isBiddingPhase(state: SpadesState): Boolean =
        state.completedTricks < SpadesRules.TRICKS_PER_HAND && state.bids.any { it == null }

    fun actionForBid(state: SpadesState, bid: Int): SpadesAction.Bid? =
        bidActions(state).firstOrNull { it.tricks == bid }

    fun actionForCard(state: SpadesState, card: Card): SpadesAction.Play? =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Play>()
            .firstOrNull { it.card == card }
}
