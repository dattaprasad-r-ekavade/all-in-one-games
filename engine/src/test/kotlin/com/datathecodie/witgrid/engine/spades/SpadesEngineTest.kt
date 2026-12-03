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
        assertTrue(state.lastTrick.isEmpty())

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
        assertTrue(state.currentTrick.isEmpty())
        assertEquals(SpadesRules.SEAT_COUNT, state.lastTrick.size)
        assertEquals(state.turn, SpadesRules.trickWinner(state.lastTrick))
        val encoded = SpadesEngine.encodeState(state)
        assertEquals(3.toByte(), encoded[4])
        assertEquals(state, SpadesEngine.decodeState(encoded))

        val led = SpadesEngine.legalActions(state).first() as SpadesAction.Play
        state = SpadesEngine.applyAction(state, led)
        assertEquals(1, state.currentTrick.size)
        assertTrue(state.lastTrick.isEmpty())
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
        assertTrue(state.currentTrick.isEmpty())
        assertEquals(SpadesRules.SEAT_COUNT, state.lastTrick.size)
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
    fun nextDealClearsTheTrickDisplay() {
        var state = startPlay(7L)
        repeat(SpadesRules.SEAT_COUNT * SpadesRules.TRICKS_PER_HAND) { state = playFirstAction(state) }

        assertEquals(1, state.handNumber)
        assertTrue(state.currentTrick.isEmpty())
        assertTrue(state.lastTrick.isEmpty())
        assertEquals(state, SpadesEngine.decodeState(SpadesEngine.encodeState(state)))
    }

    @Test
    fun legacyMatchSavesPreservePartialTricksAndMoveCompletedTricksIntoTheDisplayField() {
        val leadCards = listOf(2, 1, 3, 4).map { Card(it, Suit.CLUBS, true) }
        val remaining = Deck.standard().map { it.withFaceUp(true) }.filterNot { it in leadCards }
        val hands = remaining.chunked(SpadesRules.TRICKS_PER_HAND - 1).mapIndexed { seat, hand ->
            listOf(leadCards[seat]) + hand
        }
        var state = startPlay(7L).copy(hands = hands, leader = 0, turn = 0)
        state = playFirstAction(state)
        assertEquals(state, SpadesEngine.decodeState(encodeLegacyState(state)))
        repeat(SpadesRules.SEAT_COUNT - 1) { state = playFirstAction(state) }
        val previousLeader = state.lastTrick.first().seat
        assertNotEquals(previousLeader, state.leader)
        assertEquals(state, SpadesEngine.decodeState(encodeLegacyState(state, trick = state.lastTrick)))
        assertEquals(
            state.copy(lastTrick = emptyList()),
            SpadesEngine.decodeState(encodeLegacyState(state)),
        )
    }

    @Test
    fun legacySingleHandSavesRestorePlayAndCarryFinishedScoresIntoTheNextDeal() {
        val state = playFirstAction(startPlay(7L))
        assertEquals(state, SpadesEngine.decodeState(encodeLegacyState(state, version = 1)))

        val finished = state.copy(
            hands = List(SpadesRules.SEAT_COUNT) { emptyList() },
            tricksWon = listOf(4, 3, 3, 3),
            currentTrick = emptyList(),
            turn = state.leader,
            completedTricks = SpadesRules.TRICKS_PER_HAND,
            teamScores = listOf(43, 42),
            spadesBroken = true,
        )
        val restored = SpadesEngine.decodeState(encodeLegacyState(finished, version = 1))
        assertEquals(SpadesRules.dealHand(state.match, handNumber = 1, teamScores = finished.teamScores), restored)
        assertEquals(restored, SpadesEngine.decodeState(SpadesEngine.encodeState(restored)))
    }

    @Test
    fun codecRejectsInvalidLastTricksAndFourCardCurrentTricks() {
        var state = startPlay(7L)
        repeat(SpadesRules.SEAT_COUNT) { state = playFirstAction(state) }
        val lastTrick = state.lastTrick
        val first = lastTrick.first()
        val afterLead = playFirstAction(state).copy(lastTrick = lastTrick)
        val invalidStates = listOf(
            state.copy(currentTrick = lastTrick, lastTrick = emptyList()),
            state.copy(lastTrick = lastTrick.dropLast(1)),
            state.copy(lastTrick = lastTrick.reversed()),
            state.copy(lastTrick = lastTrick.dropLast(1) + first),
            state.copy(lastTrick = lastTrick.dropLast(1) + lastTrick.last().copy(card = first.card)),
            state.copy(lastTrick = listOf(first.copy(card = state.hands[state.turn].first())) + lastTrick.drop(1)),
            afterLead.copy(
                lastTrick = listOf(first.copy(card = afterLead.currentTrick.single().card)) + lastTrick.drop(1),
            ),
        )
        for (invalid in invalidStates) {
            assertThrows(IllegalArgumentException::class.java) {
                SpadesEngine.decodeState(SpadesEngine.encodeState(invalid))
            }
        }
    }

    @Test
    fun codecRejectsUnknownVersionMismatchedPerSeatHandsAndCorruptPayloads() {
        val initial = SpadesEngine.initialState(SpadesEngine.newMatch(11L, Pack.EASY))
        val encoded = SpadesEngine.encodeState(initial)

        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(encoded.copyOf().apply { this[4] = 1 })
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(encoded.copyOf().apply { this[4] = 99 })
        }

        val deck = Deck.standard().map { it.withFaceUp(true) }
        val badHandSizesAtTwelve = initial.copy(
            hands = listOf(
                emptyList(),
                listOf(deck[0], deck[1]),
                listOf(deck[2]),
                listOf(deck[3]),
            ),
            bids = listOf(2, 3, 4, 4),
            tricksWon = listOf(4, 4, 2, 2),
            completedTricks = 12,
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(SpadesEngine.encodeState(badHandSizesAtTwelve))
        }

        val badHandSizesAtThree = initial.copy(
            hands = listOf(
                emptyList(),
                deck.subList(0, 13),
                deck.subList(13, 26),
                deck.subList(26, 39) + deck[39],
            ),
            bids = listOf(2, 3, 4, 4),
            tricksWon = listOf(1, 1, 1, 0),
            completedTricks = 3,
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(SpadesEngine.encodeState(badHandSizesAtThree))
        }

        val gappedBids = initial.copy(bids = listOf(2, null, 4, null))
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(SpadesEngine.encodeState(gappedBids))
        }

        val voidCardStillInHand = initial.copy(
            voidSuits = listOf(setOf(initial.hands[0].first().suit), emptySet(), emptySet(), emptySet()),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(SpadesEngine.encodeState(voidCardStillInHand))
        }
    }

    private fun startPlay(seed: Long): SpadesState {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(seed, Pack.EASY))
        repeat(SpadesRules.SEAT_COUNT) { state = SpadesEngine.applyAction(state, SpadesAction.Bid(2)) }
        return state
    }

    private fun playFirstAction(state: SpadesState): SpadesState =
        SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())

    private fun encodeLegacyState(
        state: SpadesState,
        version: Int = 2,
        trick: List<SpadesPlay> = state.currentTrick,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            fun writeCard(card: Card) {
                output.writeByte(card.rank)
                output.writeByte(card.suit.ordinal)
                output.writeBoolean(card.faceUp)
            }
            output.writeInt(0x57535044)
            output.writeByte(version)
            output.writeLong(state.match.seed)
            output.writeByte(state.match.strength.ordinal)
            if (version == 2) output.writeInt(state.handNumber)
            state.hands.forEach { hand ->
                output.writeByte(hand.size)
                hand.forEach(::writeCard)
            }
            state.bids.forEach { bid ->
                output.writeBoolean(bid != null)
                if (bid != null) output.writeByte(bid)
            }
            state.tricksWon.forEach(output::writeByte)
            output.writeByte(trick.size)
            trick.forEach { play ->
                output.writeByte(play.seat)
                writeCard(play.card)
            }
            output.writeByte(state.leader)
            output.writeByte(state.turn)
            output.writeByte(state.completedTricks)
            state.teamScores.forEach(output::writeInt)
            if (version == 2) state.teamBags.forEach(output::writeByte)
            output.writeBoolean(state.spadesBroken)
            if (version == 2) {
                state.voidSuits.forEach { suits ->
                    output.writeByte(suits.sumOf { 1 shl it.ordinal })
                }
            }
        }
        return bytes.toByteArray()
    }
}
