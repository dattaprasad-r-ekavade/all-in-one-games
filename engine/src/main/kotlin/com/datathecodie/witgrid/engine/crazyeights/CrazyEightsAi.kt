package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object CrazyEightsAi {
    private val deck = CrazyEightsRules.createDeck()

    /**
     * Picks the pack's policy move. [seed] must be derived from this match's seed and move count,
     * never a constant. Medium and Hard sometimes play the pack below; Easy and Expert do not.
     * A winning play is never given up.
     */
    fun chooseAction(state: CrazyEightsState, strength: Pack, seed: Long): CrazyEightsAction? {
        val legal = CrazyEightsRules.legalActions(state)
        if (legal.isEmpty()) return null
        val preferred = CrazyEightsPolicy.preferredAction(state, strength)
        val weaker = CrazyEightsPolicy.weakerPack(strength) ?: return preferred
        val percent = CrazyEightsPolicy.weakMovePercent(strength)
        if (percent == 0) return preferred
        val lower = CrazyEightsPolicy.preferredAction(state, weaker)
        if (lower == preferred) return preferred
        return if (SplitMix64(seed).nextInt(100) < percent) lower else preferred
    }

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
}
