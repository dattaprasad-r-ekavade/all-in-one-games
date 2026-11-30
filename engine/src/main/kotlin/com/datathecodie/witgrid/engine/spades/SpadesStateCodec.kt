package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

object SpadesStateCodec {
    private const val MAGIC = 0x57535044

    fun encode(state: SpadesState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        for (hand in state.hands) writeCards(output, hand)
        for (bid in state.bids) {
            output.writeBoolean(bid != null)
            if (bid != null) output.writeByte(bid)
        }
        state.tricksWon.forEach(output::writeByte)
        output.writeByte(state.currentTrick.size)
        state.currentTrick.forEach { play ->
            output.writeByte(play.seat)
            writeCard(output, play.card)
        }
        output.writeByte(state.leader)
        output.writeByte(state.turn)
        output.writeByte(state.completedTricks)
        state.teamScores.forEach(output::writeInt)
        output.writeBoolean(state.spadesBroken)
    }

    fun decode(bytes: ByteArray): SpadesState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = SpadesMatch(input.readLong(), Pack.entries.getOrNull(input.readUnsignedByte())
            ?: throw IllegalArgumentException("Invalid strength"))
        val hands = List(SpadesRules.SEAT_COUNT) { readCards(input) }
        val bids = List(SpadesRules.SEAT_COUNT) {
            if (input.readBoolean()) input.readUnsignedByte() else null
        }
        require(bids.all { it == null || it in 0..SpadesRules.TRICKS_PER_HAND })
        val tricksWon = List(SpadesRules.SEAT_COUNT) { input.readUnsignedByte() }
        val trickSize = input.readUnsignedByte()
        require(trickSize < SpadesRules.SEAT_COUNT)
        val trick = List(trickSize) {
            val seat = input.readUnsignedByte()
            require(seat in 0 until SpadesRules.SEAT_COUNT)
            SpadesPlay(seat, readCard(input))
        }
        val leader = input.readUnsignedByte()
        val turn = input.readUnsignedByte()
        val completed = input.readUnsignedByte()
        val scores = List(2) { input.readInt() }
        val spadesBroken = input.readBoolean()
        require(leader in 0 until SpadesRules.SEAT_COUNT && turn in 0 until SpadesRules.SEAT_COUNT)
        require(completed in 0..SpadesRules.TRICKS_PER_HAND)
        require(tricksWon.sum() == completed)
        require(hands.sumOf { it.size } + completed * SpadesRules.SEAT_COUNT + trick.size == DeckSize)
        require((hands.flatten() + trick.map { it.card }).distinctBy { it.suit to it.rank }.size ==
            hands.flatten().size + trick.size)
        require(hands.flatten().all { it.faceUp } && trick.all { it.card.faceUp })
        require(stateTurnIsConsistent(bids, trick, turn, leader, completed))
        if (completed == SpadesRules.TRICKS_PER_HAND) {
            require(scores == SpadesRules.scoreHand(bids, tricksWon))
        } else {
            require(scores == listOf(0, 0))
        }
        SpadesState(match, hands, bids, tricksWon, trick, leader, turn, completed, scores, spadesBroken)
    }

    private fun writeCards(output: DataOutputStream, cards: List<Card>) {
        output.writeByte(cards.size)
        cards.forEach { writeCard(output, it) }
    }

    private fun readCards(input: DataInputStream): List<Card> {
        val count = input.readUnsignedByte()
        require(count <= SpadesRules.TRICKS_PER_HAND)
        return List(count) { readCard(input) }
    }

    private fun writeCard(output: DataOutputStream, card: Card) {
        output.writeByte(card.rank)
        output.writeByte(card.suit.ordinal)
        output.writeBoolean(card.faceUp)
    }

    private fun readCard(input: DataInputStream): Card {
        val rank = input.readUnsignedByte()
        val suit = Suit.entries.getOrNull(input.readUnsignedByte())
            ?: throw IllegalArgumentException("Invalid suit")
        return Card(rank, suit, input.readBoolean())
    }

    private fun stateTurnIsConsistent(
        bids: List<Int?>,
        trick: List<SpadesPlay>,
        turn: Int,
        leader: Int,
        completed: Int,
    ): Boolean {
        if (completed == SpadesRules.TRICKS_PER_HAND) return trick.isEmpty() && bids.none { it == null }
        if (bids.any { it == null }) return trick.isEmpty() && completed == 0 && turn == bids.indexOfFirst { it == null }
        if (trick.isEmpty()) return turn == leader
        return turn == (trick.last().seat + 1) % SpadesRules.SEAT_COUNT &&
            trick.map { it.seat } == trick.indices.map { (leader + it) % SpadesRules.SEAT_COUNT }
    }

    private const val DeckSize = 52
}
