package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.DeterminisedMonteCarlo
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object DominoesAi {
    private val search = DeterminisedMonteCarlo(
        engine = DominoesEngine,
        determinise = ::determinise,
        terminalOutcome = ::outcomeFor,
        stepCap = { state, _ ->
            (state.hands.sumOf { hand -> hand.size } + 2 * state.boneyard.size).coerceAtLeast(1)
        },
        estimate = ::estimate,
    )

    fun chooseAction(state: DominoesState, strength: Pack): DominoesAction? =
        search.chooseAction(state, AiStrength.forPack(strength), aiSeed(state, strength))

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

    private fun outcomeFor(state: DominoesState, player: MatchPlayer): MatchOutcome {
        if (state.winnerSeat != null) {
            return if (state.winnerSeat == player.id) MatchOutcome.WIN else MatchOutcome.LOSS
        }
        if (!DominoesRules.isBlocked(state)) return MatchOutcome.ONGOING

        val ownPips = pipTotal(state.hands[player.id])
        val opponentPips = pipTotal(state.hands[1 - player.id])
        return when {
            ownPips < opponentPips -> MatchOutcome.WIN
            ownPips > opponentPips -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    private fun estimate(state: DominoesState, player: MatchPlayer): Int {
        val ownHand = state.hands[player.id]
        val opponentHand = state.hands[1 - player.id]
        val pipAdvantage = pipTotal(opponentHand) - pipTotal(ownHand)
        val tileAdvantage = opponentHand.size - ownHand.size
        val ownPlayable = DominoesRules.legalPlacements(state, player.id)
            .map { action -> action.tile }
            .toSet()
            .size
        val opponentPlayable = DominoesRules.legalPlacements(state, 1 - player.id)
            .map { action -> action.tile }
            .toSet()
            .size
        val mobilityAdvantage = ownPlayable - opponentPlayable

        return (pipAdvantage * PIP_WEIGHT + tileAdvantage * TILE_WEIGHT + mobilityAdvantage * MOBILITY_WEIGHT)
            .coerceIn(-ESTIMATE_LIMIT, ESTIMATE_LIMIT)
    }

    private fun pipTotal(hand: List<DominoTile>): Int = hand.sumOf(DominoTile::pipCount)

    private fun aiSeed(state: DominoesState, strength: Pack): Long =
        state.match.seed xor
            (state.actionCount.toLong() * ACTION_SEED_MULTIPLIER) xor
            (state.turn.toLong() shl 32) xor
            strength.ordinal.toLong()

    private const val PIP_WEIGHT = 2
    private const val TILE_WEIGHT = 5
    private const val MOBILITY_WEIGHT = 3
    private const val ESTIMATE_LIMIT = 80
    private const val ACTION_SEED_MULTIPLIER = -7046029254386353131L
}
