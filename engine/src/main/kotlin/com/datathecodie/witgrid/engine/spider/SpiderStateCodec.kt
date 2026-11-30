package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Versioned binary persistence codec for [SpiderState], retaining one prior state for Continue.
 */
object SpiderStateCodec {
    private const val MAGIC = 0x57535044 // "WSPD"

    /** Encodes [state] into a versioned binary payload. */
    fun encode(state: SpiderState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            writeState(output, state, includePrevious = true)
        }

    /** Decodes [bytes] into a [SpiderState], rejecting invalid or foreign payloads. */
    fun decode(bytes: ByteArray): SpiderState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            readState(input, includePrevious = true)
        }

    private fun writeState(output: DataOutputStream, state: SpiderState, includePrevious: Boolean) {
        output.writeUTF(SpiderCodec.encodePuzzle(state.puzzle))
        output.writeInt(state.tableau.size)
        for (pile in state.tableau) writeCardList(output, pile)
        output.writeInt(state.completedRuns.size)
        for (suit in state.completedRuns) {
            output.writeByte(suit.ordinal)
        }
        writeCardList(output, state.stock)
        output.writeInt(state.moveCount)
        output.writeInt(state.extraUndos)
        val previous = state.previousState.takeIf { includePrevious }
        output.writeBoolean(previous != null)
        if (previous != null) writeState(output, previous, includePrevious = false)
    }

    private fun readState(input: DataInputStream, includePrevious: Boolean): SpiderState {
        val puzzle = SpiderCodec.decodeLine(input.readUTF())
        val tableauSize = input.readInt()
        require(tableauSize == SpiderRules.TABLEAU_COLUMNS) {
            "Expected ${SpiderRules.TABLEAU_COLUMNS} tableau columns, got $tableauSize"
        }
        val tableau = ArrayList<List<Card>>(tableauSize)
        repeat(tableauSize) { tableau.add(readCardList(input)) }

        val completedCount = input.readInt()
        require(completedCount in 0..SpiderRules.TOTAL_SUIT_RUNS) {
            "Completed run count out of range: $completedCount"
        }
        val completedRuns = ArrayList<Suit>(completedCount)
        repeat(completedCount) {
            val suitOrdinal = input.readUnsignedByte()
            require(suitOrdinal in Suit.entries.indices) { "Invalid suit ordinal: $suitOrdinal" }
            completedRuns.add(Suit.entries[suitOrdinal])
        }

        val stock = readCardList(input)
        val moveCount = input.readInt()
        require(moveCount >= 0) { "Move count must not be negative: $moveCount" }
        val extraUndos = input.readInt()
        require(extraUndos >= 0) { "Extra undos must not be negative: $extraUndos" }
        val previousState = if (input.readBoolean()) {
            require(includePrevious) { "Nested previous state is not supported" }
            readState(input, includePrevious = false)
        } else {
            null
        }
        val state = SpiderState(
            puzzle = puzzle,
            tableau = tableau,
            completedRuns = completedRuns,
            stock = stock,
            moveCount = moveCount,
            previousState = previousState,
            extraUndos = extraUndos,
        )
        requireLegalSnapshot(state)
        return state
    }

    private fun requireLegalSnapshot(state: SpiderState) {
        require(state.stock.all { !it.faceUp }) { "Stock cards must be face down" }
        val expected = cardCounts(SpiderDeal.buildDeck(state.puzzle.pack))
        val actual = cardCounts(cardsInPlay(state))
        require(actual.contentEquals(expected)) { "Deck composition does not match the pack" }
    }

    private fun cardsInPlay(state: SpiderState): List<Card> = buildList {
        state.tableau.forEach { addAll(it) }
        addAll(state.stock)
        for (suit in state.completedRuns) {
            for (rank in 1..SpiderRules.KING_RANK) add(Card(rank, suit, faceUp = false))
        }
    }

    private fun cardCounts(cards: List<Card>): IntArray {
        val counts = IntArray(Suit.entries.size * SpiderRules.KING_RANK)
        for (card in cards) {
            counts[card.suit.ordinal * SpiderRules.KING_RANK + (card.rank - 1)]++
        }
        return counts
    }

    private fun writeCardList(output: DataOutputStream, cards: List<Card>) {
        output.writeInt(cards.size)
        for (card in cards) {
            output.writeByte(card.rank)
            output.writeByte(card.suit.ordinal)
            output.writeBoolean(card.faceUp)
        }
    }

    private fun readCardList(input: DataInputStream): List<Card> {
        val size = input.readInt()
        require(size in 0..SpiderRules.TOTAL_CARDS) { "Card count out of range: $size" }
        val cards = ArrayList<Card>(size)
        repeat(size) {
            val rank = input.readByte().toInt()
            val suitOrdinal = input.readUnsignedByte()
            require(suitOrdinal in Suit.entries.indices) { "Invalid suit ordinal: $suitOrdinal" }
            val faceUp = input.readBoolean()
            cards.add(Card(rank, Suit.entries[suitOrdinal], faceUp))
        }
        return cards
    }
}
