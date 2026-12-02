package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

object SpadesStateCodec {
    private const val MAGIC = 0x57535044 // "WSPD"
    private const val VERSION = 2
    private const val MAX_SAVE_BYTES = 1_048_576
    private const val ALL_SUITS_MASK = (1 shl 4) - 1

    fun encode(state: SpadesState): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeByte(VERSION)
            output.writeLong(state.match.seed)
            output.writeByte(state.match.strength.ordinal)
            output.writeInt(state.handNumber)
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
            state.teamBags.forEach(output::writeByte)
            output.writeBoolean(state.spadesBroken)
            state.voidSuits.forEach { output.writeByte(suitMask(it)) }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): SpadesState {
        require(bytes.size <= MAX_SAVE_BYTES) { "State save is too large" }
        try {
            return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                require(input.readInt() == MAGIC) { "State save belongs to another game" }
                val version = input.readUnsignedByte()
                require(version == VERSION) { "Unsupported state save version: $version" }

                val match = SpadesMatch(
                    input.readLong(),
                    Pack.entries.getOrNull(input.readUnsignedByte())
                        ?: throw IllegalArgumentException("Invalid strength"),
                )
                val handNumber = input.readInt().also {
                    require(it >= 0) { "Hand number must not be negative: $it" }
                }
                val hands = List(SpadesRules.SEAT_COUNT) { readCards(input) }
                val bids = List(SpadesRules.SEAT_COUNT) {
                    if (input.readBoolean()) input.readUnsignedByte() else null
                }
                require(bids.all { it == null || it in 0..SpadesRules.TRICKS_PER_HAND })
                val firstNullBid = bids.indexOfFirst { it == null }
                if (firstNullBid >= 0) {
                    require(bids.drop(firstNullBid).all { it == null }) { "Bid sequence contains a gap" }
                }
                val tricksWon = List(SpadesRules.SEAT_COUNT) { input.readUnsignedByte() }
                val trickSize = input.readUnsignedByte()
                require(trickSize <= SpadesRules.SEAT_COUNT)
                val trick = List(trickSize) {
                    val seat = input.readUnsignedByte()
                    require(seat in 0 until SpadesRules.SEAT_COUNT)
                    SpadesPlay(seat, readCard(input))
                }
                val leader = input.readUnsignedByte()
                val turn = input.readUnsignedByte()
                val completed = input.readUnsignedByte()
                val scores = List(2) { input.readInt() }
                val bags = List(2) {
                    input.readUnsignedByte().also { bagCount ->
                        require(bagCount in 0 until SpadesRules.BAG_PENALTY_THRESHOLD) {
                            "Bag count out of range: $bagCount"
                        }
                    }
                }
                val spadesBroken = input.readBoolean()
                val voidSuits = List(SpadesRules.SEAT_COUNT) { readVoidSuits(input) }
                require(input.available() == 0) { "State save contains trailing data" }

                validate(hands, bids, tricksWon, trick, leader, turn, completed, scores, voidSuits)
                SpadesState(
                    match = match,
                    hands = hands,
                    bids = bids,
                    tricksWon = tricksWon,
                    currentTrick = trick,
                    leader = leader,
                    turn = turn,
                    completedTricks = completed,
                    teamScores = scores,
                    spadesBroken = spadesBroken,
                    teamBags = bags,
                    handNumber = handNumber,
                    voidSuits = voidSuits,
                )
            }
        } catch (exception: IllegalArgumentException) {
            throw exception
        } catch (exception: IOException) {
            throw IllegalArgumentException("Malformed state save", exception)
        }
    }

    private fun validate(
        hands: List<List<Card>>,
        bids: List<Int?>,
        tricksWon: List<Int>,
        trick: List<SpadesPlay>,
        leader: Int,
        turn: Int,
        completed: Int,
        scores: List<Int>,
        voidSuits: List<Set<Suit>>,
    ) {
        require(leader in 0 until SpadesRules.SEAT_COUNT && turn in 0 until SpadesRules.SEAT_COUNT)
        require(completed in 0..SpadesRules.TRICKS_PER_HAND)
        require(tricksWon.sum() == completed)
        require(trick.map { it.seat }.distinct().size == trick.size) { "Duplicate seat in current trick" }
        for (seat in 0 until SpadesRules.SEAT_COUNT) {
            val playedInTrick = if (trick.size < SpadesRules.SEAT_COUNT && trick.any { it.seat == seat }) 1 else 0
            val expectedSize = SpadesRules.TRICKS_PER_HAND - completed - playedInTrick
            require(hands[seat].size == expectedSize) {
                "Seat $seat hand size ${hands[seat].size} does not match expected $expectedSize"
            }
            require(hands[seat].none { it.suit in voidSuits[seat] }) {
                "Seat $seat hand contains a card in a publicly void suit"
            }
        }
        require((hands.flatten() + trick.map { it.card }).distinctBy { it.suit to it.rank }.size ==
            hands.flatten().size + trick.size)
        require(hands.flatten().all { it.faceUp } && trick.all { it.card.faceUp })
        require(stateTurnIsConsistent(bids, trick, turn, leader, completed))
        if (completed == SpadesRules.TRICKS_PER_HAND) {
            require(SpadesRules.isMatchOver(scores)) {
                "Completed state must satisfy match-end score rules"
            }
        } else {
            require(!SpadesRules.isMatchOver(scores)) {
                "Ongoing state cannot already be at match-end score"
            }
        }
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

    private fun suitMask(suits: Set<Suit>): Int {
        var mask = 0
        for (suit in suits) {
            mask = mask or (1 shl suit.ordinal)
        }
        return mask
    }

    private fun readVoidSuits(input: DataInputStream): Set<Suit> {
        val mask = input.readUnsignedByte()
        require(mask and ALL_SUITS_MASK == mask) { "Invalid void suit mask: $mask" }
        return Suit.entries.filterTo(LinkedHashSet()) { (mask and (1 shl it.ordinal)) != 0 }
    }

    private fun stateTurnIsConsistent(
        bids: List<Int?>,
        trick: List<SpadesPlay>,
        turn: Int,
        leader: Int,
        completed: Int,
    ): Boolean {
        if (completed == SpadesRules.TRICKS_PER_HAND) return trick.size == SpadesRules.SEAT_COUNT && bids.none { it == null }
        if (bids.any { it == null }) return trick.isEmpty() && completed == 0 && turn == bids.indexOfFirst { it == null }
        if (trick.size == SpadesRules.SEAT_COUNT) {
            val winner = SpadesRules.trickWinner(trick)
            val previousLeader = trick.first().seat
            return leader == winner && turn == winner && trick.map { it.seat } ==
                trick.indices.map { (previousLeader + it) % SpadesRules.SEAT_COUNT }
        }
        if (trick.isEmpty()) return turn == leader
        return turn == (trick.last().seat + 1) % SpadesRules.SEAT_COUNT &&
            trick.map { it.seat } == trick.indices.map { (leader + it) % SpadesRules.SEAT_COUNT }
    }
}
