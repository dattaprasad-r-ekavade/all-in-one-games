package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsPolicyTest {
    @Test
    fun easyShedScoreStaysOnTheActiveSuit() {
        val heartsNine = card(Suit.HEARTS, 9)
        val comet = action(ActionCard.COMET, Suit.HEARTS)
        val clubsFive = card(Suit.CLUBS, 5)
        val state = ladder(nextSize = 4)
        val stay = CrazyEightsAction.Play(heartsNine.id)
        val skip = CrazyEightsAction.Play(comet.id)
        val switchSuit = CrazyEightsAction.Play(clubsFive.id)

        assertTrue(CrazyEightsPolicy.easyShedScore(state, stay) > CrazyEightsPolicy.easyShedScore(state, skip))
        assertTrue(CrazyEightsPolicy.easyShedScore(state, stay) > CrazyEightsPolicy.easyShedScore(state, switchSuit))
        assertEquals(stay, CrazyEightsPolicy.preferredAction(state, Pack.EASY))
    }

    @Test
    fun suitControlScoreSwitchesIntoTheLongSuit() {
        val heartsNine = card(Suit.HEARTS, 9)
        val clubsFive = card(Suit.CLUBS, 5)
        val state = ladder(nextSize = 4)
        val stay = CrazyEightsAction.Play(heartsNine.id)
        val switchSuit = CrazyEightsAction.Play(clubsFive.id)

        assertTrue(
            CrazyEightsPolicy.suitControlScore(state, switchSuit) >
                CrazyEightsPolicy.suitControlScore(state, stay),
        )
        assertEquals(switchSuit, CrazyEightsPolicy.preferredAction(state, Pack.MEDIUM))
    }

    @Test
    fun tempoScoreSkipsAOneCardSeatAndDoesNotFeedOne() {
        val heartsNine = card(Suit.HEARTS, 9)
        val comet = action(ActionCard.COMET, Suit.HEARTS)
        val clubsFive = card(Suit.CLUBS, 5)
        val blocked = ladder(nextSize = 1)
        val skip = CrazyEightsAction.Play(comet.id)
        val feed = CrazyEightsAction.Play(clubsFive.id)

        assertTrue(
            CrazyEightsPolicy.tempoScore(blocked, skip, Pack.HARD) >
                CrazyEightsPolicy.tempoScore(blocked, feed, Pack.HARD),
        )
        assertEquals(skip, CrazyEightsPolicy.preferredAction(blocked, Pack.HARD))
        assertEquals(feed, CrazyEightsPolicy.preferredAction(blocked, Pack.MEDIUM))

        val mirror = action(ActionCard.MIRROR, Suit.HEARTS)
        val heartsFour = card(Suit.HEARTS, 4)
        val reverseAway = position(
            hand = listOf(mirror, heartsFour),
            top = card(Suit.HEARTS, 9),
            activeSuit = Suit.HEARTS,
            nextSize = 1,
            previousSize = 4,
        )
        val turnAround = CrazyEightsAction.Play(mirror.id)
        val straight = CrazyEightsAction.Play(heartsFour.id)
        assertTrue(
            CrazyEightsPolicy.tempoScore(reverseAway, turnAround, Pack.HARD) >
                CrazyEightsPolicy.tempoScore(reverseAway, straight, Pack.HARD),
        )

        val acrossIsShort = position(
            hand = listOf(comet, heartsNine),
            top = card(Suit.HEARTS, 2),
            activeSuit = Suit.HEARTS,
            nextSize = 4,
            acrossSize = 1,
        )
        val plain = CrazyEightsAction.Play(heartsNine.id)
        assertTrue(
            CrazyEightsPolicy.tempoScore(acrossIsShort, plain, Pack.HARD) >
                CrazyEightsPolicy.tempoScore(acrossIsShort, skip, Pack.HARD),
        )
        assertEquals(plain, CrazyEightsPolicy.preferredAction(acrossIsShort, Pack.HARD))
        assertEquals(plain, CrazyEightsPolicy.preferredAction(acrossIsShort, Pack.EXPERT))
    }

    @Test
    fun expertBlocksATwoCardSeatThatHardFeeds() {
        val comet = action(ActionCard.COMET, Suit.HEARTS)
        val clubsFive = card(Suit.CLUBS, 5)
        val state = ladder(nextSize = 2)
        val skip = CrazyEightsAction.Play(comet.id)
        val feed = CrazyEightsAction.Play(clubsFive.id)

        assertEquals(0, CrazyEightsPolicy.tempoScore(state, skip, Pack.HARD))
        assertEquals(0, CrazyEightsPolicy.tempoScore(state, feed, Pack.HARD))
        assertTrue(
            CrazyEightsPolicy.tempoScore(state, skip, Pack.EXPERT) >
                CrazyEightsPolicy.tempoScore(state, feed, Pack.EXPERT),
        )
        assertEquals(feed, CrazyEightsPolicy.preferredAction(state, Pack.HARD))
        assertEquals(skip, CrazyEightsPolicy.preferredAction(state, Pack.EXPERT))
    }

    @Test
    fun denialScoreNamesTheDepletedSuitAgainstAOneCardSeat() {
        val eight = card(Suit.SPADES, 8)
        val state = position(
            hand = listOf(eight, card(Suit.CLUBS, 3), card(Suit.CLUBS, 6), card(Suit.DIAMONDS, 4)),
            top = card(Suit.HEARTS, 7),
            activeSuit = Suit.HEARTS,
            nextSize = 1,
            earlierDiscard = listOf(1, 2, 3, 5, 6, 7, 9, 10, 11, 13).map { card(Suit.DIAMONDS, it) },
        )
        val depleted = CrazyEightsAction.Play(eight.id, Suit.DIAMONDS)
        val longer = CrazyEightsAction.Play(eight.id, Suit.CLUBS)

        assertEquals(Suit.entries.map { CrazyEightsAction.Play(eight.id, it) }, CrazyEightsRules.legalActions(state))
        assertTrue(CrazyEightsPolicy.denialScore(state, depleted) > CrazyEightsPolicy.denialScore(state, longer))
        assertEquals(longer, CrazyEightsPolicy.preferredAction(state, Pack.HARD))
        assertEquals(depleted, CrazyEightsPolicy.preferredAction(state, Pack.EXPERT))
    }

    @Test
    fun bridgeScoreKeepsTheRankThatSwitchesSuit() {
        val heartsNine = card(Suit.HEARTS, 9)
        val heartsFive = card(Suit.HEARTS, 5)
        val state = position(
            hand = listOf(heartsNine, heartsFive, card(Suit.CLUBS, 5)),
            top = card(Suit.HEARTS, 3),
            activeSuit = Suit.HEARTS,
        )
        val keepBridge = CrazyEightsAction.Play(heartsNine.id)
        val spendBridge = CrazyEightsAction.Play(heartsFive.id)

        assertTrue(CrazyEightsPolicy.bridgeScore(state, keepBridge) > CrazyEightsPolicy.bridgeScore(state, spendBridge))
        assertEquals(keepBridge, CrazyEightsPolicy.preferredAction(state, Pack.EXPERT))
        val hard = CrazyEightsPolicy.preferredAction(state, Pack.HARD) as CrazyEightsAction.Play
        assertEquals(minOf(heartsNine.id, heartsFive.id), hard.cardId)
    }

    @Test
    fun oneCardHandIsPlayedAtEveryStrength() {
        val heartsNine = card(Suit.HEARTS, 9)
        val winning = position(
            hand = listOf(heartsNine),
            top = card(Suit.HEARTS, 3),
            activeSuit = Suit.HEARTS,
            nextSize = 1,
        )
        val eight = card(Suit.SPADES, 8)
        val wildWin = position(
            hand = listOf(eight),
            top = card(Suit.CLUBS, 4),
            activeSuit = Suit.CLUBS,
            nextSize = 1,
        )
        for (pack in Pack.entries) {
            assertEquals(CrazyEightsAction.Play(heartsNine.id), CrazyEightsPolicy.preferredAction(winning, pack))
            assertEquals(
                CrazyEightsAction.Play(heartsNine.id),
                CrazyEightsAi.chooseAction(winning, pack, seed = 5L),
            )
            assertEquals(CrazyEightsAction.Play(eight.id, Suit.CLUBS), CrazyEightsPolicy.preferredAction(wildWin, pack))
        }
    }

    @Test
    fun middlePacksSometimesPlayThePackBelow() {
        val state = ladder(nextSize = 1)
        val easy = CrazyEightsAction.Play(card(Suit.HEARTS, 9).id)
        val medium = CrazyEightsAction.Play(card(Suit.CLUBS, 5).id)
        val hard = CrazyEightsAction.Play(action(ActionCard.COMET, Suit.HEARTS).id)
        assertEquals(easy, CrazyEightsPolicy.preferredAction(state, Pack.EASY))
        assertEquals(medium, CrazyEightsPolicy.preferredAction(state, Pack.MEDIUM))
        assertEquals(hard, CrazyEightsPolicy.preferredAction(state, Pack.HARD))
        assertEquals(hard, CrazyEightsPolicy.preferredAction(state, Pack.EXPERT))

        val seeds = 0L until 200L
        fun played(pack: Pack) = seeds.map { CrazyEightsAi.chooseAction(state, pack, it) }
        assertTrue(played(Pack.EASY).all { it == easy })
        assertTrue(played(Pack.EXPERT).all { it == hard })

        val mediumFallsBack = played(Pack.MEDIUM).count { it == easy }
        assertTrue(played(Pack.MEDIUM).all { it == easy || it == medium })
        assertTrue(mediumFallsBack in 1..120) { "medium fell back $mediumFallsBack times" }

        val hardFallsBack = played(Pack.HARD).count { it == medium }
        assertTrue(played(Pack.HARD).all { it == medium || it == hard })
        assertTrue(hardFallsBack in 1..80) { "hard fell back $hardFallsBack times" }

        assertTrue(CrazyEightsPolicy.weakMovePercent(Pack.MEDIUM) > CrazyEightsPolicy.weakMovePercent(Pack.HARD))
        assertEquals(0, CrazyEightsPolicy.weakMovePercent(Pack.EASY))
        assertEquals(0, CrazyEightsPolicy.weakMovePercent(Pack.EXPERT))
        assertEquals(Pack.EASY, CrazyEightsPolicy.weakerPack(Pack.MEDIUM))
        assertEquals(Pack.MEDIUM, CrazyEightsPolicy.weakerPack(Pack.HARD))
    }

    @Test
    fun swappingHiddenCardsAndTheStockOrderDoesNotChangeTheAction() {
        val opening = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(104L, Pack.HARD))
        val swappedOpening = opening.copy(
            hands = listOf(opening.hands[0], opening.hands[2], opening.hands[1], opening.hands[3]),
            stock = opening.stock.reversed(),
        )
        for (pack in Pack.entries) {
            assertEquals(
                CrazyEightsEngine.computerAction(opening, pack),
                CrazyEightsEngine.computerAction(swappedOpening, pack),
            )
        }

        val state = ladder(nextSize = 1)
        val hidden = state.copy(
            hands = listOf(
                state.hands[0].reversed(),
                state.hands[1].reversed(),
                state.hands[3],
                state.hands[2],
            ),
            stock = state.stock.reversed(),
        )
        for (pack in Pack.entries) {
            assertEquals(CrazyEightsPolicy.preferredAction(state, pack), CrazyEightsPolicy.preferredAction(hidden, pack))
            assertEquals(CrazyEightsAi.chooseAction(state, pack, 19L), CrazyEightsAi.chooseAction(hidden, pack, 19L))
        }
    }
}

