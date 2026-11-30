package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.core.MatchPlayer

/** Position scoring and deterministic move ordering for Kalah search. */
internal object MancalaAi {
    /** Scores the store lead strongly while retaining the value of seeds still in play. */
    fun evaluate(state: MancalaState, player: MatchPlayer): Int {
        val ownStore = storeFor(player.id)
        val opponentStore = storeFor(1 - player.id)
        val ownPits = pitRangeFor(player.id)
        val opponentPits = pitRangeFor(1 - player.id)
        val storeLead = state.seeds[ownStore] - state.seeds[opponentStore]
        val pitLead = ownPits.sumOf { state.seeds[it] } - opponentPits.sumOf { state.seeds[it] }
        return storeLead * STORE_WEIGHT + pitLead
    }

    /** Prioritises moves that improve the acting seat's material or retain its turn. */
    fun movePriority(state: MancalaState, action: MancalaAction): Int {
        val player = MatchPlayer(id = state.sideToMove, isHuman = state.sideToMove == 0)
        val next = MancalaRules.apply(state, action)
        val materialGain = evaluate(next, player) - evaluate(state, player)
        val extraTurn = !MancalaRules.isTerminal(next) && next.sideToMove == state.sideToMove
        return materialGain * PRIORITY_MATERIAL_WEIGHT + if (extraTurn) EXTRA_TURN_PRIORITY else 0
    }

    /** Creates a reproducible search seed from both the match seed and the complete position. */
    fun searchSeed(state: MancalaState): Long =
        state.match.seed xor (state.seeds.hashCode().toLong() shl POSITION_HASH_SHIFT) xor state.sideToMove.toLong()

    private fun storeFor(side: Int): Int = if (side == 0) MancalaRules.SOUTH_STORE else MancalaRules.NORTH_STORE

    private fun pitRangeFor(side: Int): IntRange = if (side == 0) 0..5 else 7..12

    private const val STORE_WEIGHT = 4
    private const val PRIORITY_MATERIAL_WEIGHT = 16
    private const val EXTRA_TURN_PRIORITY = 1_000
    private const val POSITION_HASH_SHIFT = 32
}
