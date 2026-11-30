package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit

data class CrazyEightsState(
    val match: CrazyEightsMatch,
    val hands: List<List<CrazyEightsCard>>,
    /** The next card drawn is the last element. */
    val stock: List<CrazyEightsCard>,
    /** The top discard is the last element. */
    val discard: List<CrazyEightsCard>,
    val activeSuit: Suit,
    val currentPlayer: Int,
    val direction: Int = 1,
    val winner: Int? = null,
    val consecutivePasses: Int = 0,
    val shuffleCount: Int = 0,
    val moveCount: Int = 0,
) {
    init {
        require(hands.size == CrazyEightsRules.PLAYER_COUNT)
        require(currentPlayer in hands.indices)
        require(direction == 1 || direction == -1)
        require(winner == null || winner in hands.indices)
        require(consecutivePasses in 0..CrazyEightsRules.PLAYER_COUNT)
        require(shuffleCount >= 0 && moveCount >= 0)
    }
}
