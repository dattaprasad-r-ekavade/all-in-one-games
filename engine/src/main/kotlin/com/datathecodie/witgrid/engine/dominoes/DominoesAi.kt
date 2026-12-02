package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object DominoesAi {
    fun chooseAction(state: DominoesState, strength: Pack): DominoesAction? {
        val player = DominoesEngine.sideToMove(state) ?: return null
        val legal = DominoesEngine.legalActions(state)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.single()
        if (strength != Pack.EXPERT) return DominoesPolicy.preferredAction(state, strength)
        return DominoesSearch.choose(state, player.id, legal, actionSeed(state, strength))
    }

    internal fun determinise(
        state: DominoesState,
        player: MatchPlayer,
        rng: SplitMix64,
    ): DominoesState {
        require(player.id in state.hands.indices)
        val opponentSeat = 1 - player.id
        val knownTiles = state.hands[player.id] + state.chain.map(DominoPlacement::tile)
        val unknownTiles = DominoesRules.fullSet
            .filterNot { tile -> tile in knownTiles }
            .toMutableList()
        for (index in unknownTiles.lastIndex downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val tile = unknownTiles[index]
            unknownTiles[index] = unknownTiles[swapIndex]
            unknownTiles[swapIndex] = tile
        }

        val hands = state.hands.toMutableList()
        val opponentHandSize = state.hands[opponentSeat].size
        hands[opponentSeat] = unknownTiles.take(opponentHandSize)
        val sampled = state.copy(
            hands = hands,
            boneyard = unknownTiles.drop(opponentHandSize),
            turn = player.id,
        )
        DominoesRules.validate(sampled)
        return sampled
    }

    private fun actionSeed(state: DominoesState, strength: Pack): Long =
        state.match.seed xor
            (state.actionCount.toLong() * ACTION_SEED_MULTIPLIER) xor
            (state.turn.toLong() shl 32) xor
            strength.ordinal.toLong()

    private const val ACTION_SEED_MULTIPLIER = -7046029254386353131L
}
