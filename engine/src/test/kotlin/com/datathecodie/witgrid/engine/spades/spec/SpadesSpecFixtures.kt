package com.datathecodie.witgrid.engine.spades.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesMatch
import com.datathecodie.witgrid.engine.spades.SpadesPlay
import com.datathecodie.witgrid.engine.spades.SpadesState

/** Hand-made cards are face up, as dealt cards are; the codec rejects face-down hands. */
internal fun card(rank: Int, suit: Suit): Card = Card(rank, suit, faceUp = true)

internal fun play(seat: Int, rank: Int, suit: Suit): SpadesPlay = SpadesPlay(seat, card(rank, suit))

internal fun playAction(rank: Int, suit: Suit): SpadesAction = SpadesAction.Play(card(rank, suit))

/**
 * A position in the play phase with all bids already made (every seat bid 1).
 * Fields left out start as at the first trick of a hand.
 */
internal fun playState(
    hands: List<List<Card>>,
    leader: Int,
    turn: Int = leader,
    currentTrick: List<SpadesPlay> = emptyList(),
    completedTricks: Int = 0,
    tricksWon: List<Int> = listOf(0, 0, 0, 0),
    teamScores: List<Int> = listOf(0, 0),
    spadesBroken: Boolean = false,
    bids: List<Int?> = listOf(1, 1, 1, 1),
    teamBags: List<Int> = listOf(0, 0),
    handNumber: Int = 0,
    voidSuits: List<Set<Suit>> = List(4) { emptySet() },
): SpadesState = SpadesState(
    match = SpadesMatch(seed = 1L, strength = Pack.EASY),
    hands = hands,
    bids = bids,
    tricksWon = tricksWon,
    currentTrick = currentTrick,
    leader = leader,
    turn = turn,
    completedTricks = completedTricks,
    teamScores = teamScores,
    spadesBroken = spadesBroken,
    teamBags = teamBags,
    handNumber = handNumber,
    voidSuits = voidSuits,
)
