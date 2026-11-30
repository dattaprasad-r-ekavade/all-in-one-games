package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.DeterminisedMonteCarlo
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

/** Strength-aware, deterministic advice and play for Ludo matches. */
object LudoAi {
    private val search = DeterminisedMonteCarlo(
        engine = LudoEngine,
        determinise = { state, _, rng ->
            // Future dice are unknown, while a pending roll is already part of the visible state.
            state.copy(match = state.match.copy(seed = rng.nextLong()))
        },
        terminalOutcome = ::outcomeFor,
        stepCap = { _, _ -> PLAYOUT_STEP_CAP },
        estimate = ::estimate,
    )

    /**
     * Chooses a legal action at [strength]. Search randomness comes from the match seed, roll
     * count, player, pending roll, and token progress in [state], so the same position repeats.
     */
    fun chooseAction(state: LudoState, strength: Pack): LudoAction? = search.chooseAction(
        state = state,
        strength = AiStrength.forPack(strength),
        seed = searchSeed(state),
    )

    private fun outcomeFor(state: LudoState, player: MatchPlayer): MatchOutcome =
        if (state.winner == player.id) MatchOutcome.WIN else MatchOutcome.LOSS

    private fun estimate(state: LudoState, player: MatchPlayer): Int {
        val ownScore = score(state.tokenProgress[player.id])
        var bestOpponentScore = 0
        for (playerId in state.tokenProgress.indices) {
            if (playerId != player.id) {
                bestOpponentScore = maxOf(bestOpponentScore, score(state.tokenProgress[playerId]))
            }
        }
        return (ownScore - bestOpponentScore).coerceIn(-100, 100)
    }

    private fun score(progress: List<Int>): Int = progress.sumOf { tokenProgress ->
        when (tokenProgress) {
            YARD -> 0
            FINISHED -> FINISHED_TOKEN_SCORE
            else -> TOKEN_ON_TRACK_SCORE + tokenProgress * PROGRESS_SCORE
        }
    }

    private fun searchSeed(state: LudoState): Long {
        var seed = state.match.seed xor (state.diceRollCount.toLong() * SEED_MULTIPLIER)
        seed = seed xor (state.currentPlayer.toLong() * PLAYER_MULTIPLIER)
        seed = seed xor ((state.pendingRoll ?: 0).toLong() * ROLL_MULTIPLIER)
        for (playerTokens in state.tokenProgress) {
            for (progress in playerTokens) {
                seed = (seed xor (progress.toLong() + PROGRESS_OFFSET)) * SEED_MULTIPLIER
            }
        }
        return seed
    }

    private const val PLAYOUT_STEP_CAP = 80
    private const val YARD = -1
    private const val FINISHED = 57
    private const val FINISHED_TOKEN_SCORE = 150
    private const val TOKEN_ON_TRACK_SCORE = 12
    private const val PROGRESS_SCORE = 2
    private const val PROGRESS_OFFSET = 2L
    private const val SEED_MULTIPLIER = -7046029254386353131L
    private const val PLAYER_MULTIPLIER = -4658895280553007687L
    private const val ROLL_MULTIPLIER = -7723592293110705685L
}
