package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

object ChainBurstEngine : MatchEngine<ChainBurstMatch, ChainBurstState, Place> {
    override val id: String = "chainburst"

    override fun newMatch(seed: Long, strength: Pack): ChainBurstMatch = ChainBurstMatch(seed, strength)

    override fun initialState(match: ChainBurstMatch): ChainBurstState = ChainBurstState(
        match = match,
        owners = List(ChainBurstRules.CELL_COUNT) { 0 },
        orbs = List(ChainBurstRules.CELL_COUNT) { 0 },
        turnPlayerId = ChainBurstRules.HUMAN_PLAYER_ID,
        moveCount = 0,
    )

    override fun matchOf(state: ChainBurstState): ChainBurstMatch = state.match

    override fun players(match: ChainBurstMatch): List<MatchPlayer> = listOf(
        MatchPlayer(ChainBurstRules.HUMAN_PLAYER_ID, true),
        MatchPlayer(ChainBurstRules.COMPUTER_PLAYER_ID, false),
    )

    override fun sideToMove(state: ChainBurstState): MatchPlayer? {
        if (outcome(state) != MatchOutcome.ONGOING) return null
        return players(state.match).single { it.id == state.turnPlayerId }
    }

    override fun legalActions(state: ChainBurstState): List<Place> = ChainBurstRules.legalActions(state)

    override fun applyAction(state: ChainBurstState, action: Place): ChainBurstState =
        ChainBurstRules.apply(state, action)

    override fun outcome(state: ChainBurstState): MatchOutcome = when (ChainBurstRules.winner(state)) {
        ChainBurstRules.HUMAN_PLAYER_ID -> MatchOutcome.WIN
        ChainBurstRules.COMPUTER_PLAYER_ID -> MatchOutcome.LOSS
        else -> MatchOutcome.ONGOING
    }

    /** CH1 supplies a legal deterministic fallback; CH2 replaces it with budgeted alpha-beta. */
    override fun computerAction(state: ChainBurstState, strength: Pack): Place? =
        if (outcome(state) == MatchOutcome.ONGOING) legalActions(state).firstOrNull() else null

    override fun encodeState(state: ChainBurstState): ByteArray = ChainBurstStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): ChainBurstState = ChainBurstStateCodec.decode(bytes)
}
