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
        require(trickCount in 0 until HeartsRules.PLAYER_COUNT) { "Trick size out of range: $trickCount" }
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
        require(hands.flatten().size + trick.size == 52 - tricksPlayed * HeartsRules.PLAYER_COUNT) {
            "Card count does not match the trick number"
        }
        val visibleCards = hands.flatten() + trick.map { it.card }
        require(visibleCards.distinctBy { it.suit to it.rank }.size == visibleCards.size) {
            "A card appears more than once"
        }
        if (phase == HeartsPhase.PASSING) {
            require(round % 4 != 3) { "A no-pass round cannot be in the passing phase" }
            selections.forEachIndexed { seat, cards ->
                if (cards != null) {
                    require(cards.size == HeartsRules.PASS_COUNT && cards.distinct().size == cards.size)
                    require(cards.all { it in hands[seat] })
                }
            }
            require(trick.isEmpty() && tricksPlayed == 0)
        } else {
            require(selections.all { it == null }) { "Pass selections remain outside the passing phase" }
        }
        if (phase == HeartsPhase.COMPLETE) require(tricksPlayed == HeartsRules.CARDS_PER_HAND)
        if (phase == HeartsPhase.PLAYING && trick.isNotEmpty()) {
            require(trick.last().playerId == (turn + HeartsRules.PLAYER_COUNT - 1) % HeartsRules.PLAYER_COUNT)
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
