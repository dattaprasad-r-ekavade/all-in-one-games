package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

object CrazyEightsEngine : MatchEngine<CrazyEightsMatch, CrazyEightsState, CrazyEightsAction> {
    override val id: String = "crazyeights"

    override fun newMatch(seed: Long, strength: Pack): CrazyEightsMatch = CrazyEightsMatch(seed, strength)

    override fun initialState(match: CrazyEightsMatch): CrazyEightsState {
        val deck = CrazyEightsRules.createDeck().toMutableList()
        val rng = SplitMix64(match.seed)
        for (index in deck.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = deck[index]
            deck[index] = deck[other]
            deck[other] = temporary
        }
        val hands = List(CrazyEightsRules.PLAYER_COUNT) { ArrayList<CrazyEightsCard>() }
        repeat(CrazyEightsRules.STARTING_HAND_SIZE) {
            for (player in hands.indices) hands[player].add(deck.removeAt(deck.lastIndex))
        }
        val openingIndex = deck.indexOfFirst { it.action == null }
        val opening = deck.removeAt(openingIndex)
        return CrazyEightsState(
            match = match,
            hands = hands.map { it.toList() },
            stock = deck,
            discard = listOf(opening),
            activeSuit = requireNotNull(opening.suit),
            currentPlayer = 0,
        )
    }

    override fun matchOf(state: CrazyEightsState): CrazyEightsMatch = state.match

    override fun players(match: CrazyEightsMatch): List<MatchPlayer> = CrazyEightsRules.players

    override fun sideToMove(state: CrazyEightsState): MatchPlayer? =
        if (CrazyEightsRules.isFinished(state)) null else CrazyEightsRules.players[state.currentPlayer]

    override fun legalActions(state: CrazyEightsState): List<CrazyEightsAction> =
        CrazyEightsRules.legalActions(state)

    override fun applyAction(state: CrazyEightsState, action: CrazyEightsAction): CrazyEightsState =
        CrazyEightsRules.applyAction(state, action)

    override fun outcome(state: CrazyEightsState): MatchOutcome = when {
        state.winner == null && !CrazyEightsRules.isFinished(state) -> MatchOutcome.ONGOING
        state.winner == null -> MatchOutcome.DRAW
        state.winner == 0 -> MatchOutcome.WIN
        else -> MatchOutcome.LOSS
    }

    /** The search seed comes from this match's seed and move count, so saved states replay choices. */
    override fun computerAction(state: CrazyEightsState, strength: Pack): CrazyEightsAction? =
        CrazyEightsAi.chooseAction(
            state = state,
            strength = strength,
            seed = state.match.seed xor state.moveCount.toLong(),
        )

    override fun encodeState(state: CrazyEightsState): ByteArray = CrazyEightsStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): CrazyEightsState = CrazyEightsStateCodec.decode(bytes)
}
