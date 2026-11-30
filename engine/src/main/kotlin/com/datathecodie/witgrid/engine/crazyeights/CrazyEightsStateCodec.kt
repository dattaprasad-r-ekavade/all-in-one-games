package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

object CrazyEightsStateCodec {
    private const val MAGIC = 0x57434538 // "WCE8"

    /** Payload version 2 stores the action count used by the 300-action ending. */
    internal const val FORMAT_VERSION = 2

    fun encode(state: CrazyEightsState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeInt(FORMAT_VERSION)
        output.writeLong(state.match.seed)
        output.writeUTF(state.match.strength.name)
        writeCardLists(output, state.hands)
        writeCardList(output, state.stock)
        writeCardList(output, state.discard)
        output.writeByte(state.activeSuit.ordinal)
        output.writeInt(state.currentPlayer)
        output.writeInt(state.direction)
        output.writeInt(state.winner ?: NO_WINNER)
        output.writeInt(state.consecutivePasses)
        output.writeInt(state.shuffleCount)
        output.writeInt(state.moveCount)
    }

    fun decode(bytes: ByteArray): CrazyEightsState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val formatVersion = input.readInt()
        require(formatVersion == FORMAT_VERSION) { "Unsupported Crazy Eights save version: $formatVersion" }
        val match = CrazyEightsMatch(input.readLong(), Pack.valueOf(input.readUTF()))
        val hands = readCardLists(input)
        val stock = readCardList(input)
        val discard = readCardList(input)
        val suitOrdinal = input.readUnsignedByte()
        require(suitOrdinal in Suit.entries.indices) { "Invalid active suit: $suitOrdinal" }
        val currentPlayer = input.readInt()
        val direction = input.readInt()
        val winnerValue = input.readInt()
        val winner = winnerValue.takeUnless { it == NO_WINNER }
        val consecutivePasses = input.readInt()
        val shuffleCount = input.readInt()
        val moveCount = input.readInt()
        require(hands.size == CrazyEightsRules.PLAYER_COUNT) { "Invalid hand count: ${hands.size}" }
        require(discard.isNotEmpty()) { "Discard pile must not be empty" }
        require(currentPlayer in hands.indices) { "Invalid current player: $currentPlayer" }
        require(direction == 1 || direction == -1) { "Invalid direction: $direction" }
        require(winner == null || winner in hands.indices) { "Invalid winner: $winner" }
        require(consecutivePasses in 0..CrazyEightsRules.PLAYER_COUNT)
        require(shuffleCount >= 0 && moveCount >= 0)
        val state = CrazyEightsState(
            match,
            hands,
            stock,
            discard,
            Suit.entries[suitOrdinal],
            currentPlayer,
            direction,
            winner,
            consecutivePasses,
            shuffleCount,
            moveCount,
        )
        validateCards(state)
        validateHands(state)
        state
    }

    private fun writeCardLists(output: DataOutputStream, cardLists: List<List<CrazyEightsCard>>) {
        output.writeInt(cardLists.size)
        cardLists.forEach { writeCardList(output, it) }
    }

    private fun writeCardList(output: DataOutputStream, cards: List<CrazyEightsCard>) {
        output.writeInt(cards.size)
        cards.forEach { output.writeInt(it.id) }
    }

    private fun readCardLists(input: DataInputStream): List<List<CrazyEightsCard>> {
        val count = input.readInt()
        require(count in 0..CrazyEightsRules.PLAYER_COUNT) { "Invalid hand count: $count" }
        return List(count) { readCardList(input) }
    }

    private fun readCardList(input: DataInputStream): List<CrazyEightsCard> {
        val count = input.readInt()
        require(count in 0..CrazyEightsRules.TOTAL_CARDS) { "Invalid card count: $count" }
        val cards = CrazyEightsRules.createDeck().associateBy { it.id }
        return List(count) {
            val id = input.readInt()
            cards[id] ?: throw IllegalArgumentException("Invalid card id: $id")
        }
    }

    private fun validateHands(state: CrazyEightsState) {
        val emptySeats = state.hands.indices.filter { state.hands[it].isEmpty() }
        if (state.winner == null) {
            require(emptySeats.isEmpty()) { "Empty hand without a winner" }
        } else {
            require(emptySeats == listOf(state.winner)) { "Winner does not match the empty hand" }
        }
    }

    private fun validateCards(state: CrazyEightsState) {
        val ids = state.hands.flatten().map { it.id } + state.stock.map { it.id } + state.discard.map { it.id }
        require(ids.size == CrazyEightsRules.TOTAL_CARDS) { "Expected ${CrazyEightsRules.TOTAL_CARDS} cards, got ${ids.size}" }
        require(ids.toSet().size == CrazyEightsRules.TOTAL_CARDS) { "Card appears in more than one pile" }
        require(ids.toSet() == CrazyEightsRules.createDeck().map { it.id }.toSet()) { "State is missing a card" }
    }

    private const val NO_WINNER = -1
}
