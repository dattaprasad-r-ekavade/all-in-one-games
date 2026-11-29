package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

object FreeCellStateCodec {
    private const val MAGIC = 0x57465243 // "WFRC"

    fun encode(state: FreeCellState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            writeState(output, state, includePrevious = true)
        }

    fun decode(bytes: ByteArray): FreeCellState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            readState(input, includePrevious = true)
        }

    private fun writeState(output: DataOutputStream, state: FreeCellState, includePrevious: Boolean) {
        output.writeUTF(FreeCellCodec.encodePuzzle(state.puzzle))
        output.writeInt(state.tableau.size)
        for (pile in state.tableau) writeCardList(output, pile)
        output.writeInt(state.freeCells.size)
        for (card in state.freeCells) {
            output.writeBoolean(card != null)
            if (card != null) writeCard(output, card)
        }
        output.writeInt(Suit.entries.size)
        for (suit in Suit.entries) {
            output.writeByte(suit.ordinal)
            writeCardList(output, state.foundations[suit] ?: emptyList())
        }
        output.writeInt(state.moveCount)
        output.writeInt(state.extraUndos)
        val previous = state.previousState.takeIf { includePrevious }
        output.writeBoolean(previous != null)
        if (previous != null) writeState(output, previous, includePrevious = false)
    }

    private fun readState(input: DataInputStream, includePrevious: Boolean): FreeCellState {
        val puzzle = FreeCellCodec.decodeLine(input.readUTF())
        val tableauSize = input.readInt()
        require(tableauSize == FreeCellRules.TABLEAU_COLUMNS) {
            "Expected ${FreeCellRules.TABLEAU_COLUMNS} tableau columns, got $tableauSize"
        }
        val tableau = ArrayList<List<Card>>(tableauSize)
        repeat(tableauSize) { tableau.add(readCardList(input)) }

        val freeCellCount = input.readInt()
        require(freeCellCount == FreeCellRules.FREE_CELL_COUNT) {
            "Expected ${FreeCellRules.FREE_CELL_COUNT} free cells, got $freeCellCount"
        }
        val freeCells = ArrayList<Card?>(freeCellCount)
        repeat(freeCellCount) {
            freeCells.add(if (input.readBoolean()) readCard(input) else null)
        }

        val foundationsCount = input.readInt()
        require(foundationsCount == Suit.entries.size) {
            "Expected ${Suit.entries.size} foundations, got $foundationsCount"
        }
        val foundations = mutableMapOf<Suit, List<Card>>()
        repeat(foundationsCount) {
            val suitOrdinal = input.readUnsignedByte()
            require(suitOrdinal in Suit.entries.indices) { "Invalid suit ordinal: $suitOrdinal" }
            val suit = Suit.entries[suitOrdinal]
            require(!foundations.containsKey(suit)) { "Duplicate foundation entry for $suit" }
            foundations[suit] = readCardList(input)
        }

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
        return FreeCellState(
            puzzle = puzzle,
            tableau = tableau,
            freeCells = freeCells,
            foundations = foundations,
            moveCount = moveCount,
            previousState = previousState,
            extraUndos = extraUndos,
        )
    }

    private fun writeCard(output: DataOutputStream, card: Card) {
        output.writeByte(card.rank)
        output.writeByte(card.suit.ordinal)
        output.writeBoolean(card.faceUp)
    }

    private fun readCard(input: DataInputStream): Card {
        val rank = input.readByte().toInt()
        val suitOrdinal = input.readByte().toInt()
        require(suitOrdinal in Suit.entries.indices) { "Invalid suit ordinal: $suitOrdinal" }
        val faceUp = input.readBoolean()
        return Card(rank, Suit.entries[suitOrdinal], faceUp)
    }

    private fun writeCardList(output: DataOutputStream, cards: List<Card>) {
        output.writeInt(cards.size)
        for (card in cards) writeCard(output, card)
    }

    private fun readCardList(input: DataInputStream): List<Card> {
        val size = input.readInt()
        require(size in 0..FreeCellRules.TOTAL_CARDS) { "Card count out of range: $size" }
        val cards = ArrayList<Card>(size)
        repeat(size) { cards.add(readCard(input)) }
        return cards
    }
}
