package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

internal data class NimPile(val seed: Long, val strength: Pack, val stones: Int)

internal data class NimPosition(
    val pile: NimPile,
    val remaining: Int,
    val turn: MatchPlayer,
)

/** Take one or two stones. The player who takes the last stone wins. */
internal object NimMatch : MatchEngine<NimPile, NimPosition, Int> {
    private val seats = listOf(MatchPlayer(0, true), MatchPlayer(1, false))
    private val search = AlphaBeta(this, evaluate = { _, _ -> 0 })
    override val id = "test-nim"

    override fun newMatch(seed: Long, strength: Pack): NimPile =
        NimPile(seed, strength, 2 + SplitMix64(seed).nextInt(4))

    override fun initialState(match: NimPile) = NimPosition(match, match.stones, seats.first())
    override fun matchOf(state: NimPosition) = state.pile
    override fun players(match: NimPile) = seats
    override fun sideToMove(state: NimPosition) = state.turn.takeIf { state.remaining > 0 }
    override fun legalActions(state: NimPosition) = (1..minOf(2, state.remaining)).toList()

    override fun applyAction(state: NimPosition, action: Int): NimPosition {
        require(action in legalActions(state))
        return state.copy(remaining = state.remaining - action, turn = seats[1 - state.turn.id])
    }

    override fun outcome(state: NimPosition): MatchOutcome = outcomeFor(state, seats.first())

    fun outcomeFor(state: NimPosition, player: MatchPlayer): MatchOutcome = when {
        state.remaining > 0 -> MatchOutcome.ONGOING
        state.turn == player -> MatchOutcome.LOSS
        else -> MatchOutcome.WIN
    }

    override fun computerAction(state: NimPosition, strength: Pack): Int? =
        search.chooseAction(state, AiStrength.forPack(strength), state.pile.seed xor state.remaining.toLong())

    override fun encodeState(state: NimPosition): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.pile.seed)
        output.writeUTF(state.pile.strength.name)
        output.writeInt(state.pile.stones)
        output.writeInt(state.remaining)
        output.writeInt(state.turn.id)
    }

    override fun decodeState(bytes: ByteArray): NimPosition = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val pile = NimPile(input.readLong(), Pack.valueOf(input.readUTF()), input.readInt())
        val remaining = input.readInt()
        require(pile.stones > 0 && remaining in 0..pile.stones)
        val turn = requireNotNull(seats.getOrNull(input.readInt()))
        NimPosition(pile, remaining, turn)
    }

    private const val MAGIC = 0x544E494D
}
