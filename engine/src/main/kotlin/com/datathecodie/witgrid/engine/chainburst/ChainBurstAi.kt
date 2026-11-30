package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

/** Budgeted deterministic opponent search and position scoring for Chain Burst. */
internal object ChainBurstAi {
    private val search = AlphaBeta(
        engine = ChainBurstEngine,
        evaluate = ::evaluate,
        movePriority = ::movePriority,
    )

    fun chooseAction(state: ChainBurstState, strength: Pack): Place? {
        if (ChainBurstEngine.outcome(state) != MatchOutcome.ONGOING) return null
        val seed = state.match.seed xor (state.moveCount.toLong() shl 32)
        return search.chooseAction(state, AiStrength.forPack(strength), seed)
    }

    private fun evaluate(state: ChainBurstState, player: MatchPlayer): Int {
        val playerId = playerId(state, player)
        val opponentId = opponentId(playerId)
        return playerScore(state, playerId) - playerScore(state, opponentId)
    }

    private fun playerScore(state: ChainBurstState, playerId: Int): Int {
        var score = 0
        for (cell in state.owners.indices) {
            if (state.owners[cell] != playerId) continue
            val orbs = state.orbs[cell]
            val criticalMass = ChainBurstRules.criticalMass(cell)
            val neighbours = ChainBurstRules.neighbours(cell).size
            score += 12 + orbs * 5
            if (orbs == criticalMass - 1) {
                score += 8 + neighbours * 3
            }
        }
        return score
    }

    private fun movePriority(state: ChainBurstState, action: Place): Int {
        val cell = action.cell
        val orbs = state.orbs[cell]
        val criticalMass = ChainBurstRules.criticalMass(cell)
        val opponentNeighbours = ChainBurstRules.neighbours(cell).count { neighbour ->
            state.owners[neighbour] == opponentId(state.turnPlayerId)
        }
        val explosionPriority = if (orbs + 1 >= criticalMass) 40 else 0
        return explosionPriority + orbs * 5 + opponentNeighbours * 3 - criticalMass
    }

    private fun playerId(state: ChainBurstState, player: MatchPlayer): Int =
        ChainBurstEngine.players(state.match).single { it.isHuman == player.isHuman }.id

    private fun opponentId(playerId: Int): Int =
        if (playerId == ChainBurstRules.HUMAN_PLAYER_ID) {
            ChainBurstRules.COMPUTER_PLAYER_ID
        } else {
            ChainBurstRules.HUMAN_PLAYER_ID
        }
}