private val deck = CrazyEightsRules.createDeck()

private fun card(suit: Suit, rank: Int): CrazyEightsCard =
    deck.single { it.suit == suit && it.rank == rank }

private fun action(kind: ActionCard, suit: Suit): CrazyEightsCard =
    deck.single { it.action == kind && it.suit == suit }

private fun ladder(nextSize: Int): CrazyEightsState = position(
    hand = listOf(
        card(Suit.HEARTS, 9),
        action(ActionCard.COMET, Suit.HEARTS),
        card(Suit.CLUBS, 5),
        card(Suit.CLUBS, 2),
        card(Suit.CLUBS, 3),
        card(Suit.CLUBS, 4),
    ),
    top = card(Suit.HEARTS, 5),
    activeSuit = Suit.HEARTS,
    nextSize = nextSize,
)

private fun position(
    hand: List<CrazyEightsCard>,
    top: CrazyEightsCard,
    activeSuit: Suit,
    nextSize: Int = 4,
    acrossSize: Int = 4,
    previousSize: Int = 4,
    earlierDiscard: List<CrazyEightsCard> = emptyList(),
): CrazyEightsState {
    val reserved = (hand + earlierDiscard + top).map { it.id }
    require(reserved.size == reserved.toSet().size)
    val pool = deck.filterNot { it.id in reserved.toSet() }.toMutableList()
    fun take(count: Int): List<CrazyEightsCard> = List(count) { pool.removeAt(pool.lastIndex) }
    return CrazyEightsState(
        match = CrazyEightsMatch(1L, Pack.EASY),
        hands = listOf(hand, take(nextSize), take(acrossSize), take(previousSize)),
        stock = pool.toList(),
        discard = earlierDiscard + top,
        activeSuit = activeSuit,
        currentPlayer = 0,
    )
}
