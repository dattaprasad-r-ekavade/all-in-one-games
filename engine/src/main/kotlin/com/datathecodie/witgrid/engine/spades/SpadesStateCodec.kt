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
    private const val SINGLE_HAND_VERSION = 1
    private const val MATCH_VERSION = 2
    private const val VERSION = 3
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
            writeTrick(output, state.currentTrick)
            output.writeByte(state.leader)
            output.writeByte(state.turn)
            output.writeByte(state.completedTricks)
            state.teamScores.forEach(output::writeInt)
            state.teamBags.forEach(output::writeByte)
            output.writeBoolean(state.spadesBroken)
            state.voidSuits.forEach { output.writeByte(suitMask(it)) }
            writeTrick(output, state.lastTrick)
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): SpadesState {
        require(bytes.size <= MAX_SAVE_BYTES) { "State save is too large" }
        try {
            return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                require(input.readInt() == MAGIC) { "State save belongs to another game" }
                val version = input.readUnsignedByte()
                require(version in SINGLE_HAND_VERSION..VERSION) { "Unsupported state save version: $version" }

                val match = SpadesMatch(
                    input.readLong(),
                    Pack.entries.getOrNull(input.readUnsignedByte())
                        ?: throw IllegalArgumentException("Invalid strength"),
                )
                val handNumber = if (version >= MATCH_VERSION) input.readInt() else 0
                require(handNumber >= 0) { "Hand number must not be negative: $handNumber" }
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
                val savedTrick = readTrick(input)
                val hasLegacyCompletedTrick =
                    version == MATCH_VERSION && savedTrick.size == SpadesRules.SEAT_COUNT
                val leader = input.readUnsignedByte()
                val turn = input.readUnsignedByte()
                val completed = input.readUnsignedByte()
                val scores = List(2) { input.readInt() }
                val bags = List(2) {
                    val bagCount = if (version >= MATCH_VERSION) input.readUnsignedByte() else 0
                    require(bagCount in 0 until SpadesRules.BAG_PENALTY_THRESHOLD) {
                        "Bag count out of range: $bagCount"
                    }
                    bagCount
                }
                val spadesBroken = input.readBoolean()
                val voidSuits = List(SpadesRules.SEAT_COUNT) {
                    if (version >= MATCH_VERSION) readVoidSuits(input) else emptySet()
                }
                val lastTrick = when {
                    version == VERSION -> readTrick(input)
                    hasLegacyCompletedTrick -> savedTrick
                    else -> emptyList()
                }
                require(input.available() == 0) { "State save contains trailing data" }

                val state = SpadesState(
                    match = match,
                    hands = hands,
                    bids = bids,
                    tricksWon = tricksWon,
                    currentTrick = if (hasLegacyCompletedTrick) emptyList() else savedTrick,
                    leader = leader,
                    turn = turn,
                    completedTricks = completed,
                    teamScores = scores,
                    spadesBroken = spadesBroken,
                    teamBags = bags,
                    handNumber = handNumber,
                    voidSuits = voidSuits,
                    lastTrick = lastTrick,
                )
                validate(state)
                if (version == SINGLE_HAND_VERSION) migrateSingleHand(state) else validateMatchScores(state)
            }
        } catch (exception: IOException) {
            throw IllegalArgumentException("Malformed state save", exception)
        }
    }

    private fun validate(state: SpadesState) {
        val hands = state.hands
        val trick = state.currentTrick
        val lastTrick = state.lastTrick
        val leader = state.leader
        val turn = state.turn
        val completed = state.completedTricks
        require(leader in 0 until SpadesRules.SEAT_COUNT && turn in 0 until SpadesRules.SEAT_COUNT)
        require(completed in 0..SpadesRules.TRICKS_PER_HAND)
        require(state.tricksWon.sum() == completed)
        require(trick.size < SpadesRules.SEAT_COUNT) { "Current trick is already complete" }
        require(trick.map { it.seat }.distinct().size == trick.size) { "Duplicate seat in current trick" }
        if (lastTrick.isNotEmpty()) {
            require(lastTrick.size == SpadesRules.SEAT_COUNT && completed > 0) {
                "Last trick must be a completed trick in this hand"
            }
            require(seatsAreInOrder(lastTrick, lastTrick.first().seat)) { "Last trick seat order is invalid" }
        }
        for (seat in 0 until SpadesRules.SEAT_COUNT) {
            val playedInTrick = if (trick.any { it.seat == seat }) 1 else 0
            val expectedSize = SpadesRules.TRICKS_PER_HAND - completed - playedInTrick
            require(hands[seat].size == expectedSize) {
                "Seat $seat hand size ${hands[seat].size} does not match expected $expectedSize"
            }
            require(hands[seat].none { it.suit in state.voidSuits[seat] }) {
                "Seat $seat hand contains a card in a publicly void suit"
            }
        }
        val visibleCards = hands.flatten() + trick.map { it.card } + lastTrick.map { it.card }
        require(visibleCards.distinctBy { it.suit to it.rank }.size == visibleCards.size) {
            "A card appears more than once"
        }
        require(visibleCards.all { it.faceUp })
        require(stateTurnIsConsistent(state.bids, trick, turn, leader, completed))
    }

    private fun validateMatchScores(state: SpadesState): SpadesState {
        if (state.completedTricks == SpadesRules.TRICKS_PER_HAND) {
            require(SpadesRules.isMatchOver(state.teamScores)) {
                "Completed state must satisfy match-end score rules"
            }
        } else {
            require(!SpadesRules.isMatchOver(state.teamScores)) {
                "Ongoing state cannot already be at match-end score"
            }
        }
        return state
    }

    private fun migrateSingleHand(state: SpadesState): SpadesState {
        if (state.completedTricks < SpadesRules.TRICKS_PER_HAND) {
            require(state.teamScores == listOf(0, 0))
            return state
        }
        // Version 1 counted every trick toward the team contract and recorded no bags.
        val savedScores = (0..1).map { team ->
            val seats = state.bids.indices.filter { it % 2 == team }
            val contract = seats.sumOf { requireNotNull(state.bids[it]) }
            val tricks = seats.sumOf { state.tricksWon[it] }
            val contractScore = if (tricks >= contract) contract * 10 + tricks - contract else -contract * 10
            val nilScore = seats.filter { state.bids[it] == 0 }.sumOf { seat ->
                if (state.tricksWon[seat] == 0) SpadesRules.NIL_BONUS else -SpadesRules.NIL_BONUS
            }
            contractScore + nilScore
        }
        require(state.teamScores == savedScores) { "Single-hand save has invalid scores" }
        if (SpadesRules.isMatchOver(savedScores)) return state
        return SpadesRules.dealHand(state.match, handNumber = 1, teamScores = savedScores)
    }

    private fun writeTrick(output: DataOutputStream, trick: List<SpadesPlay>) {
        output.writeByte(trick.size)
        trick.forEach { play ->
            output.writeByte(play.seat)
            writeCard(output, play.card)
        }
    }

    private fun readTrick(input: DataInputStream): List<SpadesPlay> {
        val count = input.readUnsignedByte()
        require(count <= SpadesRules.SEAT_COUNT) { "Trick size out of range: $count" }
        return List(count) {
            val seat = input.readUnsignedByte()
            require(seat in 0 until SpadesRules.SEAT_COUNT)
            SpadesPlay(seat, readCard(input))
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
        if (completed == SpadesRules.TRICKS_PER_HAND) return trick.isEmpty() && bids.none { it == null }
        if (bids.any { it == null }) return trick.isEmpty() && completed == 0 && turn == bids.indexOfFirst { it == null }
        if (trick.isEmpty()) return turn == leader
        return turn == (trick.last().seat + 1) % SpadesRules.SEAT_COUNT && seatsAreInOrder(trick, leader)
    }

    private fun seatsAreInOrder(trick: List<SpadesPlay>, leader: Int): Boolean =
        trick.indices.all { index -> trick[index].seat == (leader + index) % SpadesRules.SEAT_COUNT }
}
