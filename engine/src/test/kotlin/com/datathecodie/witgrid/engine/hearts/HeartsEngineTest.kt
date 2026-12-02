package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HeartsEngineTest {
    @Test
    fun seededDealHasFourCompleteHandsAndStableSeatDefinitions() {
        val match = HeartsEngine.newMatch(414, Pack.HARD)
        val first = HeartsEngine.initialState(match)
        val second = HeartsEngine.initialState(HeartsEngine.newMatch(414, Pack.HARD))

        assertEquals(first, second)
        assertEquals(match, HeartsEngine.matchOf(first))
        assertEquals(52, first.hands.flatten().size)
        assertTrue(first.hands.all { it.size == HeartsRules.CARDS_PER_HAND })
        assertEquals(4, HeartsEngine.players(match).size)
        assertTrue(HeartsEngine.players(match).first().isHuman)
        assertEquals(MatchOutcome.ONGOING, HeartsEngine.outcome(first))
        assertEquals(HeartsRules.PASS_COUNT, HeartsEngine.legalActions(first).first().let { (it as HeartsAction.Pass).cards.size })
    }

    @Test
    fun passesRotateAndTheFirstPlayMustBeTwoOfClubs() {
        var state = HeartsEngine.initialState(HeartsEngine.newMatch(72, Pack.EASY))
        while (state.phase == HeartsPhase.PASSING) {
            val action = HeartsEngine.computerAction(state, Pack.EASY) ?: error("Expected a pass")
            state = HeartsEngine.applyAction(state, action)
        }

        assertEquals(HeartsPhase.PLAYING, state.phase)
        assertTrue(state.hands.all { it.size == HeartsRules.CARDS_PER_HAND })
        val opening = Card(2, Suit.CLUBS)
        assertEquals(listOf(HeartsAction.Play(opening)), HeartsEngine.legalActions(state))
        val afterOpening = HeartsEngine.applyAction(state, HeartsAction.Play(opening))
        val leadSuitActions = HeartsEngine.legalActions(afterOpening).filterIsInstance<HeartsAction.Play>()
        val clubsInNextHand = afterOpening.hands[afterOpening.turn].filter { it.suit == Suit.CLUBS }
        if (clubsInNextHand.isNotEmpty()) assertTrue(leadSuitActions.all { it.card.suit == Suit.CLUBS })
        assertFalse(afterOpening.heartsBroken)
        assertEquals(afterOpening, HeartsEngine.decodeState(HeartsEngine.encodeState(afterOpening)))
    }

    @Test
    fun completedTrickRemainsUntilTheNextLeadAndRoundTrips() {
        val opening = startPlay(247L)
        assertTrue(opening.lastTrick.isEmpty())
        val state = playFirstTrick(opening)
        assertTrue(state.trick.isEmpty())
        assertEquals(HeartsRules.PLAYER_COUNT, state.lastTrick.size)
        assertEquals(1, state.tricksPlayed)
        val bytes = HeartsEngine.encodeState(state)
        assertEquals(2.toByte(), bytes[4])
        assertEquals(state, HeartsEngine.decodeState(bytes))

        val afterLead = playFirstAction(state)
        assertEquals(1, afterLead.trick.size)
        assertTrue(afterLead.lastTrick.isEmpty())
    }

    @Test
    fun legacySavesPreservePartialTricksAndMoveCompletedTricksIntoTheDisplayField() {
        val opening = startPlay(247L)
        val afterLead = playFirstAction(opening)
        val completedTrick = playFirstTrick(opening)
        val oldLead = completedTrick.copy(lastTrick = emptyList())

        assertEquals(afterLead, HeartsEngine.decodeState(encodeLegacyState(afterLead)))
        assertEquals(oldLead, HeartsEngine.decodeState(encodeLegacyState(oldLead)))
        assertEquals(completedTrick, HeartsEngine.decodeState(encodeLegacyState(completedTrick, completedTrick.lastTrick)))
        val terminal = completed(opening.match, listOf(20, 35, 45, 100))
        assertEquals(terminal, HeartsEngine.decodeState(encodeLegacyState(terminal, terminal.lastTrick)))
        assertEquals(terminal.copy(lastTrick = emptyList()), HeartsEngine.decodeState(encodeLegacyState(terminal)))
    }

    @Test
    fun newDealClearsLastTrickAndLegacyRolloverDiscardsPreviousDeckCards() {
        var beforeLastPlay = startPlay(312L)
        repeat(HeartsRules.PLAYER_COUNT * HeartsRules.CARDS_PER_HAND - 1) {
            beforeLastPlay = playFirstAction(beforeLastPlay)
        }
        val lastPlay = HeartsEngine.legalActions(beforeLastPlay).single() as HeartsAction.Play
        val oldTrick = beforeLastPlay.trick + HeartsPlayedCard(beforeLastPlay.turn, lastPlay.card)
        val state = HeartsEngine.applyAction(beforeLastPlay, lastPlay)
        assertEquals(1, state.round)
        assertEquals(HeartsPhase.PASSING, state.phase)
        assertTrue(state.trick.isEmpty())
        assertTrue(state.lastTrick.isEmpty())
        assertTrue(oldTrick.all { it.card in state.hands.flatten() })
        assertEquals(state, HeartsEngine.decodeState(HeartsEngine.encodeState(state)))
        assertEquals(state, HeartsEngine.decodeState(encodeLegacyState(state, oldTrick)))
    }

    @Test
    fun codecRejectsInvalidLastTricksAndFourCardCurrentTricks() {
        val state = playFirstTrick(startPlay(247L))
        val lastTrick = state.lastTrick
        val first = lastTrick.first()
        val afterLead = playFirstAction(state).copy(lastTrick = lastTrick)
        val invalidStates = listOf(
            state.copy(trick = lastTrick, lastTrick = emptyList()),
            state.copy(lastTrick = lastTrick.dropLast(1)),
            state.copy(lastTrick = lastTrick.reversed()),
            state.copy(lastTrick = lastTrick.dropLast(1) + first),
            state.copy(lastTrick = lastTrick.dropLast(1) + lastTrick.last().copy(card = first.card)),
            state.copy(lastTrick = listOf(first.copy(card = state.hands[state.turn].first())) + lastTrick.drop(1)),
            afterLead.copy(lastTrick = listOf(first.copy(card = afterLead.trick.single().card)) + lastTrick.drop(1)),
        )
        for (invalid in invalidStates) {
            assertThrows(IllegalArgumentException::class.java) {
                HeartsEngine.decodeState(HeartsEngine.encodeState(invalid))
            }
        }
    }

    @Test
    fun reversedPassCardsAreNormalisedToHandOrder() {
        val state = HeartsEngine.initialState(HeartsEngine.newMatch(72, Pack.EASY))
        val selected = state.hands[state.turn].take(HeartsRules.PASS_COUNT)
        val afterPass = HeartsEngine.applyAction(state, HeartsAction.Pass(selected.reversed()))

        assertEquals(selected.sortedWith(compareBy<Card>({ it.suit.ordinal }, { it.rank })), afterPass.passSelections[state.turn])
    }

    @Test
    fun pointCardsAndPassDirectionsFollowTheRules() {
        assertEquals(14, HeartsRules.points(listOf(Card(1, Suit.HEARTS), Card(12, Suit.SPADES))))
        assertTrue(HeartsRules.isPointCard(Card(12, Suit.SPADES)))
        assertFalse(HeartsRules.isPointCard(Card(12, Suit.CLUBS)))
        assertEquals(1, HeartsRules.passingTarget(0, 0))
        assertEquals(3, HeartsRules.passingTarget(0, 1))
        assertEquals(2, HeartsRules.passingTarget(0, 2))
        assertEquals(0, HeartsRules.passingTarget(0, 3))
        assertEquals(14, HeartsRules.strength(Card(1, Suit.CLUBS)))
        assertEquals(13, HeartsRules.strength(Card(13, Suit.CLUBS)))
    }

    @Test
    fun aceOfLedSuitWinsTheTrick() {
        val state = HeartsState(
            match = HeartsMatch(7, Pack.EASY),
            hands = listOf(emptyList(), emptyList(), emptyList(), listOf(Card(1, Suit.CLUBS))),
            scores = List(4) { 0 },
            roundStartScores = List(4) { 0 },
            phase = HeartsPhase.PLAYING,
            round = 0,
            turn = 3,
            passSelections = List(4) { null },
            trick = listOf(
                HeartsPlayedCard(0, Card(13, Suit.CLUBS)),
                HeartsPlayedCard(1, Card(2, Suit.CLUBS)),
                HeartsPlayedCard(2, Card(3, Suit.DIAMONDS)),
            ),
            tricksPlayed = 0,
            heartsBroken = false,
        )

        val afterTrick = HeartsEngine.applyAction(state, HeartsAction.Play(Card(1, Suit.CLUBS)))

        assertEquals(3, afterTrick.turn)
    }

    @Test
    fun terminalOutcomeUsesHumanPerspectiveAndHasNoNextSeat() {
        val match = HeartsMatch(1, Pack.EXPERT)
        val humanWin = completed(match, listOf(20, 35, 45, 51))
        val humanLoss = completed(match, listOf(40, 20, 35, 51))
        val opponentTieLoss = completed(match, listOf(90, 80, 80, 114))
        val draw = completed(match, listOf(20, 20, 35, 51))

        assertEquals(MatchOutcome.WIN, HeartsEngine.outcome(humanWin))
        assertEquals(MatchOutcome.LOSS, HeartsEngine.outcome(humanLoss))
        assertEquals(MatchOutcome.LOSS, HeartsEngine.outcome(opponentTieLoss))
        assertEquals(MatchOutcome.DRAW, HeartsEngine.outcome(draw))
        assertNull(HeartsEngine.sideToMove(humanWin))
        assertNull(HeartsEngine.computerAction(humanWin, Pack.EXPERT))
        assertTrue(HeartsEngine.legalActions(humanWin).isEmpty())
        val encoded = HeartsEngine.encodeState(humanWin)
        assertEquals(humanWin, HeartsEngine.decodeState(encoded))
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.decodeState(encoded.copyOf(encoded.size - 1))
        }
    }

    @Test
    fun codecRejectsInvalidPhasesAndMismatchedPerSeatHandSizes() {
        val start = HeartsEngine.initialState(HeartsEngine.newMatch(9L, Pack.EASY))

        val liveAtTrickThirteen = start.copy(
            hands = List(HeartsRules.PLAYER_COUNT) { emptyList() },
            phase = HeartsPhase.PLAYING,
            tricksPlayed = HeartsRules.CARDS_PER_HAND,
        )
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.decodeState(HeartsEngine.encodeState(liveAtTrickThirteen))
        }

        val unevenPlayingHands = start.copy(
            hands = listOf(
                start.hands[0].drop(1),
                start.hands[1] + start.hands[0].first(),
                start.hands[2],
                start.hands[3],
            ),
            phase = HeartsPhase.PLAYING,
            tricksPlayed = 0,
        )
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.decodeState(HeartsEngine.encodeState(unevenPlayingHands))
        }

        val unevenPassingHands = unevenPlayingHands.copy(phase = HeartsPhase.PASSING)
        assertThrows(IllegalArgumentException::class.java) {
            HeartsEngine.decodeState(HeartsEngine.encodeState(unevenPassingHands))
        }
    }

    private fun startPlay(seed: Long): HeartsState {
        var state = HeartsEngine.initialState(HeartsEngine.newMatch(seed, Pack.EASY))
        while (state.phase == HeartsPhase.PASSING) state = playFirstAction(state)
        return state
    }

    private fun playFirstTrick(opening: HeartsState): HeartsState {
        var state = opening
        repeat(HeartsRules.PLAYER_COUNT) { state = playFirstAction(state) }
        return state
    }

    private fun playFirstAction(state: HeartsState): HeartsState =
        HeartsEngine.applyAction(state, HeartsEngine.legalActions(state).first())

    private fun encodeLegacyState(
        state: HeartsState,
        trick: List<HeartsPlayedCard> = state.trick,
    ): ByteArray = VersionedStateCodec.encode(0x57485453) { output ->
        fun writeCard(card: Card) {
            output.writeByte(card.rank)
            output.writeByte(card.suit.ordinal)
            output.writeBoolean(card.faceUp)
        }
        fun writeCards(cards: List<Card>) {
            output.writeInt(cards.size)
            cards.forEach(::writeCard)
        }
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        output.writeInt(state.hands.size)
        state.hands.forEach(::writeCards)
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
            if (selection != null) writeCards(selection)
        }
        output.writeInt(trick.size)
        trick.forEach { played ->
            output.writeInt(played.playerId)
            writeCard(played.card)
        }
        output.writeInt(state.tricksPlayed)
        output.writeBoolean(state.heartsBroken)
    }

    private fun completed(match: HeartsMatch, scores: List<Int>) = HeartsState(
        match = match,
        hands = List(HeartsRules.PLAYER_COUNT) { emptyList() },
        scores = scores,
        roundStartScores = scores,
        phase = HeartsPhase.COMPLETE,
        round = 4,
        turn = 0,
        passSelections = List(HeartsRules.PLAYER_COUNT) { null },
        trick = emptyList(),
        tricksPlayed = HeartsRules.CARDS_PER_HAND,
        heartsBroken = true,
        lastTrick = listOf(
            HeartsPlayedCard(0, Card(1, Suit.CLUBS)),
            HeartsPlayedCard(1, Card(3, Suit.CLUBS)),
            HeartsPlayedCard(2, Card(4, Suit.CLUBS)),
            HeartsPlayedCard(3, Card(5, Suit.CLUBS)),
        ),
    )
}
