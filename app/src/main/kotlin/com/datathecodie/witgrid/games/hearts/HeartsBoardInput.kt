package com.datathecodie.witgrid.games.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsPlayedCard
import com.datathecodie.witgrid.engine.hearts.HeartsRules
import com.datathecodie.witgrid.engine.hearts.HeartsState

internal enum class HeartsPassDirection {
    LEFT,
    RIGHT,
    ACROSS,
    HOLD,
}

internal enum class HeartsSeat(val stringResourceId: Int) {
    YOU(com.datathecodie.witgrid.R.string.cards_seat_you),
    LEFT(com.datathecodie.witgrid.R.string.cards_seat_left),
    ACROSS(com.datathecodie.witgrid.R.string.cards_seat_across),
    RIGHT(com.datathecodie.witgrid.R.string.cards_seat_right),
}

internal object HeartsBoardInput {
    fun displayedTrick(state: HeartsState): List<HeartsPlayedCard> =
        state.trick.ifEmpty { state.lastTrick }

    fun seat(playerId: Int): HeartsSeat = HeartsSeat.entries[playerId.also {
        require(it in HeartsSeat.entries.indices)
    }]

    fun passDirection(round: Int): HeartsPassDirection = when (Math.floorMod(round, 4)) {
        0 -> HeartsPassDirection.LEFT
        1 -> HeartsPassDirection.RIGHT
        2 -> HeartsPassDirection.ACROSS
        else -> HeartsPassDirection.HOLD
    }

    fun actionForCard(state: HeartsState, card: Card, selectedCards: List<Card>): HeartsAction? {
        if (state.phase == HeartsPhase.PASSING) {
            val selected = if (card in selectedCards) selectedCards - card else selectedCards + card
            return if (selected.size == HeartsRules.PASS_COUNT) {
                HeartsAction.Pass(selected.sortedWith(cardOrder))
            } else {
                null
            }
        }
        return HeartsAction.Play(card).takeIf { it in HeartsRules.legalActions(state) }
    }

    fun toggleSelection(cards: List<Card>, card: Card): List<Card> = when {
        card in cards -> cards - card
        cards.size < HeartsRules.PASS_COUNT -> cards + card
        else -> cards
    }

    private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })
}
