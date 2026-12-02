package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesAiTest {
    @Test
    fun nextLeadIgnoresTheDisplayedTrick() {
        val aceOfClubs = Card(1, Suit.CLUBS, true)
        val beforeCompletion = SpadesState(
            match = SpadesMatch(89L, Pack.EXPERT),
            hands = listOf(
                listOf(Card(3, Suit.CLUBS, true), Card(3, Suit.HEARTS, true)),
                listOf(Card(4, Suit.DIAMONDS, true), Card(4, Suit.SPADES, true)),
                listOf(Card(5, Suit.CLUBS, true), Card(5, Suit.HEARTS, true)),
                listOf(aceOfClubs, Card(6, Suit.DIAMONDS, true), Card(6, Suit.HEARTS, true)),
            ),
            bids = listOf(2, 2, 2, 2),
            tricksWon = listOf(3, 3, 2, 2),
            currentTrick = listOf(
                SpadesPlay(0, Card(2, Suit.CLUBS, true)),
                SpadesPlay(1, Card(2, Suit.DIAMONDS, true)),
                SpadesPlay(2, Card(4, Suit.CLUBS, true)),
            ),
            turn = 3,
            completedTricks = 10,
            spadesBroken = true,
            voidSuits = listOf(emptySet(), setOf(Suit.CLUBS), emptySet(), emptySet()),
        )
        val lead = SpadesEngine.applyAction(beforeCompletion, SpadesAction.Play(aceOfClubs))
        assertTrue(lead.currentTrick.isEmpty())
        assertEquals(SpadesRules.SEAT_COUNT, lead.lastTrick.size)
        val legal = SpadesEngine.legalActions(lead)
        assertEquals(2, legal.size)
        val withoutDisplay = lead.copy(lastTrick = emptyList())

        for (strength in Pack.entries) {
            val move = checkNotNull(SpadesEngine.computerAction(lead, strength))
            assertTrue(move in legal)
            assertEquals(SpadesEngine.computerAction(withoutDisplay, strength), move, strength.name)
        }
    }

    @Test
    fun expertCandidateSetKeepsTheCheapestDiscardOutsideTheTopFive() {
        val cheapest = Card(2, Suit.DIAMONDS, true)
        val ranked = listOf(
            Card(3, Suit.CLUBS, true),
            Card(4, Suit.CLUBS, true),
            Card(5, Suit.CLUBS, true),
            Card(6, Suit.CLUBS, true),
            Card(7, Suit.CLUBS, true),
            cheapest,
        ).map { SpadesAction.Play(it) }

        val candidates = SpadesAi.expertCandidates(ranked)

        assertEquals(6, candidates.size)
        assertTrue(SpadesAction.Play(cheapest) in candidates)
    }

    @Test
    fun determinizationsKeepKnownCardsAndShuffleOnlyUnseenHands() {
        val state = stateDuringSecondTrick()
        val player = MatchPlayer(state.turn, isHuman = state.turn == SpadesRules.HUMAN_SEAT)
        val sampled = SpadesAi.determinise(state, player, SplitMix64(81L))
        val repeated = SpadesAi.determinise(state, player, SplitMix64(81L))

        assertEquals(sampled, repeated)
        assertEquals(state.hands[player.id], sampled.hands[player.id])
        assertEquals(state.currentTrick, sampled.currentTrick)
        assertEquals(state.hands.map { it.size }, sampled.hands.map { it.size })

        val sampledCards = sampled.hands.flatten() + sampled.currentTrick.map { it.card }
        assertEquals(sampledCards.size, sampledCards.map { it.suit to it.rank }.toSet().size)
        assertEquals(
            Deck.STANDARD_SIZE,
            sampledCards.size + state.completedTricks * SpadesRules.SEAT_COUNT,
        )
        assertTrue(sampled.hands.flatten().all { it.faceUp })
    }

    @Test
    fun everyPackProducesARepeatableLegalMoveFromTheMatchState() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(63L, Pack.EASY))

        for (pack in Pack.entries) {
            val first = SpadesEngine.computerAction(state, pack)
            val second = SpadesEngine.computerAction(state, pack)
            assertTrue(first != null && first in SpadesEngine.legalActions(state))
            assertEquals(first, second)
        }
    }

    @Test
    fun easyBiddingUsesTheHandEstimateAndAceHasHighCardValue() {
        val hand = listOf(Card(1, Suit.HEARTS, true))
        assertEquals(9, SpadesAi.handStrength(hand))
        assertEquals(2, SpadesAi.estimatedBid(hand))

        val state = SpadesEngine.initialState(SpadesEngine.newMatch(63L, Pack.EASY))
        val firstBid = SpadesEngine.computerAction(state, Pack.EASY)
        val repeatedBid = SpadesEngine.computerAction(state, Pack.EASY)
        assertEquals(firstBid, repeatedBid)
        assertTrue(firstBid is SpadesAction.Bid)
        assertEquals(
            SpadesAi.estimatedBid(state.hands[state.turn]).coerceAtLeast(1),
            (firstBid as SpadesAction.Bid).tricks,
        )
    }

    @Test
    fun mediumAndExpertBidThirteenWithEveryTrumpAndANilPartner() {
        val state = biddingState(Deck.standard().filter { it.suit == Suit.SPADES }, partnerBid = 0)
        for (pack in listOf(Pack.MEDIUM, Pack.EXPERT)) {
            val bid = SpadesEngine.computerAction(state, pack)
            assertEquals(SpadesAction.Bid(13), bid)
            assertEquals(bid, SpadesEngine.computerAction(state, pack))
        }
    }

    @Test
    fun hardBidsNilOnLowCardsOnlyWhenItsPartnerHasAContract() {
        val hand = Deck.standard().filter { it.suit != Suit.SPADES && it.rank in 2..6 }.take(13)
        assertEquals(SpadesAction.Bid(0), SpadesEngine.computerAction(biddingState(hand, 3), Pack.HARD))
        assertEquals(SpadesAction.Bid(1), SpadesEngine.computerAction(biddingState(hand, 0), Pack.HARD))

        val partnerNotBid = biddingState(hand, 3).copy(bids = listOf(null, 2, null, null))
        assertEquals(SpadesAction.Bid(1), SpadesEngine.computerAction(partnerNotBid, Pack.HARD))
    }

    @Test
    fun sampleKeepsThePublicOpeningCardWithTheLeaderDuringBidding() {
        val state = biddingState(Deck.standard().filter { it.suit == Suit.SPADES }, partnerBid = 0)
        val twoOfClubs = Card(2, Suit.CLUBS, true)
        for (seed in 1L..8L) {
            val sampled = SpadesAi.determinise(state, MatchPlayer(2, false), SplitMix64(seed))
            assertTrue(twoOfClubs in sampled.hands[state.leader])
        }
    }

    @Test
    fun mediumWinsWithTheLowestTrumpAndEasyStillTakesTheAvailableTrick() {
        val lowTrump = Card(3, Suit.SPADES, true)
        val highTrump = Card(1, Suit.SPADES, true)
        val state = SpadesState(
            match = SpadesMatch(47L, Pack.MEDIUM),
            hands = listOf(
                listOf(highTrump, lowTrump, Card(2, Suit.DIAMONDS, true)),
                listOf(Card(12, Suit.DIAMONDS, true), Card(2, Suit.HEARTS, true)),
                listOf(Card(7, Suit.CLUBS, true), Card(3, Suit.HEARTS, true)),
                listOf(Card(13, Suit.DIAMONDS, true), Card(4, Suit.HEARTS, true)),
            ),
            bids = listOf(4, 3, 3, 2),
            tricksWon = listOf(3, 3, 3, 1),
            currentTrick = clubTrick(),
            leader = 1,
            turn = 0,
            completedTricks = 10,
        )
        assertEquals(SpadesAction.Play(lowTrump), SpadesEngine.computerAction(state, Pack.MEDIUM))
        val easy = requireNotNull(SpadesEngine.computerAction(state, Pack.EASY))
        val winners = listOf<SpadesAction>(SpadesAction.Play(lowTrump), SpadesAction.Play(highTrump))
        assertTrue(easy in winners)
    }

    @Test
    fun allPacksCoverTheirNilPartnerWhenAWinningTrumpIsAvailable() {
        val trump = Card(3, Suit.SPADES, true)
        val state = SpadesState(
            match = SpadesMatch(48L, Pack.EASY),
            hands = listOf(
                listOf(Card(2, Suit.DIAMONDS, true), trump),
                listOf(Card(12, Suit.DIAMONDS, true)),
                listOf(Card(7, Suit.CLUBS, true)),
                listOf(Card(13, Suit.DIAMONDS, true)),
            ),
            bids = listOf(4, 3, 0, 2),
            tricksWon = listOf(5, 3, 0, 3),
            currentTrick = listOf(
                SpadesPlay(1, Card(13, Suit.CLUBS, true)),
                SpadesPlay(2, Card(1, Suit.CLUBS, true)),
                SpadesPlay(3, Card(5, Suit.CLUBS, true)),
            ),
            leader = 1,
            turn = 0,
            completedTricks = 11,
            teamScores = listOf(150, 0),
            voidSuits = listOf(emptySet(), emptySet(), setOf(Suit.DIAMONDS, Suit.SPADES), emptySet()),
        )
        for (pack in Pack.entries) {
            assertEquals(SpadesAction.Play(trump), SpadesEngine.computerAction(state, pack), pack.name)
        }
    }

    @Test
    fun hardCoversLiveNilPartnerBeforeDumpingWhenOnlyHighCardCanWin() {
        val highClub = Card(1, Suit.CLUBS, true)
        val state = SpadesState(
            match = SpadesMatch(481L, Pack.HARD),
            hands = listOf(
                listOf(highClub, Card(4, Suit.DIAMONDS, true)),
                listOf(Card(6, Suit.HEARTS, true)),
                listOf(Card(7, Suit.HEARTS, true)),
                listOf(Card(8, Suit.DIAMONDS, true)),
            ),
            bids = listOf(1, 2, 0, 1),
            tricksWon = listOf(1, 2, 0, 1),
            currentTrick = listOf(SpadesPlay(3, Card(2, Suit.CLUBS, true))),
            leader = 3,
            turn = 0,
            completedTricks = 11,
            voidSuits = listOf(
                emptySet(),
                setOf(Suit.CLUBS, Suit.SPADES),
                setOf(Suit.CLUBS, Suit.SPADES),
                emptySet(),
            ),
        )

        assertEquals(SpadesAction.Play(highClub), SpadesEngine.computerAction(state, Pack.HARD))
    }

    @Test
    fun expertLooksPastTheCurrentTrickToAvoidATenBagPenalty() {
        val diamondAce = Card(1, Suit.DIAMONDS, true)
        val heartKing = Card(13, Suit.HEARTS, true)
        val state = SpadesState(
            match = SpadesMatch(49L, Pack.HARD),
            hands = listOf(
                listOf(diamondAce, heartKing),
                listOf(Card(12, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(3, Suit.DIAMONDS, true)),
            ),
            bids = listOf(3, 3, 3, 2),
            tricksWon = listOf(3, 3, 3, 2),
            currentTrick = clubTrick(),
            leader = 1,
            turn = 0,
            completedTricks = 11,
            teamScores = listOf(180, 150),
            teamBags = listOf(9, 0),
            voidSuits = listOf(emptySet(), setOf(Suit.DIAMONDS), setOf(Suit.HEARTS), setOf(Suit.HEARTS)),
        )

        // Seat 1's club ace wins this trick, so seat 1 leads the last trick with its only card. It is void
        // in diamonds, so that card is the heart queen. Keeping the heart king would win the last trick and
        // take the tenth bag; shed the king now and throw the diamond ace on the heart lead.
        assertEquals(SpadesAction.Play(heartKing), SpadesEngine.computerAction(state, Pack.HARD))
        assertEquals(SpadesAction.Play(heartKing), SpadesEngine.computerAction(state, Pack.EXPERT))
        assertEquals(SpadesAction.Play(heartKing), SpadesEngine.hintAction(state))

        val swapped = state.copy(hands = listOf(state.hands[0], state.hands[1], state.hands[3], state.hands[2]))
        for (pack in Pack.entries) {
            assertEquals(SpadesEngine.computerAction(state, pack), SpadesEngine.computerAction(swapped, pack), pack.name)
        }
    }

    @Test
    fun everyPackKeepsItsBidAndPlayWhenUnseenCardsChangeOwners() {
        val bidding = SpadesEngine.initialState(SpadesEngine.newMatch(83L, Pack.EXPERT))
        for (state in listOf(bidding, stateDuringSecondTrick())) {
            val otherSeats = state.hands.indices.filter { it != state.turn && it != state.leader }
            val (first, second) = otherSeats
            val hiddenHands = state.hands.toMutableList()
            hiddenHands[first] = state.hands[second]
            hiddenHands[second] = state.hands[first]
            val swapped = state.copy(hands = hiddenHands)
            for (pack in Pack.entries) {
                assertEquals(
                    SpadesEngine.computerAction(state, pack),
                    SpadesEngine.computerAction(swapped, pack),
                    pack.name,
                )
            }
        }
    }

    @Test
    fun aiSeedUsesTheMatchSeedAndActionCount() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(9182L, Pack.MEDIUM))
        val afterBid = SpadesEngine.applyAction(state, SpadesAction.Bid(3))

        assertEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(state))
        assertNotEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(afterBid))
        assertNotEquals(SpadesAi.seedFor(state), SpadesAi.seedFor(state.copy(match = state.match.copy(seed = 9183L))))
    }

    @Test
    fun terminalOutcomeUsesTheActingSeatTeam() {
        val state = SpadesEngine.initialState(SpadesEngine.newMatch(12L, Pack.EASY))
        val teamZeroWin = state.copy(completedTricks = SpadesRules.TRICKS_PER_HAND, teamScores = listOf(40, 20))
        val teamOneWin = teamZeroWin.copy(teamScores = listOf(20, 40))
        val draw = teamZeroWin.copy(teamScores = listOf(40, 40))

        assertEquals(MatchOutcome.WIN, SpadesAi.outcomeFor(teamZeroWin, MatchPlayer(2, false)))
        assertEquals(MatchOutcome.LOSS, SpadesAi.outcomeFor(teamZeroWin, MatchPlayer(3, false)))
        assertEquals(MatchOutcome.WIN, SpadesAi.outcomeFor(teamOneWin, MatchPlayer(1, false)))
        assertEquals(MatchOutcome.DRAW, SpadesAi.outcomeFor(draw, MatchPlayer(0, true)))
    }

    @Test
    fun determiniseRespectsPubliclyKnownVoidSuitsAndResistsHiddenHandSwaps() {
        val stateWithCurrentTrickVoid = SpadesState(
            match = SpadesMatch(seed = 88L, strength = Pack.HARD),
            hands = listOf(
                listOf(Card(5, Suit.CLUBS, true), Card(6, Suit.HEARTS, true)),
                listOf(Card(7, Suit.DIAMONDS, true)),
                listOf(Card(8, Suit.CLUBS, true), Card(9, Suit.SPADES, true)),
                listOf(Card(10, Suit.CLUBS, true)),
            ),
            bids = listOf(2, 1, 2, 1),
            tricksWon = listOf(3, 3, 3, 2),
            currentTrick = listOf(
                SpadesPlay(0, Card(2, Suit.CLUBS, true)),
                SpadesPlay(1, Card(2, Suit.DIAMONDS, true)),
                SpadesPlay(2, Card(3, Suit.CLUBS, true)),
            ),
            leader = 0,
            turn = 3,
            completedTricks = 11,
            spadesBroken = false,
        )
        // Seat 3 acts; seat 1 discarded a diamond on a club lead so seat 1 cannot receive any club.
        val actor = MatchPlayer(3, isHuman = false)
        for (sampleSeed in 1L..20L) {
            val sampled = SpadesAi.determinise(stateWithCurrentTrickVoid, actor, SplitMix64(sampleSeed))
            assertTrue(sampled.hands[1].none { it.suit == Suit.CLUBS })
        }

        // Drive an off-suit discard through the engine, finish the trick, and round-trip the save.
        val beforeTrickVoid = SpadesState(
            match = SpadesMatch(seed = 89L, strength = Pack.EXPERT),
            hands = listOf(
                listOf(Card(10, Suit.CLUBS, true), Card(5, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true), Card(7, Suit.DIAMONDS, true)),
                listOf(Card(3, Suit.CLUBS, true), Card(8, Suit.CLUBS, true)),
                listOf(Card(4, Suit.CLUBS, true), Card(9, Suit.CLUBS, true)),
            ),
            bids = listOf(2, 1, 2, 1),
            tricksWon = listOf(3, 3, 3, 2),
            currentTrick = emptyList(),
            leader = 0,
            turn = 0,
            completedTricks = 11,
        )
        var afterTrickVoid = beforeTrickVoid
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(10, Suit.CLUBS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(2, Suit.DIAMONDS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(3, Suit.CLUBS, true)))
        afterTrickVoid = SpadesEngine.applyAction(afterTrickVoid, SpadesAction.Play(Card(4, Suit.CLUBS, true)))
        assertEquals(12, afterTrickVoid.completedTricks)
        assertEquals(0, afterTrickVoid.turn)
        assertEquals(setOf(Suit.CLUBS), afterTrickVoid.voidSuits[1])

        val restored = SpadesEngine.decodeState(SpadesEngine.encodeState(afterTrickVoid))
        assertEquals(afterTrickVoid, restored)
        val human = MatchPlayer(0, isHuman = true)
        for (sampleSeed in 1L..20L) {
            val sampled = SpadesAi.determinise(restored, human, SplitMix64(sampleSeed))
            assertTrue(sampled.hands[1].none { it.suit == Suit.CLUBS })
        }

        val swapped = restored.copy(
            hands = listOf(
                restored.hands[0],
                restored.hands[1],
                restored.hands[3],
                restored.hands[2],
            ),
        )
        assertEquals(
            SpadesAi.determinise(restored, human, SplitMix64(99L)),
            SpadesAi.determinise(swapped, human, SplitMix64(99L)),
        )
    }

    @Test
    fun playoutStopsAtHandBoundaryAndSeedDiffersAcrossHands() {
        val state = SpadesState(
            match = SpadesMatch(seed = 70L, strength = Pack.EXPERT),
            hands = listOf(
                emptyList(),
                emptyList(),
                emptyList(),
                listOf(Card(5, Suit.HEARTS, true)),
            ),
            bids = listOf(4, 3, 3, 3),
            tricksWon = listOf(5, 2, 5, 0),
            currentTrick = listOf(
                SpadesPlay(0, Card(2, Suit.HEARTS, true)),
                SpadesPlay(1, Card(3, Suit.HEARTS, true)),
                SpadesPlay(2, Card(4, Suit.HEARTS, true)),
            ),
            leader = 0,
            turn = 3,
            completedTricks = 12,
            teamScores = listOf(20, 10),
            teamBags = listOf(9, 1),
        )
        val boundary = SpadesAi.applyPlayoutAction(state, SpadesAction.Play(Card(5, Suit.HEARTS, true)))
        assertEquals(1, boundary.handNumber)
        assertTrue(boundary.hands.all { it.isEmpty() })
        assertEquals(listOf(-7, -50), boundary.teamScores)
        assertEquals(listOf(2, 1), boundary.teamBags)

        val handZero = SpadesEngine.initialState(SpadesEngine.newMatch(70L, Pack.EASY))
        val handOne = handZero.copy(handNumber = 1)
        assertNotEquals(SpadesAi.seedFor(handZero), SpadesAi.seedFor(handOne))
    }

    private fun stateDuringSecondTrick(): SpadesState {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(211L, Pack.MEDIUM))
        repeat(SpadesRules.SEAT_COUNT) {
            state = SpadesEngine.applyAction(state, SpadesAction.Bid(2))
        }
        repeat(SpadesRules.SEAT_COUNT + 1) {
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
        }
        return state
    }

    private fun biddingState(cards: List<Card>, partnerBid: Int): SpadesState {
        val otherHands = Deck.standard().filterNot { it in cards }.chunked(SpadesRules.TRICKS_PER_HAND)
        val hands = listOf(otherHands[0], otherHands[1], cards, otherHands[2])
            .map { hand -> hand.map { it.withFaceUp(true) } }
        return SpadesState(
            match = SpadesMatch(45L, Pack.EASY),
            hands = hands,
            bids = listOf(partnerBid, 2, null, null),
            leader = hands.indexOfFirst { Card(2, Suit.CLUBS, true) in it },
            turn = 2,
        )
    }

    private fun clubTrick(): List<SpadesPlay> = listOf(
        SpadesPlay(1, Card(1, Suit.CLUBS, true)),
        SpadesPlay(2, Card(4, Suit.CLUBS, true)),
        SpadesPlay(3, Card(5, Suit.CLUBS, true)),
    )
}
