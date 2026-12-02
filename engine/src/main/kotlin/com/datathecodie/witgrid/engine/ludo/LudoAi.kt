package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.Pack

/**
 * Strength-aware, deterministic token choice. The hint is the Expert move.
 * Randomness is not used: each strength has its own score in [LudoPolicy], and equal scores
 * keep the engine's legal-action order.
 */
object LudoAi {
    fun chooseAction(state: LudoState, strength: Pack): LudoAction? {
        if (state.winner != null) return null
        val legal = LudoEngine.legalActions(state)
        if (legal.isEmpty()) return null
        var best = legal.first()
        var bestScore = LudoPolicy.score(state, best, strength)
        for (index in 1 until legal.size) {
            val action = legal[index]
            val actionScore = LudoPolicy.score(state, action, strength)
            if (actionScore > bestScore) {
                best = action
                bestScore = actionScore
            }
        }
        return best
    }
}
