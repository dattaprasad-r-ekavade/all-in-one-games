package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

object HeartsStateCodec {
    private const val MAGIC = 0x57485453 // "WHTS"
    private const val LEGACY_VERSION = 1
    private const val VERSION = 2
    private const val MAX_SAVE_BYTES = 1_048_576

    fun encode(state: HeartsState): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeByte(VERSION)
            writeState(output, state)
        }
        return bytes.toByteArray()
    }

    private fun writeState(output: DataOutputStream, state: HeartsState) {
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        output.writeInt(state.hands.size)
        state.hands.forEach { writeCards(output, it) }
        output.writeInt(state.scores.size)
        state.scores.forEach(output::writeInt)
        output.writeInt(state.roundStartScores.size)
        state.roundStartScores.forEach(output::writeInt)
        output.writeByte(state.phase.ordinal)
        output.writeInt(state.round)
        output.writeInt(state.turn)
        output.writeInt(state.passSelections.size)
        state.passSelections.forEach { selection ->
            output.writeBoolean(selection != null)
            if (selection != null) writeCards(output, selection)
        }
        writeTrick(output, state.trick)
        output.writeInt(state.tricksPlayed)
        output.writeBoolean(state.heartsBroken)
        writeTrick(output, state.lastTrick)
    }

    fun decode(bytes: ByteArray): HeartsState {
        require(bytes.size <= MAX_SAVE_BYTES) { "State save is too large" }
        try {
            return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                require(input.readInt() == MAGIC) { "State save belongs to another game" }
                val version = input.readUnsignedByte()
                require(version in LEGACY_VERSION..VERSION) { "Unsupported state save version: $version" }
                val state = readState(input, version)
                require(input.available() == 0) { "State save contains trailing data" }
                state
            }
        } catch (exception: IOException) {
            throw IllegalArgumentException("Malformed state save", exception)
        }
    }

    private fun readState(input: DataInputStream, version: Int): HeartsState {
        val match = HeartsMatch(input.readLong(), enumValue<Pack>(input.readUnsignedByte(), "pack"))
        val handCount = input.readInt()
        require(handCount == HeartsRules.PLAYER_COUNT) { "Expected four hands, got $handCount" }
        val hands = List(handCount) { readCards(input) }
        val scoreCount = input.readInt()
        require(scoreCount == HeartsRules.PLAYER_COUNT) { "Expected four scores, got $scoreCount" }
        val scores = List(scoreCount) { input.readInt().also { require(it >= 0) } }
        val roundStartScoreCount = input.readInt()
        require(roundStartScoreCount == HeartsRules.PLAYER_COUNT) {
            "Expected four round-start scores, got $roundStartScoreCount"
        }
        val roundStartScores = List(roundStartScoreCount) { input.readInt().also { require(it >= 0) } }
        val phase = enumValue<HeartsPhase>(input.readUnsignedByte(), "phase")
        val round = input.readInt().also { require(it >= 0) }
        val turn = input.readInt().also { require(it in 0 until HeartsRules.PLAYER_COUNT) }
        val selectionCount = input.readInt()
        require(selectionCount == HeartsRules.PLAYER_COUNT) { "Expected four pass selections, got $selectionCount" }
        val selections = List(selectionCount) { if (input.readBoolean()) readCards(input) else null }
        val savedTrick = readTrick(input)
        val tricksPlayed = input.readInt().also { require(it in 0..HeartsRules.CARDS_PER_HAND) }
        val heartsBroken = input.readBoolean()
        val hasLegacyCompletedTrick = version == LEGACY_VERSION && savedTrick.size == HeartsRules.PLAYER_COUNT
        val trick = if (hasLegacyCompletedTrick) emptyList() else savedTrick
        val lastTrick = when {
            version == VERSION -> readTrick(input)
            hasLegacyCompletedTrick -> migrateLegacyTrick(savedTrick, round, tricksPlayed)
            else -> emptyList()
        }
        val state = HeartsState(match, hands, scores, roundStartScores, phase, round, turn, selections, trick,
            tricksPlayed, heartsBroken, lastTrick)
        validate(state)
        return state
    }

    private fun migrateLegacyTrick(
        trick: List<HeartsPlayedCard>,
        round: Int,
        tricksPlayed: Int,
    ): List<HeartsPlayedCard> {
        if (round == 0 || tricksPlayed > 0) return trick
        // UX6I copied the previous round's final trick onto a fresh deal of the same deck.
        require(seatsAreInOrder(trick)) { "Last trick seat order is invalid" }
        require(trick.distinctBy { it.card.suit to it.card.rank }.size == trick.size) {
            "A card appears more than once in the last trick"
        }
        return emptyList()
    }

    private fun validate(state: HeartsState) {
        val hands = state.hands
        val trick = state.trick
        val lastTrick = state.lastTrick
        val tricksPlayed = state.tricksPlayed
        val selections = state.passSelections
        val turn = state.turn
        require(trick.size < HeartsRules.PLAYER_COUNT) { "Current trick is already complete" }
        require(lastTrick.isEmpty() || (lastTrick.size == HeartsRules.PLAYER_COUNT && tricksPlayed > 0)) {
            "Last trick must be a completed trick in this round"
        }
        require(seatsAreInOrder(lastTrick)) { "Last trick seat order is invalid" }
        val visibleCards = hands.flatten() + trick.map { it.card } + lastTrick.map { it.card }
        require(visibleCards.distinctBy { it.suit to it.rank }.size == visibleCards.size) {
            "A card appears more than once"
        }
        require(trick.map { it.playerId }.distinct().size == trick.size) {
            "A seat appears more than once in the current trick"
        }
        when (state.phase) {
            HeartsPhase.PASSING -> {
                require(state.round % 4 != 3) { "A no-pass round cannot be in the passing phase" }
                require(trick.isEmpty() && tricksPlayed == 0) {
                    "Passing phase cannot have played tricks"
                }
                require(hands.all { it.size == HeartsRules.CARDS_PER_HAND }) {
                    "Each hand must hold ${HeartsRules.CARDS_PER_HAND} cards during passing"
                }
                require(selections[turn] == null) {
                    "Acting seat cannot already have passed"
                }
                selections.forEachIndexed { seat, cards ->
                    if (cards != null) {
                        require(cards.size == HeartsRules.PASS_COUNT && cards.distinct().size == cards.size) {
                            "Invalid pass selection size for seat $seat"
                        }
                        require(cards.all { it in hands[seat] }) {
                            "Pass selection contains card not in seat $seat's hand"
                        }
                    }
                }
            }
            HeartsPhase.PLAYING -> {
                require(tricksPlayed < HeartsRules.CARDS_PER_HAND) {
                    "Live play cannot have ${HeartsRules.CARDS_PER_HAND} completed tricks"
                }
                require(selections.all { it == null }) {
                    "Pass selections remain outside the passing phase"
                }
                for (seat in 0 until HeartsRules.PLAYER_COUNT) {
                    val playedInTrick = if (trick.any { it.playerId == seat }) 1 else 0
                    val expectedSize = HeartsRules.CARDS_PER_HAND - tricksPlayed - playedInTrick
                    require(hands[seat].size == expectedSize) {
                        "Seat $seat hand size ${hands[seat].size} does not match expected $expectedSize"
                    }
                }
                if (trick.isNotEmpty()) {
                    require(seatsAreInOrder(trick)) { "Current trick seat order is invalid" }
                    require(turn == (trick.last().playerId + 1) % HeartsRules.PLAYER_COUNT) {
                        "Turn does not follow the last play in the trick"
                    }
                }
            }
            HeartsPhase.COMPLETE -> {
                require(tricksPlayed == HeartsRules.CARDS_PER_HAND) {
                    "Completed match must have ${HeartsRules.CARDS_PER_HAND} tricks played"
                }
                require(trick.isEmpty() && hands.all { it.isEmpty() }) {
                    "Completed match must have empty hands and current trick"
                }
                require(selections.all { it == null }) {
                    "Pass selections remain outside the passing phase"
                }
            }
        }
    }

    private fun seatsAreInOrder(trick: List<HeartsPlayedCard>): Boolean =
        trick.indices.all { index ->
            trick[index].playerId == (trick.first().playerId + index) % HeartsRules.PLAYER_COUNT
        }

    private fun writeTrick(output: DataOutputStream, trick: List<HeartsPlayedCard>) {
        output.writeInt(trick.size)
        trick.forEach { played ->
            output.writeInt(played.playerId)
            writeCard(output, played.card)
        }
    }

    private fun readTrick(input: DataInputStream): List<HeartsPlayedCard> {
        val count = input.readInt()
        require(count in 0..HeartsRules.PLAYER_COUNT) { "Trick size out of range: $count" }
        return List(count) {
            val playerId = input.readInt().also { require(it in 0 until HeartsRules.PLAYER_COUNT) }
            HeartsPlayedCard(playerId, readCard(input))
        }
    }

    private fun writeCards(output: DataOutputStream, cards: List<Card>) {
        output.writeInt(cards.size)
        cards.forEach { writeCard(output, it) }
    }

    private fun readCards(input: DataInputStream): List<Card> {
        val count = input.readInt()
        require(count in 0..52) { "Card list size out of range: $count" }
        return List(count) { readCard(input) }
    }

    private fun writeCard(output: DataOutputStream, card: Card) {
        output.writeByte(card.rank)
        output.writeByte(card.suit.ordinal)
        output.writeBoolean(card.faceUp)
    }

    private fun readCard(input: DataInputStream): Card {
        val rank = input.readUnsignedByte()
        val suit = enumValue<Suit>(input.readUnsignedByte(), "suit")
        return Card(rank, suit, input.readBoolean())
    }

    private inline fun <reified T : Enum<T>> enumValue(ordinal: Int, name: String): T {
        val values = enumValues<T>()
        require(ordinal in values.indices) { "Invalid $name ordinal: $ordinal" }
        return values[ordinal]
    }
}
