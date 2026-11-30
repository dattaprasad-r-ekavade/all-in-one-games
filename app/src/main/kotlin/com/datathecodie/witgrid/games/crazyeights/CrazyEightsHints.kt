package com.datathecodie.witgrid.games.crazyeights

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState

internal data class CrazyEightsStringSpec(
    @StringRes val template: Int,
    val argumentResourceIds: List<Int> = emptyList(),
)

internal sealed class CrazyEightsHint(@StringRes val template: Int) {
    data object Draw : CrazyEightsHint(R.string.crazyeights_hint_draw)
    data object Pass : CrazyEightsHint(R.string.crazyeights_hint_pass)
    data class Card(val cardId: Int, val suit: Suit) : CrazyEightsHint(R.string.crazyeights_hint_card)
    data class Wild(
        val cardId: Int,
        val printedSuit: Suit?,
        val suit: Suit,
    ) : CrazyEightsHint(
        if (printedSuit != null) R.string.crazyeights_hint_wild else R.string.crazyeights_hint_wild_unsuited,
    )
}

internal fun describeCrazyEightsHint(state: CrazyEightsState, action: CrazyEightsAction): CrazyEightsHint =
    when (action) {
        CrazyEightsAction.Draw ->
            if (CrazyEightsRules.stockWillPass(state)) CrazyEightsHint.Pass else CrazyEightsHint.Draw
        is CrazyEightsAction.Play -> {
            val card = state.hands[state.currentPlayer].first { it.id == action.cardId }
            if (card.isWild) {
                val calledSuit = action.chosenSuit ?: card.suit ?: state.activeSuit
                CrazyEightsHint.Wild(card.id, card.suit, calledSuit)
            } else {
                val suit = card.suit ?: action.chosenSuit ?: state.activeSuit
                CrazyEightsHint.Card(card.id, suit)
            }
        }
    }

internal fun crazyEightsHintText(state: CrazyEightsState, action: CrazyEightsAction): CrazyEightsStringSpec =
    when (val hint = describeCrazyEightsHint(state, action)) {
        CrazyEightsHint.Draw -> CrazyEightsStringSpec(hint.template)
        CrazyEightsHint.Pass -> CrazyEightsStringSpec(hint.template)
        is CrazyEightsHint.Card -> {
            val card = state.hands[state.currentPlayer].first { it.id == hint.cardId }
            CrazyEightsStringSpec(
                template = hint.template,
                argumentResourceIds = listOf(
                    crazyEightsCardFaceLabel(card),
                    crazyEightsSuitLabel(hint.suit),
                ),
            )
        }
        is CrazyEightsHint.Wild -> {
            val card = state.hands[state.currentPlayer].first { it.id == hint.cardId }
            val arguments = buildList {
                add(crazyEightsCardFaceLabel(card))
                hint.printedSuit?.let { add(crazyEightsSuitLabel(it)) }
                add(crazyEightsSuitLabel(hint.suit))
            }
            CrazyEightsStringSpec(
                template = hint.template,
                argumentResourceIds = arguments,
            )
        }
    }

internal fun crazyEightsCardDescription(card: CrazyEightsCard?): CrazyEightsStringSpec =
    CrazyEightsStringSpec(
        template = R.string.klondike_card_accessibility,
        argumentResourceIds = listOf(
            card?.let(::crazyEightsCardFaceLabel) ?: R.string.crazyeights_wild_suit,
            card?.suit?.let(::crazyEightsSuitLabel) ?: R.string.crazyeights_wild_suit,
        ),
    )

@StringRes
internal fun crazyEightsCardFaceLabel(card: CrazyEightsCard): Int =
    card.action?.let(::crazyEightsActionLabel) ?: crazyEightsRankLabel(requireNotNull(card.rank))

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
