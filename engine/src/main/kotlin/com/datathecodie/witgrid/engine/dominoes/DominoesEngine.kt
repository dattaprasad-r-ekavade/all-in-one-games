package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

object DominoesEngine : MatchEngine<DominoesMatch, DominoesState, DominoesAction> {
    override val id: String = "dominoes"

    override fun newMatch(seed: Long, strength: Pack): DominoesMatch = DominoesMatch(seed, strength)

    override fun initialState(match: DominoesMatch): DominoesState {
        val tiles = DominoesRules.shuffledSet(match.seed)
        val hands = listOf(tiles.take(HAND_SIZE), tiles.drop(HAND_SIZE).take(HAND_SIZE))
        val boneyard = tiles.drop(HAND_SIZE * DominoesRules.PLAYER_COUNT)
        val firstSeat = hands.indices.maxBy { seat -> starterRank(hands[seat]) }
        return DominoesState(match, hands, emptyList(), boneyard, firstSeat).also(DominoesRules::validate)
    }

    override fun matchOf(state: DominoesState): DominoesMatch = state.match

    override fun players(match: DominoesMatch): List<MatchPlayer> = listOf(human, computer)

    override fun sideToMove(state: DominoesState): MatchPlayer? = when {
        state.winnerSeat != null || DominoesRules.isBlocked(state) -> null
        else -> players(state.match)[state.turn]
    }

    override fun legalActions(state: DominoesState): List<DominoesAction> {
        if (sideToMove(state) == null) return emptyList()
        val placements = DominoesRules.legalPlacements(state)
        return if (placements.isNotEmpty()) placements else listOf(DominoesAction.Draw)
    }

    override fun applyAction(state: DominoesState, action: DominoesAction): DominoesState {
        require(action in legalActions(state)) { "Action is not legal in this position" }
        val currentHand = state.hands[state.turn]
        val next = when (action) {
            DominoesAction.Draw -> {
                val hands = state.hands.toMutableList()
                hands[state.turn] = currentHand + state.boneyard.first()
                advance(
                    state.copy(
                        hands = hands,
                        boneyard = state.boneyard.drop(1),
                        actionCount = state.actionCount + 1,
                    ),
                )
            }
            is DominoesAction.Place -> {
                val tile = action.tile
                val hands = state.hands.toMutableList()
                hands[state.turn] = currentHand - tile
                val placement = DominoesRules.placement(tile, state.chain, action.end)
                val chain = when (action.end) {
                    DominoEnd.LEFT -> listOf(placement) + state.chain
                    DominoEnd.RIGHT -> state.chain + placement
                }
                if (hands[state.turn].isEmpty()) {
                    state.copy(
                        hands = hands,
                        chain = chain,
                        winnerSeat = state.turn,
                        actionCount = state.actionCount + 1,
                    )
                } else {
                    advance(
                        state.copy(
                            hands = hands,
                            chain = chain,
                            turn = 1 - state.turn,
                            actionCount = state.actionCount + 1,
                        ),
                    )
                }
            }
        }
        DominoesRules.validate(next)
        return next
    }

    override fun outcome(state: DominoesState): MatchOutcome = when {
        state.winnerSeat == HUMAN_ID -> MatchOutcome.WIN
        state.winnerSeat == COMPUTER_ID -> MatchOutcome.LOSS
        !DominoesRules.isBlocked(state) -> MatchOutcome.ONGOING
        pipTotal(state.hands[HUMAN_ID]) < pipTotal(state.hands[COMPUTER_ID]) -> MatchOutcome.WIN
        pipTotal(state.hands[HUMAN_ID]) > pipTotal(state.hands[COMPUTER_ID]) -> MatchOutcome.LOSS
        else -> MatchOutcome.DRAW
    }

    /** x1 supplies a deterministic legal opponent; x2 replaces this with the strength search. */
    override fun computerAction(state: DominoesState, strength: Pack): DominoesAction? {
        if (sideToMove(state) == null) return null
        val choices = legalActions(state)
        if (state.turn == COMPUTER_ID) return choices.first()
        val seed = state.match.seed xor state.actionCount.toLong() xor strength.ordinal.toLong()
        return choices[SplitMix64(seed).nextInt(choices.size)]
    }

    override fun encodeState(state: DominoesState): ByteArray = DominoesCodec.encode(state)

    override fun decodeState(bytes: ByteArray): DominoesState = DominoesCodec.decode(bytes)

    private fun advance(state: DominoesState): DominoesState {
        if (DominoesRules.legalPlacements(state).isNotEmpty() || state.boneyard.isNotEmpty()) return state
        val otherTurn = state.copy(turn = 1 - state.turn)
        return if (DominoesRules.legalPlacements(otherTurn).isNotEmpty()) otherTurn else state
    }

    private fun pipTotal(hand: List<DominoTile>): Int = hand.sumOf(DominoTile::pipCount)

    private fun starterRank(hand: List<DominoTile>): Int {
        val highestDouble = hand.filter { it.low == it.high }.maxOfOrNull(DominoTile::pipCount)
        return highestDouble ?: (hand.maxOfOrNull(DominoTile::pipCount) ?: -1)
    }

    private const val HUMAN_ID = 0
    private const val COMPUTER_ID = 1
    private const val HAND_SIZE = 7
    private val human = MatchPlayer(HUMAN_ID, isHuman = true)
    private val computer = MatchPlayer(COMPUTER_ID, isHuman = false)
}
