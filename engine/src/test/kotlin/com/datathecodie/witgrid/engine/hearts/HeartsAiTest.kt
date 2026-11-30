package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HeartsAiTest {
    @Test
    fun eachStrengthReturnsALegalActionAndTheHintMatchesTheExpertMove() {
        val state = HeartsEngine.initialState(HeartsEngine.newMatch(73, Pack.EASY))
        val legal = HeartsEngine.legalActions(state)

        val actions = Pack.entries.associateWith { strength ->
            checkNotNull(HeartsEngine.computerAction(state, strength))
                .also { assertTrue(it in legal) }
        }

        assertEquals(actions.getValue(Pack.EXPERT), HeartsEngine.hintAction(state))
        assertTrue(HeartsAi.actionSeed(state, state.turn) != HeartsAi.actionSeed(state.copy(
            match = state.match.copy(seed = state.match.seed + 1),
        ), state.turn))
    }

    @Test
    fun sampledHandsPreserveActingHandAndResampleHumanPassSelection() {
        val match = HeartsEngine.newMatch(91, Pack.MEDIUM)
        val opening = HeartsEngine.initialState(match)
        val firstPass = HeartsEngine.legalActions(opening).first()
        val afterFirstPass = HeartsEngine.applyAction(opening, firstPass)
        val actingPlayer = HeartsEngine.players(match).single { it.id == afterFirstPass.turn }

        val sampled = HeartsAi.determinise(afterFirstPass, actingPlayer, SplitMix64(99))

        assertEquals(afterFirstPass.hands[actingPlayer.id], sampled.hands[actingPlayer.id])
        val firstPlayerSelection = checkNotNull(sampled.passSelections.first())
        assertEquals(HeartsRules.PASS_COUNT, firstPlayerSelection.size)
        assertTrue(firstPlayerSelection.all { it in sampled.hands.first() })
        assertTrue(sampled.hands.all { it.size == HeartsRules.CARDS_PER_HAND })
        assertEquals(52, sampled.hands.flatten().distinct().size)
        assertEquals(afterFirstPass.trick, sampled.trick)

        val alternativeHumanPass = afterFirstPass.copy(
            passSelections = afterFirstPass.passSelections.toMutableList().also {
                it[0] = afterFirstPass.hands[0].drop(3).take(HeartsRules.PASS_COUNT)
            },
        )
        val sampledAlternative = HeartsAi.determinise(alternativeHumanPass, actingPlayer, SplitMix64(99))
        assertEquals(sampled.hands, sampledAlternative.hands)
        assertEquals(sampled.passSelections, sampledAlternative.passSelections)

        var playing = opening
        while (playing.phase == HeartsPhase.PASSING) {
            playing = HeartsEngine.applyAction(playing, HeartsEngine.legalActions(playing).first())
        }
        val afterOpeningPlay = HeartsEngine.applyAction(playing, HeartsEngine.legalActions(playing).single())
        val nextPlayer = HeartsEngine.players(match).single { it.id == afterOpeningPlay.turn }
        val sampledPlay = HeartsAi.determinise(afterOpeningPlay, nextPlayer, SplitMix64(100))
        val visibleCards = sampledPlay.hands.flatten() + sampledPlay.trick.map { it.card }

        assertEquals(afterOpeningPlay.hands[nextPlayer.id], sampledPlay.hands[nextPlayer.id])
        assertEquals(afterOpeningPlay.trick, sampledPlay.trick)
        assertEquals(visibleCards.size, visibleCards.distinct().size)
    }

    @Test
    fun actionSeedUsesTheObservedPositionAndIgnoresOpponentCardAllocation() {
        val state = HeartsEngine.initialState(HeartsEngine.newMatch(104, Pack.HARD))
        val redistributed = state.copy(
            hands = listOf(state.hands[0], state.hands[2], state.hands[3], state.hands[1]),
        )

        assertEquals(HeartsAi.actionSeed(state, 0), HeartsAi.actionSeed(redistributed, 0))
        assertNotEquals(
            HeartsAi.actionSeed(state, 0),
            HeartsAi.actionSeed(state.copy(scores = listOf(1, 0, 0, 0)), 0),
        )
    }

    @Test
    fun terminalOutcomeIsScoredFromEachSeatAndTiedLowestScoresDraw() {
        val match = HeartsEngine.newMatch(2, Pack.EXPERT)
        val win = completed(match, listOf(20, 35, 45, 51))
        val draw = completed(match, listOf(20, 20, 35, 51))

        assertEquals(MatchOutcome.WIN, HeartsAi.outcomeFor(win, MatchPlayer(0, true)))
        assertEquals(MatchOutcome.LOSS, HeartsAi.outcomeFor(win, MatchPlayer(1, false)))
        assertEquals(MatchOutcome.DRAW, HeartsAi.outcomeFor(draw, MatchPlayer(0, true)))
        assertEquals(MatchOutcome.DRAW, HeartsAi.outcomeFor(draw, MatchPlayer(1, false)))
        assertEquals(MatchOutcome.LOSS, HeartsAi.outcomeFor(draw, MatchPlayer(3, false)))

        val opponentTie = completed(match, listOf(90, 80, 80, 114))
        assertEquals(MatchOutcome.LOSS, HeartsAi.outcomeFor(opponentTie, MatchPlayer(0, true)))
        assertEquals(MatchOutcome.DRAW, HeartsAi.outcomeFor(opponentTie, MatchPlayer(1, false)))
        assertEquals(MatchOutcome.DRAW, HeartsAi.outcomeFor(opponentTie, MatchPlayer(2, false)))
        assertEquals(MatchOutcome.LOSS, HeartsAi.outcomeFor(opponentTie, MatchPlayer(3, false)))
    }

    @Test
    fun swappingHiddenHandsAndOtherSeatsPrivatePassesDoesNotLeakIntoSearchOrHints() {
        val opening = HeartsEngine.initialState(HeartsEngine.newMatch(104, Pack.HARD))
        val swappedOpening = opening.copy(
            hands = listOf(opening.hands[0], opening.hands[2], opening.hands[1], opening.hands[3]),
        )
        val human = MatchPlayer(0, true)

        assertEquals(
            HeartsAi.determinise(opening, human, SplitMix64(99)),
            HeartsAi.determinise(swappedOpening, human, SplitMix64(99)),
        )
        assertEquals(HeartsEngine.hintAction(opening), HeartsEngine.hintAction(swappedOpening))
        assertEquals(
            HeartsEngine.computerAction(opening, Pack.HARD),
            HeartsEngine.computerAction(swappedOpening, Pack.HARD),
        )

        val afterHumanPass = HeartsEngine.applyAction(opening, HeartsEngine.legalActions(opening).first())
        val afterSeatOnePass = HeartsEngine.applyAction(
            afterHumanPass,
            HeartsEngine.legalActions(afterHumanPass).first(),
        )
        val altPassState = afterSeatOnePass.copy(
            hands = listOf(
                afterSeatOnePass.hands[1],
                afterSeatOnePass.hands[0],
                afterSeatOnePass.hands[2],
                afterSeatOnePass.hands[3],
            ),
            passSelections = listOf(
                afterSeatOnePass.hands[1].drop(2).take(HeartsRules.PASS_COUNT),
                afterSeatOnePass.hands[0].drop(4).take(HeartsRules.PASS_COUNT),
                null,
                null,
            ),
        )
        val seatTwo = MatchPlayer(2, false)
        assertEquals(
            HeartsAi.determinise(afterSeatOnePass, seatTwo, SplitMix64(123)),
            HeartsAi.determinise(altPassState, seatTwo, SplitMix64(123)),
        )
        assertEquals(
            HeartsEngine.computerAction(afterSeatOnePass, Pack.EXPERT),
            HeartsEngine.computerAction(altPassState, Pack.EXPERT),
        )

        var playing = opening
        while (playing.phase == HeartsPhase.PASSING) {
            playing = HeartsEngine.applyAction(playing, HeartsEngine.legalActions(playing).first())
        }
        val firstPlay = HeartsEngine.applyAction(playing, HeartsEngine.legalActions(playing).single())
        val actor = firstPlay.turn
        val otherSeats = (0 until HeartsRules.PLAYER_COUNT).filter { it != actor }
        val equalSizeSeats = otherSeats.filter { candidate ->
            otherSeats.any { other -> other != candidate && firstPlay.hands[other].size == firstPlay.hands[candidate].size }
        }
        val swapA = equalSizeSeats[0]
        val swapB = equalSizeSeats.first { it != swapA && firstPlay.hands[it].size == firstPlay.hands[swapA].size }
        val swappedPlayHands = firstPlay.hands.toMutableList().also { list ->
            val tmp = list[swapA]
            list[swapA] = list[swapB]
            list[swapB] = tmp
        }
        val swappedPlay = firstPlay.copy(hands = swappedPlayHands)
        assertEquals(
            HeartsEngine.computerAction(firstPlay, Pack.HARD),
            HeartsEngine.computerAction(swappedPlay, Pack.HARD),
        )
    }

    @Test
    fun lateHandPlayoutStopsAtHandBoundaryWithoutInspectingNextDeal() {
        val state = HeartsState(
            match = HeartsMatch(55L, Pack.EXPERT),
            hands = listOf(
                emptyList(),
                emptyList(),
                emptyList(),
                listOf(Card(5, Suit.CLUBS)),
            ),
            scores = listOf(12, 18, 25, 30),
            roundStartScores = listOf(0, 0, 0, 0),
            phase = HeartsPhase.PLAYING,
            round = 0,
            turn = 3,
            passSelections = List(HeartsRules.PLAYER_COUNT) { null },
            trick = listOf(
                HeartsPlayedCard(0, Card(2, Suit.CLUBS)),
                HeartsPlayedCard(1, Card(3, Suit.CLUBS)),
                HeartsPlayedCard(2, Card(4, Suit.CLUBS)),
            ),
            tricksPlayed = 12,
            heartsBroken = true,
        )

        val boundary = HeartsAi.applyPlayoutAction(state, HeartsAction.Play(Card(5, Suit.CLUBS)), SplitMix64(1L))

        assertEquals(1, boundary.round)
        assertTrue(boundary.hands.all { it.isEmpty() })
        assertEquals(listOf(12, 18, 25, 30), boundary.scores)
        assertEquals(6, HeartsAi.estimate(boundary, MatchPlayer(0, true)))
    }

    @Test
    fun heuristicPrefersLowerScoreAndPenalisesAHandWithPointCards() {
        val state = HeartsEngine.initialState(HeartsEngine.newMatch(23, Pack.EASY)).copy(
            phase = HeartsPhase.PLAYING,
            hands = listOf(
                listOf(Card(12, Suit.SPADES), Card(2, Suit.CLUBS)),
                listOf(Card(3, Suit.CLUBS), Card(4, Suit.CLUBS)),
                listOf(Card(5, Suit.CLUBS), Card(6, Suit.CLUBS)),
                listOf(Card(7, Suit.CLUBS), Card(8, Suit.CLUBS)),
            ),
            scores = listOf(10, 0, 0, 0),
            roundStartScores = listOf(10, 0, 0, 0),
            trick = emptyList(),
        )

        assertTrue(HeartsAi.estimate(state, MatchPlayer(1, false)) > HeartsAi.estimate(state, MatchPlayer(0, true)))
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
    )
}
