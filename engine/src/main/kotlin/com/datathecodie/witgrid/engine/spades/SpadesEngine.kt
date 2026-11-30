package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

object SpadesEngine : MatchEngine<SpadesMatch, SpadesState, SpadesAction> {
    override val id: String = "spades"
    private val seats = List(SpadesRules.SEAT_COUNT) { MatchPlayer(it, isHuman = it == SpadesRules.HUMAN_SEAT) }

    override fun newMatch(seed: Long, strength: Pack): SpadesMatch = SpadesMatch(seed, strength)

    override fun initialState(match: SpadesMatch): SpadesState = SpadesRules.dealHand(match)

    override fun matchOf(state: SpadesState): SpadesMatch = state.match
    override fun players(match: SpadesMatch): List<MatchPlayer> = seats
    override fun sideToMove(state: SpadesState): MatchPlayer? =
        state.turn.takeIf { outcome(state) == MatchOutcome.ONGOING }?.let(seats::get)

    override fun legalActions(state: SpadesState): List<SpadesAction> = SpadesRules.legalActions(state)
    override fun applyAction(state: SpadesState, action: SpadesAction): SpadesState = SpadesRules.applyAction(state, action)

    override fun outcome(state: SpadesState): MatchOutcome =
        SpadesRules.outcomeFor(state, SpadesRules.HUMAN_SEAT)

    override fun computerAction(state: SpadesState, strength: Pack): SpadesAction? =
        SpadesAi.chooseAction(state, strength)

    override fun encodeState(state: SpadesState): ByteArray = SpadesStateCodec.encode(state)
    override fun decodeState(bytes: ByteArray): SpadesState = SpadesStateCodec.decode(bytes)
}
