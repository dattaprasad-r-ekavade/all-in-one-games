package com.datathecodie.witgrid.games.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsRules
import com.datathecodie.witgrid.engine.hearts.HeartsState

internal object HeartsBoardInput {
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
