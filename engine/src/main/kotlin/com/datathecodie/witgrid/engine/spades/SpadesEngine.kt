package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

object SpadesEngine : MatchEngine<SpadesMatch, SpadesState, SpadesAction> {
    override val id: String = "spades"
    private val seats = List(SpadesRules.SEAT_COUNT) { MatchPlayer(it, isHuman = it == SpadesRules.HUMAN_SEAT) }

    override fun newMatch(seed: Long, strength: Pack): SpadesMatch = SpadesMatch(seed, strength)

    override fun initialState(match: SpadesMatch): SpadesState {
        val hands = List(SpadesRules.SEAT_COUNT) { ArrayList<Card>(SpadesRules.TRICKS_PER_HAND) }
        Deck.shuffled(SplitMix64(match.seed)).forEachIndexed { index, card ->
            hands[index % SpadesRules.SEAT_COUNT].add(card.withFaceUp(true))
        }
        val dealtHands = hands.map { it.toList() }
        val openingLeader = dealtHands.indexOfFirst { hand ->
            hand.any { it.suit == Suit.CLUBS && it.rank == 2 }
        }
        return SpadesState(match, dealtHands, leader = openingLeader, turn = 0)
    }

    override fun matchOf(state: SpadesState): SpadesMatch = state.match
    override fun players(match: SpadesMatch): List<MatchPlayer> = seats
    override fun sideToMove(state: SpadesState): MatchPlayer? =
        state.turn.takeIf { outcome(state) == MatchOutcome.ONGOING }?.let(seats::get)

    override fun legalActions(state: SpadesState): List<SpadesAction> = SpadesRules.legalActions(state)
    override fun applyAction(state: SpadesState, action: SpadesAction): SpadesState = SpadesRules.applyAction(state, action)

    override fun outcome(state: SpadesState): MatchOutcome {
        if (state.completedTricks < SpadesRules.TRICKS_PER_HAND) return MatchOutcome.ONGOING
        return when {
            state.teamScores[0] > state.teamScores[1] -> MatchOutcome.WIN
            state.teamScores[0] < state.teamScores[1] -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    /** F3 replaces this legal fallback with strength-aware bidding and play. */
    override fun computerAction(state: SpadesState, strength: Pack): SpadesAction? =
        legalActions(state).firstOrNull()

    override fun encodeState(state: SpadesState): ByteArray = SpadesStateCodec.encode(state)
    override fun decodeState(bytes: ByteArray): SpadesState = SpadesStateCodec.decode(bytes)
}
