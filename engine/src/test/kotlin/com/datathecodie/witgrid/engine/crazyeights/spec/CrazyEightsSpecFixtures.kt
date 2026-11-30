package com.datathecodie.witgrid.engine.crazyeights.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsMatch
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState
import com.datathecodie.witgrid.engine.core.Pack

/** The full 68-card deck in its fixed, unshuffled order. */
internal fun crazyEightsDeck(): List<CrazyEightsCard> = CrazyEightsRules.createDeck()

internal fun standardCard(suit: Suit, rank: Int): CrazyEightsCard =
    crazyEightsDeck().single { it.suit == suit && it.rank == rank }

internal fun actionCard(action: ActionCard, suit: Suit): CrazyEightsCard =
    crazyEightsDeck().single { it.action == action && it.suit == suit }

internal fun firstActionCard(action: ActionCard): CrazyEightsCard =
    crazyEightsDeck().first { it.action == action }

/**
 * Builds a hand-made position with the human on seat 0 and the human to move unless
 * [currentPlayer] says otherwise. Seat 1 holds [seatOneHand] (or one spare card), seats 2 and 3
 * hold one spare card each. The draw pile holds every other card, with the next draw last,
 * unless [stockEmpty] puts all spare cards into seat 3 so the draw pile starts empty.
 */
internal fun crazyEightsState(
    humanHand: List<CrazyEightsCard>,
    top: CrazyEightsCard,
    activeSuit: Suit,
    earlierDiscard: List<CrazyEightsCard> = emptyList(),
    seatOneHand: List<CrazyEightsCard>? = null,
    currentPlayer: Int = 0,
    direction: Int = 1,
    winner: Int? = null,
    stockEmpty: Boolean = false,
): CrazyEightsState {
    val named = humanHand + top + earlierDiscard + seatOneHand.orEmpty()
    val pool = crazyEightsDeck().filterNot { card -> named.any { it.id == card.id } }.toMutableList()
    val seatOne = seatOneHand ?: listOf(pool.removeAt(0))
    val seatTwo = listOf(pool.removeAt(0))
    val seatThree = if (stockEmpty) {
        pool.toList().also { pool.clear() }
    } else {
        listOf(pool.removeAt(0))
    }
    return CrazyEightsState(
        match = CrazyEightsMatch(42L, Pack.EASY),
        hands = listOf(humanHand, seatOne, seatTwo, seatThree),
        stock = pool.toList(),
        discard = earlierDiscard + top,
        activeSuit = activeSuit,
        currentPlayer = currentPlayer,
        direction = direction,
        winner = winner,
    )
}
