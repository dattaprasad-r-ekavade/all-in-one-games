package com.datathecodie.witgrid.games.spades

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesMatch
import com.datathecodie.witgrid.engine.spades.SpadesState
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpadesBoardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun humanHandIsVisibleDuringBiddingWithCardPlayDisabledUntilBiddingEnds() {
        var state by mutableStateOf(SpadesEngine.initialState(SpadesEngine.newMatch(19L, Pack.EASY)))
        var actionsApplied = 0
        val firstDisplayedCard = SpadesBoardInput.displayedHand(state).first()
        val firstCardLabel = cardLabel(firstDisplayedCard)

        composeRule.setContent {
            WitgridTheme {
                CompositionLocalProvider(
                    LocalSpadesBoardOptions provides SpadesBoardOptions(hapticsEnabled = false, reduceMotion = true),
                ) {
                    SpadesBoard(
                        state = state,
                        enabled = true,
                        suggestedAction = null,
                        onAction = { action ->
                            actionsApplied++
                            state = SpadesEngine.applyAction(state, action)
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("spades-score-line").assertIsDisplayed()
        composeRule.onNodeWithTag("spades-bids").assertIsDisplayed()
        composeRule.onNodeWithTag("spades-hand").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(firstCardLabel).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(firstCardLabel).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(firstCardLabel).performClick()
        composeRule.runOnIdle { assertEquals(0, actionsApplied) }

        composeRule.onNodeWithContentDescription("Bid 3 tricks").performClick()
        composeRule.runOnIdle {
            assertEquals(1, actionsApplied)
            assertEquals(3, state.bids[0])
        }
    }

    @Test
    fun compactSquarePlayRouteShowsFullHandAndBidControlsDuringBidding() {
        var state by mutableStateOf(SpadesEngine.initialState(SpadesEngine.newMatch(19L, Pack.EASY)))
        val hand = SpadesBoardInput.displayedHand(state)

        composeRule.setContent {
            WitgridTheme {
                CompositionLocalProvider(
                    LocalSpadesBoardOptions provides SpadesBoardOptions(hapticsEnabled = false, reduceMotion = true),
                ) {
                    Box(modifier = Modifier.requiredSize(328.dp)) {
                        SpadesBoard(
                            state = state,
                            enabled = true,
                            suggestedAction = null,
                            onAction = { action -> state = SpadesEngine.applyAction(state, action) },
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("spades-score-line").assertIsDisplayed()
        composeRule.onNodeWithTag("spades-bids").assertIsDisplayed()
        composeRule.onNodeWithTag("spades-hand").assertIsDisplayed()
        composeRule.onNodeWithTag("spades-trick").assertDoesNotExist()
        hand.forEach { card ->
            composeRule.onNodeWithContentDescription(cardLabel(card)).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription("Bid 3 tricks").performClick()
        composeRule.runOnIdle { assertEquals(3, state.bids[0]) }
    }

    @Test
    fun playerCanPlayFinalTrickFixtureThroughBoardToMatchWin() {
        var state by mutableStateOf(finalWinningTrickFixture())
        composeRule.setContent {
            WitgridTheme {
                CompositionLocalProvider(
                    LocalSpadesBoardOptions provides SpadesBoardOptions(hapticsEnabled = false, reduceMotion = true),
                ) {
                    SpadesBoard(
                        state = state,
                        enabled = true,
                        suggestedAction = null,
                        onAction = { action ->
                            state = SpadesEngine.applyAction(state, action)
                            while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING && state.turn != 0) {
                                val reply = SpadesEngine.legalActions(state).first()
                                state = SpadesEngine.applyAction(state, reply)
                            }
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("You 150 (0) · Opp 20 (0) · Goal 200").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("king of hearts").performClick()

        composeRule.runOnIdle {
            assertEquals(MatchOutcome.WIN, SpadesEngine.outcome(state))
            assertEquals(listOf(241, -20), state.teamScores)
        }
    }

    private fun finalWinningTrickFixture(): SpadesState = SpadesState(
        match = SpadesMatch(seed = 17L, strength = Pack.EASY),
        hands = listOf(
            listOf(Card(13, Suit.HEARTS, faceUp = true)),
            listOf(Card(2, Suit.HEARTS, faceUp = true)),
            listOf(Card(3, Suit.HEARTS, faceUp = true)),
            listOf(Card(4, Suit.HEARTS, faceUp = true)),
        ),
        bids = listOf(5, 3, 4, 1),
        tricksWon = listOf(5, 2, 4, 1),
        currentTrick = emptyList(),
        leader = 0,
        turn = 0,
        completedTricks = 12,
        teamScores = listOf(150, 20),
        teamBags = listOf(0, 0),
        handNumber = 2,
    )

    private fun cardLabel(card: Card): String {
        val rank = when (card.rank) {
            1 -> "ace"
            11 -> "jack"
            12 -> "queen"
            13 -> "king"
            else -> card.rank.toString()
        }
        val suit = when (card.suit) {
            Suit.CLUBS -> "clubs"
            Suit.DIAMONDS -> "diamonds"
            Suit.HEARTS -> "hearts"
            Suit.SPADES -> "spades"
        }
        return "$rank of $suit"
    }
}
