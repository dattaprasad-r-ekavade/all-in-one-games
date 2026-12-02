package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesEngineTest {
    @Test
    fun seededDealHasFourCompleteHandsAndRoundTrips() {
        val match = SpadesEngine.newMatch(41L, Pack.HARD)
        assertEquals(match, SpadesEngine.newMatch(41L, Pack.HARD))
        assertNotEquals(SpadesEngine.initialState(match).hands, SpadesEngine.initialState(match.copy(seed = 42L)).hands)
        val state = SpadesEngine.initialState(match)
        assertEquals(4, SpadesEngine.players(match).size)
        assertEquals(4, state.hands.size)
        assertTrue(state.hands.all { it.size == 13 })
        assertEquals(Deck.standard().map { it.suit to it.rank }.toSet(), state.hands.flatten().map { it.suit to it.rank }.toSet())
        assertEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(state))
        assertEquals(0, SpadesEngine.sideToMove(state)?.id)
        assertTrue(requireNotNull(SpadesEngine.hintAction(state)) in SpadesEngine.legalActions(state))
        assertFalse(SpadesRules.isSpadesBroken(state))
        assertTrue(SpadesRules.isSpadesBroken(state.copy(spadesBroken = true)))

        val restored = SpadesEngine.decodeState(SpadesEngine.encodeState(state))
        assertEquals(state, restored)
        assertEquals(SpadesEngine.encodeState(state).toList(), SpadesEngine.encodeState(restored).toList())
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun biddingOpeningLeadAndFollowingSuitAreEnforced() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(7L, Pack.EASY))
        repeat(4) {
            assertEquals((0..13).toList(), SpadesEngine.legalActions(state).map { (it as SpadesAction.Bid).tricks })
            state = SpadesEngine.applyAction(state, SpadesAction.Bid(2))
        }
        assertTrue(state.bids.all { it == 2 })
        assertEquals(state.leader, state.turn)
        assertNull(SpadesEngine.hintAction(state))
        val opening = SpadesEngine.legalActions(state).single() as SpadesAction.Play
        assertEquals(Card(2, Suit.CLUBS, true), opening.card)
        state = SpadesEngine.applyAction(state, opening)
        repeat(3) {
            val action = SpadesEngine.legalActions(state).first()
            state = SpadesEngine.applyAction(state, action)
        }
        assertEquals(1, state.completedTricks)
        assertEquals(1, state.tricksWon.sum())
        assertEquals(state.leader, state.turn)
        assertEquals(SpadesRules.SEAT_COUNT, state.currentTrick.size)
        assertNotEquals(state.currentTrick.first().seat, state.leader)
        assertEquals(state, SpadesEngine.decodeState(SpadesEngine.encodeState(state)))

        val led = SpadesEngine.legalActions(state).first() as SpadesAction.Play
        state = SpadesEngine.applyAction(state, led)
        assertEquals(1, state.currentTrick.size)
        val nextActions = SpadesEngine.legalActions(state).filterIsInstance<SpadesAction.Play>()
        val matchingSuit = state.hands[state.turn].filter { it.suit == led.card.suit }
        if (matchingSuit.isNotEmpty()) assertTrue(nextActions.all { it.card.suit == led.card.suit })
        else assertEquals(state.hands[state.turn].toSet(), nextActions.map { it.card }.toSet())
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.applyAction(state, SpadesAction.Bid(3))
        }
    }

    @Test
    fun trickWinnerContractScoringNilAndBagsUsePartnerships() {
        val trick = listOf(
            SpadesPlay(0, Card(13, Suit.HEARTS, true)),
            SpadesPlay(1, Card(2, Suit.SPADES, true)),
            SpadesPlay(2, Card(1, Suit.HEARTS, true)),
            SpadesPlay(3, Card(12, Suit.HEARTS, true)),
        )
        assertEquals(1, SpadesRules.trickWinner(trick))
        assertEquals(listOf(32, 71), SpadesRules.scoreHand(listOf(2, 4, 1, 3), listOf(3, 6, 2, 2)))
        assertEquals(listOf(-30, 76), SpadesRules.scoreHand(listOf(2, 4, 1, 3), listOf(1, 8, 1, 5)))
        assertEquals(listOf(200, 20), SpadesRules.scoreHand(listOf(0, 1, 0, 1), listOf(0, 0, 0, 2)))
        assertEquals(listOf(-139, 72), SpadesRules.scoreHand(listOf(0, 3, 4, 4), listOf(1, 4, 3, 5)))
        assertEquals(
            listOf(SpadesHandScore(-139, 1), SpadesHandScore(72, 2)),
            SpadesRules.scoreHandDetails(listOf(0, 3, 4, 4), listOf(1, 4, 3, 5)),
        )
        val bagRoll = SpadesRules.applyHandScores(
            currentScores = listOf(180, 50),
            currentBags = listOf(9, 2),
            bids = listOf(2, 3, 2, 3),
            tricksWon = listOf(3, 3, 2, 3),
        )
        assertEquals(listOf(121, 110), bagRoll.teamScores)
        assertEquals(listOf(0, 2), bagRoll.teamBags)
        assertThrows(IllegalArgumentException::class.java) { SpadesRules.trickWinner(trick.take(3)) }
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(3L, Pack.MEDIUM))
        assertTrue(requireNotNull(SpadesEngine.computerAction(state, Pack.MEDIUM)) in SpadesEngine.legalActions(state))
    }

    @Test
    fun completeMatchGetsTerminalOutcomeAndNoFurtherActions() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(19L, Pack.MEDIUM))
        var actions = 0
        while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
            check(actions++ < 1_000) { "Match did not finish within 1000 actions" }
            val action = if (state.bids.any { it == null }) {
                SpadesAction.Bid(0)
            } else {
                requireNotNull(SpadesEngine.computerAction(state, Pack.MEDIUM))
            }
            state = SpadesEngine.applyAction(state, action)
        }
        assertEquals(13, state.completedTricks)
        assertEquals(SpadesRules.SEAT_COUNT, state.currentTrick.size)
        assertEquals(13, state.tricksWon.sum())
        assertTrue(SpadesRules.isMatchOver(state.teamScores))
        assertTrue(SpadesEngine.legalActions(state).isEmpty())
        assertNull(SpadesEngine.sideToMove(state))
        assertNull(SpadesEngine.computerAction(state, Pack.MEDIUM))
        val decoded = SpadesEngine.decodeState(SpadesEngine.encodeState(state))
        assertEquals(state, decoded)
        assertEquals(SpadesEngine.outcome(state), SpadesEngine.outcome(decoded))
    }

    @Test
    fun codecRejectsOldVersionMismatchedPerSeatHandsAndCorruptPayloads() {
        val initial = SpadesEngine.initialState(SpadesEngine.newMatch(11L, Pack.EASY))
        val encoded = SpadesEngine.encodeState(initial)
        assertEquals(2.toByte(), encoded[4])

        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(encoded.copyOf().apply { this[4] = 1 })
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(encoded.copyOf().apply { this[4] = 99 })
        }

        val deck = Deck.standard().map { it.withFaceUp(true) }
        val badHandSizesAtTwelve = encodeCustomV2(
            seed = 11L,
            hands = listOf(
                emptyList(),
                listOf(deck[0], deck[1]),
                listOf(deck[2]),
                listOf(deck[3]),
            ),
            bids = listOf(2, 3, 4, 4),
            tricksWon = listOf(4, 4, 2, 2),
            completedTricks = 12,
            teamScores = listOf(0, 0),
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(badHandSizesAtTwelve) }

        val badHandSizesAtThree = encodeCustomV2(
            seed = 11L,
            hands = listOf(
                emptyList(),
                deck.subList(0, 13),
                deck.subList(13, 26),
                deck.subList(26, 39) + deck[39],
            ),
            bids = listOf(2, 3, 4, 4),
            tricksWon = listOf(1, 1, 1, 0),
            completedTricks = 3,
            teamScores = listOf(0, 0),
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(badHandSizesAtThree) }

        val gappedBids = encodeCustomV2(
            seed = 11L,
            hands = initial.hands,
            bids = listOf(2, null, 4, null),
            tricksWon = listOf(0, 0, 0, 0),
            completedTricks = 0,
            teamScores = listOf(0, 0),
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(gappedBids) }

        val voidCardStillInHand = encodeCustomV2(
            seed = 11L,
            hands = initial.hands,
            bids = listOf(null, null, null, null),
            tricksWon = listOf(0, 0, 0, 0),
            completedTricks = 0,
            teamScores = listOf(0, 0),
            voidSuits = listOf(setOf(initial.hands[0].first().suit), emptySet(), emptySet(), emptySet()),
        )
        assertThrows(IllegalArgumentException::class.java) { SpadesEngine.decodeState(voidCardStillInHand) }
    }

    private fun encodeCustomV2(
        seed: Long,
        hands: List<List<Card>>,
        bids: List<Int?>,
        tricksWon: List<Int>,
        completedTricks: Int,
        teamScores: List<Int>,
        voidSuits: List<Set<Suit>> = List(4) { emptySet() },
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(0x57535044)
            output.writeByte(2)
            output.writeLong(seed)
            output.writeByte(Pack.EASY.ordinal)
            output.writeInt(0)
            hands.forEach { hand ->
                output.writeByte(hand.size)
                hand.forEach { card ->
                    output.writeByte(card.rank)
                    output.writeByte(card.suit.ordinal)
                    output.writeBoolean(card.faceUp)
                }
            }
            bids.forEach { bid ->
                output.writeBoolean(bid != null)
                if (bid != null) output.writeByte(bid)
            }
            tricksWon.forEach(output::writeByte)
            output.writeByte(0)
            output.writeByte(0)
            output.writeByte(0)
            output.writeByte(completedTricks)
            teamScores.forEach(output::writeInt)
            output.writeByte(0)
            output.writeByte(0)
            output.writeBoolean(false)
            voidSuits.forEach { suits ->
                var mask = 0
                for (suit in suits) mask = mask or (1 shl suit.ordinal)
                output.writeByte(mask)
            }
        }
        return bytes.toByteArray()
    }
}
