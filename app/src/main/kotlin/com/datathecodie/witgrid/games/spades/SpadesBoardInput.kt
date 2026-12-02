package com.datathecodie.witgrid.games.spades

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesPlay
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.engine.spades.SpadesState

internal enum class SpadesSeat(val stringResourceId: Int) {
    YOU(R.string.cards_seat_you),
    LEFT(R.string.cards_seat_opponent_left),
    PARTNER(R.string.cards_seat_partner),
    RIGHT(R.string.cards_seat_opponent_right),
}

internal object SpadesBoardInput {
    fun seat(seat: Int): SpadesSeat = SpadesSeat.entries[seat.also {
        require(it in SpadesSeat.entries.indices)
    }]

    fun bidActions(state: SpadesState): List<SpadesAction.Bid> =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Bid>()

    fun playableCards(state: SpadesState): List<Card> =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Play>().map { it.card }

    fun displayedHand(state: SpadesState): List<Card> =
        state.hands[SpadesRules.HUMAN_SEAT].sortedWith(compareBy({ it.suit.ordinal }, { it.rank }))

    fun displayedTrick(state: SpadesState): List<SpadesPlay> =
        state.currentTrick.ifEmpty { state.lastTrick }

    fun isBiddingPhase(state: SpadesState): Boolean =
        state.completedTricks < SpadesRules.TRICKS_PER_HAND && state.bids.any { it == null }

    fun actionForBid(state: SpadesState, bid: Int): SpadesAction.Bid? =
        bidActions(state).firstOrNull { it.tricks == bid }

    fun actionForCard(state: SpadesState, card: Card): SpadesAction.Play? =
        SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Play>()
            .firstOrNull { it.card == card }
}
