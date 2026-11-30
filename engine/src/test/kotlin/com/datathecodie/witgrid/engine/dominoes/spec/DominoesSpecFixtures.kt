package com.datathecodie.witgrid.engine.dominoes.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dominoes.DominoPlacement
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.engine.dominoes.DominoesMatch
import com.datathecodie.witgrid.engine.dominoes.DominoesState

/** Seat ids used by the hand-made fixtures: the human is seat 0 and the computer is seat 1. */
internal const val HUMAN_SEAT = 0
internal const val COMPUTER_SEAT = 1

private const val FIXTURE_SEED = 1L

/** A hand-made position. Hands are indexed by seat id; the boneyard starts empty unless given. */
internal fun fixtureState(
    human: List<DominoTile>,
    computer: List<DominoTile> = emptyList(),
    chain: List<DominoPlacement> = emptyList(),
    boneyard: List<DominoTile> = emptyList(),
    turn: Int = HUMAN_SEAT,
    winnerSeat: Int? = null,
): DominoesState = DominoesState(
    match = DominoesMatch(seed = FIXTURE_SEED, strength = Pack.EASY),
    hands = listOf(human, computer),
    chain = chain,
    boneyard = boneyard,
    turn = turn,
    winnerSeat = winnerSeat,
)

/** A chain of one tile whose pips are the two open ends, for example 1|2 has ends 1 and 2. */
internal fun singleTileChain(low: Int, high: Int): List<DominoPlacement> =
    listOf(DominoPlacement(DominoTile(low, high), low, high))
