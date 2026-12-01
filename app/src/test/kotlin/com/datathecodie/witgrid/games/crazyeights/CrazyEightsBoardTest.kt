package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.ui.geometry.Offset
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsMatch
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsBoardTest {
    @Test
    fun stockPresentationCountsCardsAfterRecycleAndShowsPassWhenNothingCanBeDrawn() {
        val state = CrazyEightsState(
            match = CrazyEightsMatch(seed = 15L, strength = Pack.EASY),
            hands = listOf(listOf(CrazyEightsCard(1, Suit.CLUBS, rank = 2)), emptyList(), emptyList(), emptyList()),
            stock = emptyList(),
            discard = listOf(
                CrazyEightsCard(2, Suit.HEARTS, rank = 3),
                CrazyEightsCard(3, Suit.SPADES, rank = 4),
                CrazyEightsCard(4, Suit.DIAMONDS, rank = 5),
            ),
            activeSuit = Suit.CLUBS,
            currentPlayer = 0,
        )

        assertEquals(2, CrazyEightsBoardInput.stockActionCount(state))
        assertEquals(0, CrazyEightsBoardInput.stockActionCount(state.copy(discard = state.discard.takeLast(1))))
    }

    @Test
    fun presentationExposesActiveSeatDirectionAndSuitTargetMeetsMinimum() {
        val state = CrazyEightsState(
            match = CrazyEightsMatch(seed = 17L, strength = Pack.EASY),
            hands = listOf(emptyList(), emptyList(), emptyList(), emptyList()),
            stock = emptyList(),
            discard = listOf(CrazyEightsCard(1, Suit.CLUBS, rank = 2)),
            activeSuit = Suit.CLUBS,
            currentPlayer = 2,
            direction = -1,
        )
        val presentation = CrazyEightsBoardInput.presentation(state, enabled = true, suggestedAction = null)

        assertEquals(2, presentation.currentPlayer)
        assertEquals(-1, presentation.direction)
        assertTrue(SUIT_CHOICE_SIZE_DP >= 48)
    }

    @Test
    fun legalCardActionsPlayHandBuiltFixtureToTheEnd() {
        val match = CrazyEightsMatch(seed = 42L, strength = Pack.EASY)
        val deck = CrazyEightsRules.createDeck()
        fun heart(rank: Int) = deck.single { it.suit == Suit.HEARTS && it.rank == rank }

        val hands = listOf(
            listOf(heart(2), heart(6), heart(11)),
            listOf(heart(3), heart(7), heart(12)),
            listOf(heart(4), heart(9), heart(13)),
            listOf(heart(5), heart(10)),
        )
        val opening = heart(1)
        var state = CrazyEightsState(
            match = match,
            hands = hands,
            stock = deck - (hands.flatten() + opening).toSet(),
            discard = listOf(opening),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )

        val turnsPerSeat = 2
        repeat(hands.size * turnsPerSeat) {
            val currentPlayer = state.currentPlayer
            val card = state.hands[currentPlayer].first()
            val action = CrazyEightsBoardInput.playAction(state, card.id)
            assertNotNull(action)
            state = CrazyEightsRules.applyAction(state, requireNotNull(action))
        }

        assertEquals(3, state.winner)
        assertTrue(CrazyEightsRules.isFinished(state))
        assertEquals(hands.map { it.drop(turnsPerSeat) }, state.hands)
        assertTrue(CrazyEightsRules.legalActions(state).isEmpty())
    }

    @Test
    fun wildCardRequiresAChosenSuitAndDrawIsAvailableOnlyWithoutAPlayableCard() {
        val state = CrazyEightsState(
            match = CrazyEightsMatch(seed = 7L, strength = Pack.EASY),
            hands = listOf(
                listOf(CrazyEightsCard(id = 8, suit = Suit.CLUBS, rank = 8)),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
            stock = emptyList(),
            discard = listOf(CrazyEightsCard(id = 5, suit = Suit.HEARTS, rank = 3)),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )

        assertFalse(CrazyEightsBoardInput.canDraw(state))
        assertEquals(
            CrazyEightsAction.Play(cardId = 8, chosenSuit = Suit.SPADES),
            CrazyEightsBoardInput.playAction(state, cardId = 8, chosenSuit = Suit.SPADES),
        )
        assertEquals(null, CrazyEightsBoardInput.playAction(state, cardId = 8))

        val noPlayState = state.copy(
            hands = listOf(
                listOf(CrazyEightsCard(id = 2, suit = Suit.CLUBS, rank = 2)),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
        )
        assertTrue(CrazyEightsBoardInput.canDraw(noPlayState))
    }

    @Test
    fun hintNamesTheCardAndCalledSuitOrDrawOrPass() {
        val eight = CrazyEightsCard(id = 8, suit = Suit.CLUBS, rank = 8)
        val seven = CrazyEightsCard(id = 7, suit = Suit.HEARTS, rank = 7)
        val state = CrazyEightsState(
            match = CrazyEightsMatch(seed = 7L, strength = Pack.EXPERT),
            hands = listOf(
                listOf(eight, seven),
                listOf(CrazyEightsCard(id = 90, suit = Suit.SPADES, rank = 4)),
                listOf(CrazyEightsCard(id = 91, suit = Suit.SPADES, rank = 5)),
                listOf(CrazyEightsCard(id = 92, suit = Suit.SPADES, rank = 6)),
            ),
            stock = listOf(CrazyEightsCard(id = 93, suit = Suit.SPADES, rank = 9)),
            discard = listOf(CrazyEightsCard(id = 5, suit = Suit.CLUBS, rank = 8)),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )
        val wild = describeCrazyEightsHint(state, CrazyEightsAction.Play(eight.id, Suit.SPADES))
        assertEquals(CrazyEightsHint.Wild(eight.id, Suit.CLUBS, Suit.SPADES), wild)
        assertEquals(R.string.crazyeights_hint_wild, wild.template)
        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_wild,
                listOf(R.string.klondike_rank_8, R.string.klondike_suit_clubs, R.string.klondike_suit_spades),
            ),
            crazyEightsHintText(state, CrazyEightsAction.Play(eight.id, Suit.SPADES)),
        )
        val plain = describeCrazyEightsHint(state, CrazyEightsAction.Play(seven.id))
        assertEquals(CrazyEightsHint.Card(seven.id, Suit.HEARTS), plain)
        assertEquals(R.string.crazyeights_hint_card, plain.template)
        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_card,
                listOf(R.string.klondike_rank_7, R.string.klondike_suit_hearts),
            ),
            crazyEightsHintText(state, CrazyEightsAction.Play(seven.id)),
        )

        val draw = describeCrazyEightsHint(state, CrazyEightsAction.Draw)
        assertEquals(CrazyEightsHint.Draw, draw)
        assertEquals(R.string.crazyeights_hint_draw, draw.template)
        assertEquals(
            CrazyEightsStringSpec(R.string.crazyeights_hint_draw),
            crazyEightsHintText(state, CrazyEightsAction.Draw),
        )
        val passState = state.copy(stock = emptyList(), discard = state.discard.take(1))
        val pass = describeCrazyEightsHint(passState, CrazyEightsAction.Draw)
        assertEquals(CrazyEightsHint.Pass, pass)
        assertEquals(R.string.crazyeights_hint_pass, pass.template)
        assertEquals(
            CrazyEightsStringSpec(R.string.crazyeights_hint_pass),
            crazyEightsHintText(passState, CrazyEightsAction.Draw),
        )
        assertEquals(Suit.HEARTS, state.activeSuit)
        assertEquals(Suit.CLUBS, state.discard.last().suit)
    }

    @Test
    fun hintTextCoversEveryCardInTheDeckActionCardsWildsDrawAndPass() {
        val deck = CrazyEightsRules.createDeck()
        val match = CrazyEightsMatch(seed = 11L, strength = Pack.EXPERT)
        val filler = deck.takeLast(3)

        for (card in deck) {
            val state = CrazyEightsState(
                match = match,
                hands = listOf(listOf(card), listOf(filler[0]), listOf(filler[1]), listOf(filler[2])),
                stock = listOf(deck.first()),
                discard = listOf(CrazyEightsCard(id = 500, suit = card.suit ?: Suit.HEARTS, rank = 2)),
                activeSuit = card.suit ?: Suit.HEARTS,
                currentPlayer = 0,
            )
            if (card.isWild) {
                val expectedFace = if (card.action == ActionCard.PRISM) {
                    R.string.crazyeights_action_prism
                } else {
                    R.string.klondike_rank_8
                }
                val printedSuit = requireNotNull(card.suit)
                for (calledSuit in Suit.entries) {
                    val hintText = crazyEightsHintText(state, CrazyEightsAction.Play(card.id, calledSuit))
                    assertEquals(
                        CrazyEightsStringSpec(
                            template = R.string.crazyeights_hint_wild,
                            argumentResourceIds = listOf(
                                expectedFace,
                                crazyEightsSuitLabel(printedSuit),
                                crazyEightsSuitLabel(calledSuit),
                            ),
                        ),
                        hintText,
                    )
                }
            } else {
                val expectedFace = card.action?.let(::crazyEightsActionLabel)
                    ?: crazyEightsRankLabel(requireNotNull(card.rank))
                val printedSuit = requireNotNull(card.suit)
                val hintText = crazyEightsHintText(state, CrazyEightsAction.Play(card.id))
                assertEquals(
                    CrazyEightsStringSpec(
                        template = R.string.crazyeights_hint_card,
                        argumentResourceIds = listOf(expectedFace, crazyEightsSuitLabel(printedSuit)),
                    ),
                    hintText,
                )
            }
        }

        val comet = deck.first { it.action == ActionCard.COMET && it.suit == Suit.DIAMONDS }
        val mirror = deck.first { it.action == ActionCard.MIRROR && it.suit == Suit.CLUBS }
        val toll = deck.first { it.action == ActionCard.TOLL && it.suit == Suit.HEARTS }
        val prismHearts = deck.first { it.action == ActionCard.PRISM && it.suit == Suit.HEARTS }
        val prismSpades = deck.first { it.action == ActionCard.PRISM && it.suit == Suit.SPADES }
        val eightClubs = deck.first { it.rank == 8 && it.suit == Suit.CLUBS }
        val eightDiamonds = deck.first { it.rank == 8 && it.suit == Suit.DIAMONDS }
        val unsuitedPrism = CrazyEightsCard(id = 999, suit = null, action = ActionCard.PRISM)
        val multiState = CrazyEightsState(
            match = match,
            hands = listOf(
                listOf(comet, mirror, toll, prismHearts, prismSpades, eightClubs, eightDiamonds, unsuitedPrism),
                listOf(filler[0]),
                listOf(filler[1]),
                listOf(filler[2]),
            ),
            stock = listOf(deck.first()),
            discard = listOf(deck[1]),
            activeSuit = Suit.CLUBS,
            currentPlayer = 0,
        )

        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_card,
                listOf(R.string.crazyeights_action_comet, R.string.klondike_suit_diamonds),
            ),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(comet.id)),
        )
        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_card,
                listOf(R.string.crazyeights_action_mirror, R.string.klondike_suit_clubs),
            ),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(mirror.id)),
        )
        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_card,
                listOf(R.string.crazyeights_action_toll, R.string.klondike_suit_hearts),
            ),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(toll.id)),
        )
        assertNotEquals(
            crazyEightsHintText(multiState, CrazyEightsAction.Play(prismHearts.id, Suit.CLUBS)),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(prismSpades.id, Suit.CLUBS)),
        )
        assertNotEquals(
            crazyEightsHintText(multiState, CrazyEightsAction.Play(eightClubs.id, Suit.HEARTS)),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(eightDiamonds.id, Suit.HEARTS)),
        )
        assertEquals(
            CrazyEightsStringSpec(
                R.string.crazyeights_hint_wild_unsuited,
                listOf(R.string.crazyeights_action_prism, R.string.klondike_suit_diamonds),
            ),
            crazyEightsHintText(multiState, CrazyEightsAction.Play(unsuitedPrism.id, Suit.DIAMONDS)),
        )
        assertEquals(
            CrazyEightsStringSpec(R.string.crazyeights_hint_draw),
            crazyEightsHintText(multiState, CrazyEightsAction.Draw),
        )
        assertEquals(
            CrazyEightsStringSpec(R.string.crazyeights_hint_pass),
            crazyEightsHintText(multiState.copy(stock = emptyList()), CrazyEightsAction.Draw),
        )
    }

    @Test
    fun activeSuitMarkerAndBoardPresentationUseActiveSuitWhenDifferentFromDiscardSuit() {
        val match = CrazyEightsMatch(seed = 19L, strength = Pack.MEDIUM)
        val clubsEight = CrazyEightsCard(id = 8, suit = Suit.CLUBS, rank = 8)
        val playableHeart = CrazyEightsCard(id = 7, suit = Suit.HEARTS, rank = 7)

        for (activeSuit in listOf(Suit.HEARTS, Suit.DIAMONDS, Suit.SPADES)) {
            val state = CrazyEightsState(
                match = match,
                hands = listOf(
                    listOf(playableHeart),
                    listOf(CrazyEightsCard(id = 90, suit = Suit.SPADES, rank = 4)),
                    listOf(CrazyEightsCard(id = 91, suit = Suit.SPADES, rank = 5)),
                    listOf(CrazyEightsCard(id = 92, suit = Suit.SPADES, rank = 6)),
                ),
                stock = listOf(CrazyEightsCard(id = 93, suit = Suit.SPADES, rank = 9)),
                discard = listOf(clubsEight),
                activeSuit = activeSuit,
                currentPlayer = 0,
            )

            val expectedSuitLabel = crazyEightsSuitLabel(activeSuit)
            val marker = crazyEightsActiveSuitMarker(state)
            assertEquals(activeSuit, marker.suit)
            assertNotEquals(clubsEight.suit, marker.suit)
            assertEquals(
                CrazyEightsStringSpec(R.string.crazyeights_active_suit, listOf(expectedSuitLabel)),
                marker.label,
            )
            assertEquals(R.string.crazyeights_discard_accessibility, marker.discardTemplate)
            assertEquals(expectedSuitLabel, marker.discardSuitResourceId)

            val presentation = CrazyEightsBoardInput.presentation(
                state = state,
                enabled = true,
                suggestedAction = null,
            )
            assertEquals(marker, presentation.activeSuitMarker)
            assertEquals(activeSuit, presentation.activeSuitMarker.suit)
            assertEquals(expectedSuitLabel, presentation.activeSuitMarker.discardSuitResourceId)
            assertEquals(
                CrazyEightsStringSpec(
                    R.string.klondike_card_accessibility,
                    listOf(R.string.klondike_rank_8, R.string.klondike_suit_clubs),
                ),
                presentation.discardCardLabel,
            )
        }

        val actionDiscardState = CrazyEightsState(
            match = match,
            hands = listOf(
                listOf(playableHeart),
                listOf(CrazyEightsCard(id = 90, suit = Suit.SPADES, rank = 4)),
                listOf(CrazyEightsCard(id = 91, suit = Suit.SPADES, rank = 5)),
                listOf(CrazyEightsCard(id = 92, suit = Suit.SPADES, rank = 6)),
            ),
            stock = emptyList(),
            discard = listOf(CrazyEightsCard(id = 99, suit = null, action = ActionCard.PRISM)),
            activeSuit = Suit.DIAMONDS,
            currentPlayer = 0,
        )
        val actionPresentation = CrazyEightsBoardInput.presentation(
            state = actionDiscardState,
            enabled = true,
            suggestedAction = null,
        )
        assertEquals(Suit.DIAMONDS, actionPresentation.activeSuitMarker.suit)
        assertEquals(
            CrazyEightsStringSpec(R.string.crazyeights_active_suit, listOf(R.string.klondike_suit_diamonds)),
            actionPresentation.activeSuitMarker.label,
        )
        assertEquals(
            CrazyEightsStringSpec(
                R.string.klondike_card_accessibility,
                listOf(R.string.crazyeights_action_prism, R.string.crazyeights_wild_suit),
            ),
            actionPresentation.discardCardLabel,
        )
    }

    @Test
    fun heartAndClubGlyphsAreNotASingleCircle() {
        val center = Offset(20f, 20f)
        val curves = heartCurves(center, 10f)
        assertEquals(2, curves.size)
        assertTrue(curves[0].end.y < center.y)
        assertTrue(curves[1].end.y > center.y)
        assertTrue(heartStart(center, 10f).y > center.y)
        val lobes = clubLobeCenters(center, 10f)
        assertEquals(3, lobes.distinct().size)
        assertTrue(lobes.maxOf { it.x } - lobes.minOf { it.x } > 0f)
        assertTrue(clubLobeRadius(10f) > 0f)
    }
}
