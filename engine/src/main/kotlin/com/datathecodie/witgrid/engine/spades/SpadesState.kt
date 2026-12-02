package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit

data class SpadesPlay(val seat: Int, val card: Card)

data class SpadesState(
    val match: SpadesMatch,
    val hands: List<List<Card>>,
    val bids: List<Int?> = List(SpadesRules.SEAT_COUNT) { null },
    val tricksWon: List<Int> = List(SpadesRules.SEAT_COUNT) { 0 },
    val currentTrick: List<SpadesPlay> = emptyList(),
    val leader: Int = 0,
    val turn: Int = 0,
    val completedTricks: Int = 0,
    val teamScores: List<Int> = listOf(0, 0),
    val spadesBroken: Boolean = false,
    val teamBags: List<Int> = listOf(0, 0),
    val handNumber: Int = 0,
    val voidSuits: List<Set<Suit>> = List(SpadesRules.SEAT_COUNT) { emptySet() },
    // Retained for the board until a new lead or deal.
    val lastTrick: List<SpadesPlay> = emptyList(),
)
