package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

/** Kalah match engine with bounded F3 opponent search. */
object MancalaEngine : MatchEngine<MancalaMatch, MancalaState, MancalaAction> {
    override val id: String = "mancala"

    private val search = AlphaBeta(
        engine = this,
        evaluate = MancalaAi::evaluate,
        movePriority = MancalaAi::movePriority,
    )

    override fun newMatch(seed: Long, strength: Pack): MancalaMatch = MancalaMatch(seed, strength)

    override fun initialState(match: MancalaMatch): MancalaState = MancalaState.initial(match)

    override fun matchOf(state: MancalaState): MancalaMatch = state.match

    override fun players(match: MancalaMatch): List<MatchPlayer> =
        listOf(MatchPlayer(id = 0, isHuman = true), MatchPlayer(id = 1, isHuman = false))

    override fun sideToMove(state: MancalaState): MatchPlayer? =
        if (MancalaRules.isTerminal(state)) null else players(state.match)[state.sideToMove]

    override fun legalActions(state: MancalaState): List<MancalaAction> = MancalaRules.legalActions(state)

    override fun applyAction(state: MancalaState, action: MancalaAction): MancalaState =
        MancalaRules.apply(state, action)

    override fun outcome(state: MancalaState): MatchOutcome {
        if (!MancalaRules.isTerminal(state)) return MatchOutcome.ONGOING
        val humanScore = MancalaRules.finalScore(state, 0)
        val computerScore = MancalaRules.finalScore(state, 1)
        return when {
            humanScore > computerScore -> MatchOutcome.WIN
            humanScore < computerScore -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    /** Chooses a bounded, deterministic F3 move from the current match position. */
    override fun computerAction(state: MancalaState, strength: Pack): MancalaAction? =
        search.chooseAction(
            state = state,
            strength = AiStrength.forPack(strength),
            seed = MancalaAi.searchSeed(state),
        )

    override fun encodeState(state: MancalaState): ByteArray = MancalaStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): MancalaState = MancalaStateCodec.decode(bytes)
}
