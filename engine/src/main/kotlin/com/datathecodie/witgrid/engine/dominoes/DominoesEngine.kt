package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack

/** Draw game only. A seat that cannot place draws; there is no separate block variant. */
object DominoesEngine : MatchEngine<DominoesMatch, DominoesState, DominoesAction> {
    override val id: String = "dominoes"

    override fun newMatch(seed: Long, strength: Pack): DominoesMatch = DominoesMatch(seed, strength)

    override fun initialState(match: DominoesMatch): DominoesState {
        val tiles = DominoesRules.shuffledSet(match.seed)
        val hands = listOf(tiles.take(HAND_SIZE), tiles.drop(HAND_SIZE).take(HAND_SIZE))
        val boneyard = tiles.drop(HAND_SIZE * DominoesRules.PLAYER_COUNT)
        val firstSeat = openingSeat(hands)
        return DominoesState(match, hands, emptyList(), boneyard, firstSeat).also(DominoesRules::validate)
    }

    override fun matchOf(state: DominoesState): DominoesMatch = state.match

    override fun players(match: DominoesMatch): List<MatchPlayer> = listOf(human, computer)

    override fun sideToMove(state: DominoesState): MatchPlayer? {
        val settledState = settled(state)
        return when {
            settledState.winnerSeat != null || DominoesRules.isBlocked(settledState) -> null
            else -> players(settledState.match)[settledState.turn]
        }
    }

    override fun legalActions(state: DominoesState): List<DominoesAction> {
        val settledState = settled(state)
        if (settledState.winnerSeat != null || DominoesRules.isBlocked(settledState)) return emptyList()
        val placements = DominoesRules.legalPlacements(settledState)
        return if (placements.isNotEmpty()) placements else listOf(DominoesAction.Draw)
    }

    override fun applyAction(state: DominoesState, action: DominoesAction): DominoesState {
        val settledState = settled(state)
        require(action in legalActions(settledState)) { "Action is not legal in this position" }
        val currentHand = settledState.hands[settledState.turn]
        val next = when (action) {
            DominoesAction.Draw -> {
                val hands = settledState.hands.toMutableList()
                hands[settledState.turn] = currentHand + settledState.boneyard.first()
                advance(
                    settledState.copy(
                        hands = hands,
                        boneyard = settledState.boneyard.drop(1),
                        actionCount = settledState.actionCount + 1,
                    ),
                )
            }
            is DominoesAction.Place -> {
                val tile = action.tile
                val hands = settledState.hands.toMutableList()
                hands[settledState.turn] = currentHand - tile
                val placement = DominoesRules.placement(tile, settledState.chain, action.end)
                val chain = when (action.end) {
                    DominoEnd.LEFT -> listOf(placement) + settledState.chain
                    DominoEnd.RIGHT -> settledState.chain + placement
                }
                if (hands[settledState.turn].isEmpty()) {
                    settledState.copy(
                        hands = hands,
                        chain = chain,
                        winnerSeat = settledState.turn,
                        actionCount = settledState.actionCount + 1,
                    )
                } else {
                    advance(
                        settledState.copy(
                            hands = hands,
                            chain = chain,
                            turn = 1 - settledState.turn,
                            actionCount = settledState.actionCount + 1,
                        ),
                    )
                }
            }
        }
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

    override fun computerAction(state: DominoesState, strength: Pack): DominoesAction? {
        return DominoesAi.chooseAction(state, strength)
    }

    override fun encodeState(state: DominoesState): ByteArray = DominoesCodec.encode(state)

    override fun decodeState(bytes: ByteArray): DominoesState = DominoesCodec.decode(bytes)

    private fun advance(state: DominoesState): DominoesState {
        if (DominoesRules.legalPlacements(state).isNotEmpty() || state.boneyard.isNotEmpty()) return state
        val otherTurn = state.copy(turn = 1 - state.turn)
        return if (DominoesRules.legalPlacements(otherTurn).isNotEmpty()) otherTurn else state
    }

    private fun settled(state: DominoesState): DominoesState {
        if (state.winnerSeat != null || state.boneyard.isNotEmpty()) return state
        if (DominoesRules.legalPlacements(state).isNotEmpty()) return state
        val otherTurn = state.copy(turn = 1 - state.turn)
        return if (DominoesRules.legalPlacements(otherTurn).isNotEmpty()) otherTurn else state
    }

    private fun pipTotal(hand: List<DominoTile>): Int = hand.sumOf(DominoTile::pipCount)

    internal fun openingSeat(hands: List<List<DominoTile>>): Int {
        require(hands.size == DominoesRules.PLAYER_COUNT)
        return hands.indices.maxBy { seat -> starterRank(hands[seat]) }
    }

    /**
     * Any double outranks any mixed tile. The highest mixed pip sum is 11, so a double's
     * pip sum plus [DOUBLE_LEAD_BONUS] stays above every mixed tile, and a higher double
     * still outranks a lower one.
     */
    private fun starterRank(hand: List<DominoTile>): Int {
        val highestDouble = hand.filter { it.low == it.high }.maxOfOrNull(DominoTile::pipCount)
        val highestTile = hand.maxOfOrNull(DominoTile::pipCount) ?: -1
        return if (highestDouble != null) highestDouble + DOUBLE_LEAD_BONUS else highestTile
    }

    private const val HUMAN_ID = 0
    private const val COMPUTER_ID = 1
    private const val HAND_SIZE = 7
    private const val DOUBLE_LEAD_BONUS = 12
    private val human = MatchPlayer(HUMAN_ID, isHuman = true)
    private val computer = MatchPlayer(COMPUTER_ID, isHuman = false)
}
