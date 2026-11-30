package com.datathecodie.witgrid.games.crazyeights

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState

internal sealed class CrazyEightsHint(@StringRes val template: Int) {
    data object Draw : CrazyEightsHint(R.string.crazyeights_hint_draw)
    data object Pass : CrazyEightsHint(R.string.crazyeights_hint_pass)
    data class Card(val cardId: Int, val suit: Suit) : CrazyEightsHint(R.string.crazyeights_hint_card)
    data class Wild(val cardId: Int, val suit: Suit) : CrazyEightsHint(R.string.crazyeights_hint_wild)
}

internal fun describeCrazyEightsHint(state: CrazyEightsState, action: CrazyEightsAction): CrazyEightsHint =
    when (action) {
        CrazyEightsAction.Draw ->
            if (CrazyEightsRules.stockWillPass(state)) CrazyEightsHint.Pass else CrazyEightsHint.Draw
        is CrazyEightsAction.Play -> {
            val card = state.hands[state.currentPlayer].first { it.id == action.cardId }
            val suit = action.chosenSuit ?: card.suit ?: state.activeSuit
            if (card.isWild) CrazyEightsHint.Wild(card.id, suit) else CrazyEightsHint.Card(card.id, suit)
        }
    }

@StringRes
internal fun crazyEightsRankLabel(rank: Int): Int = when (rank) {
    1 -> R.string.klondike_rank_ace
    2 -> R.string.klondike_rank_2
    3 -> R.string.klondike_rank_3
    4 -> R.string.klondike_rank_4
    5 -> R.string.klondike_rank_5
    6 -> R.string.klondike_rank_6
    7 -> R.string.klondike_rank_7
    8 -> R.string.klondike_rank_8
    9 -> R.string.klondike_rank_9
    10 -> R.string.klondike_rank_10
    11 -> R.string.klondike_rank_jack
    12 -> R.string.klondike_rank_queen
    13 -> R.string.klondike_rank_king
    else -> throw IllegalArgumentException("Rank must be 1..13, got $rank")
}

@StringRes
internal fun crazyEightsSuitLabel(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.klondike_suit_clubs
    Suit.DIAMONDS -> R.string.klondike_suit_diamonds
    Suit.HEARTS -> R.string.klondike_suit_hearts
    Suit.SPADES -> R.string.klondike_suit_spades
}

@StringRes
internal fun crazyEightsActionLabel(action: ActionCard): Int = when (action) {
    ActionCard.COMET -> R.string.crazyeights_action_comet
    ActionCard.MIRROR -> R.string.crazyeights_action_mirror
    ActionCard.TOLL -> R.string.crazyeights_action_toll
    ActionCard.PRISM -> R.string.crazyeights_action_prism
}
