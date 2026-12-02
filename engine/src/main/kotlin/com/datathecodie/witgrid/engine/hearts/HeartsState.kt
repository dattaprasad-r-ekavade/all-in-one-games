package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.core.Pack

data class HeartsMatch(val seed: Long, val strength: Pack)

enum class HeartsPhase {
    PASSING,
    PLAYING,
    COMPLETE,
}

data class HeartsPlayedCard(val playerId: Int, val card: Card)

data class HeartsState(
    val match: HeartsMatch,
    val hands: List<List<Card>>,
    val scores: List<Int>,
    val roundStartScores: List<Int>,
    val phase: HeartsPhase,
    val round: Int,
    val turn: Int,
    val passSelections: List<List<Card>?>,
    val trick: List<HeartsPlayedCard>,
    val tricksPlayed: Int,
    val heartsBroken: Boolean,
    // Retained for the board until a new lead or deal.
    val lastTrick: List<HeartsPlayedCard> = emptyList(),
)

sealed interface HeartsAction {
    data class Pass(val cards: List<Card>) : HeartsAction
    data class Play(val card: Card) : HeartsAction
}
