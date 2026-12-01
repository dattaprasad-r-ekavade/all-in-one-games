package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

object HeartsStateCodec {
    private const val MAGIC = 0x57485453 // "WHTS"

    fun encode(state: HeartsState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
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
        output.writeInt(state.trick.size)
        state.trick.forEach { played ->
            output.writeInt(played.playerId)
            writeCard(output, played.card)
        }
        output.writeInt(state.tricksPlayed)
        output.writeBoolean(state.heartsBroken)
    }

    fun decode(bytes: ByteArray): HeartsState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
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
        val trickCount = input.readInt()
        require(trickCount in 0..HeartsRules.PLAYER_COUNT) { "Trick size out of range: $trickCount" }
        val trick = List(trickCount) {
            val playerId = input.readInt().also { require(it in 0 until HeartsRules.PLAYER_COUNT) }
            HeartsPlayedCard(playerId, readCard(input))
        }
        val tricksPlayed = input.readInt().also { require(it in 0..HeartsRules.CARDS_PER_HAND) }
        val heartsBroken = input.readBoolean()
        validate(hands, phase, round, turn, selections, trick, tricksPlayed)
        HeartsState(match, hands, scores, roundStartScores, phase, round, turn, selections, trick,
            tricksPlayed, heartsBroken)
    }

    private fun validate(
        hands: List<List<Card>>,
        phase: HeartsPhase,
        round: Int,
        turn: Int,
        selections: List<List<Card>?>,
        trick: List<HeartsPlayedCard>,
        tricksPlayed: Int,
    ) {
        val hasPreviousRoundTrick = tricksPlayed == 0 && trick.size == HeartsRules.PLAYER_COUNT
        val visibleCards = hands.flatten() + if (hasPreviousRoundTrick) emptyList() else trick.map { it.card }
        require(visibleCards.distinctBy { it.suit to it.rank }.size == visibleCards.size) {
            "A card appears more than once"
        }
        require(trick.map { it.playerId }.distinct().size == trick.size) {
            "A seat appears more than once in the current trick"
        }
        when (phase) {
            HeartsPhase.PASSING -> {
                require(round % 4 != 3) { "A no-pass round cannot be in the passing phase" }
                require((trick.isEmpty() || trick.size == HeartsRules.PLAYER_COUNT) && tricksPlayed == 0) {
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
                    val playedInTrick = if (trick.size < HeartsRules.PLAYER_COUNT && trick.any { it.playerId == seat }) 1 else 0
                    val expectedSize = HeartsRules.CARDS_PER_HAND - tricksPlayed - playedInTrick
                    require(hands[seat].size == expectedSize) {
                        "Seat $seat hand size ${hands[seat].size} does not match expected $expectedSize"
                    }
                }
                if (trick.size in 1 until HeartsRules.PLAYER_COUNT) {
                    val lead = trick.first().playerId
                    require(trick.indices.all { index ->
                        trick[index].playerId == (lead + index) % HeartsRules.PLAYER_COUNT
                    }) { "Current trick seat order is invalid" }
                    require(turn == (trick.last().playerId + 1) % HeartsRules.PLAYER_COUNT) {
                        "Turn does not follow the last play in the trick"
                    }
                } else if (trick.size == HeartsRules.PLAYER_COUNT && tricksPlayed > 0) {
                    require(turn == trick.filter { it.card.suit == trick.first().card.suit }
                        .maxBy { HeartsRules.strength(it.card) }.playerId) {
                        "Turn does not follow the completed trick winner"
                    }
                }
            }
            HeartsPhase.COMPLETE -> {
                require(tricksPlayed == HeartsRules.CARDS_PER_HAND) {
                    "Completed match must have ${HeartsRules.CARDS_PER_HAND} tricks played"
                }
                require(trick.size == HeartsRules.PLAYER_COUNT && hands.all { it.isEmpty() }) {
                    "Completed match must have empty hands and a completed trick"
                }
                require(selections.all { it == null }) {
                    "Pass selections remain outside the passing phase"
                }
            }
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
