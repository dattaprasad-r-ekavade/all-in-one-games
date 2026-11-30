package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.DeterminisedMonteCarlo
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object CrazyEightsAi {
    private val deck = CrazyEightsRules.createDeck()
    private val search = DeterminisedMonteCarlo(
        engine = CrazyEightsEngine,
        determinise = ::determinise,
        terminalOutcome = ::terminalOutcome,
        stepCap = { _, _ -> MAX_PLAYOUT_STEPS },
        estimate = ::estimate,
        applyAction = ::applySimulated,
    )

    /**
     * Uses bounded Monte Carlo search. [seed] must be derived from this match's seed and move count,
     * never a constant.
     */
    fun chooseAction(state: CrazyEightsState, strength: Pack, seed: Long): CrazyEightsAction? =
        search.chooseAction(state, AiStrength.forPack(strength), seed)

    internal fun determinise(
        state: CrazyEightsState,
        player: MatchPlayer,
        rng: SplitMix64,
    ): CrazyEightsState {
        require(player.id in state.hands.indices)
        require(state.currentPlayer == player.id)

        val knownIds = (state.hands[player.id] + state.discard).map { it.id }.toSet()
        val unknownCards = deck.filterNot { it.id in knownIds }.toMutableList()
        val opponentCardCount = state.hands.indices
            .filter { it != player.id }
            .sumOf { state.hands[it].size }
        check(opponentCardCount + state.stock.size == unknownCards.size)

        for (index in unknownCards.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = unknownCards[index]
            unknownCards[index] = unknownCards[other]
            unknownCards[other] = temporary
        }

        var nextCardIndex = 0
        val hands = state.hands.mapIndexed { index, hand ->
            if (index == player.id) {
                hand
            } else {
                val endIndex = nextCardIndex + hand.size
                unknownCards.subList(nextCardIndex, endIndex).toList().also {
                    nextCardIndex = endIndex
                }
            }
        }

        return state.copy(
            hands = hands,
            stock = unknownCards.drop(nextCardIndex),
        )
    }

    /** Playout recycles draw from [rng] instead of the live match-seeded shuffle. */
    internal fun applySimulated(
        state: CrazyEightsState,
        action: CrazyEightsAction,
        rng: SplitMix64,
    ): CrazyEightsState = CrazyEightsRules.applyAction(state, action, rng)

    private fun terminalOutcome(state: CrazyEightsState, player: MatchPlayer): MatchOutcome =
        CrazyEightsRules.outcomeFor(state, player.id)

    private fun estimate(state: CrazyEightsState, player: MatchPlayer): Int {
        val opponents = state.hands.indices
            .filter { it != player.id }
            .map { state.hands[it].size }
        if (opponents.isEmpty()) return 0

        val nearestOpponent = opponents.minOrNull() ?: return 0
        val averageOpponent = opponents.sum() / opponents.size
        val weightedOpponentHand = (averageOpponent * 2 + nearestOpponent) / 3
        return ((weightedOpponentHand - state.hands[player.id].size) * SCORE_PER_CARD)
            .coerceIn(-MAX_ESTIMATE, MAX_ESTIMATE)
    }

    private const val MAX_PLAYOUT_STEPS = 96
    private const val SCORE_PER_CARD = 3
    private const val MAX_ESTIMATE = 99
}
