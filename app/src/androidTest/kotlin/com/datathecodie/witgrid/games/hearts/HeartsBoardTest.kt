package com.datathecodie.witgrid.games.hearts

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsMatch
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsState
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HeartsBoardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun playerCanPlayFixtureThroughBoardToTheEndOfTheMatch() {
        var state by mutableStateOf(finalTrickFixture())
        composeRule.setContent {
            WitgridTheme {
                CompositionLocalProvider(
                    LocalHeartsBoardOptions provides HeartsBoardOptions(hapticsEnabled = false, reduceMotion = true),
                ) {
                    HeartsBoard(
                        state = state,
                        enabled = true,
                        suggestedAction = null,
                        onAction = { action ->
                            state = HeartsEngine.applyAction(state, action)
                            while (state.phase != HeartsPhase.COMPLETE && state.turn != 0) {
                                val reply = HeartsEngine.legalActions(state).first()
                                state = HeartsEngine.applyAction(state, reply)
                            }
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("2 of clubs").performClick()

        composeRule.runOnIdle { assertEquals(HeartsPhase.COMPLETE, state.phase) }
    }

    @Test
    fun passingPhaseDisplaysThePassDirectionForTheRound() {
        var state by mutableStateOf(HeartsEngine.initialState(HeartsEngine.newMatch(21L, Pack.EASY)))
        composeRule.setContent {
            WitgridTheme {
                HeartsBoard(state = state, enabled = true, suggestedAction = null, onAction = {})
            }
        }

        composeRule.onNodeWithText("Pass 3 cards left").assertIsDisplayed()
        composeRule.runOnIdle { state = state.copy(round = 1) }
        composeRule.onNodeWithText("Pass 3 cards right").assertIsDisplayed()
        composeRule.runOnIdle { state = state.copy(round = 2) }
        composeRule.onNodeWithText("Pass 3 cards across").assertIsDisplayed()
    }

    private fun finalTrickFixture(): HeartsState {
        val match = HeartsMatch(seed = 17L, strength = Pack.EASY)
        return HeartsState(
            match = match,
            hands = listOf(
                listOf(Card(2, Suit.CLUBS, faceUp = true)),
                listOf(Card(3, Suit.CLUBS, faceUp = true)),
                listOf(Card(4, Suit.CLUBS, faceUp = true)),
                listOf(Card(5, Suit.CLUBS, faceUp = true)),
            ),
            scores = listOf(100, 0, 0, 0),
            roundStartScores = listOf(100, 0, 0, 0),
            phase = HeartsPhase.PLAYING,
            round = 0,
            turn = 0,
            passSelections = List(4) { null },
            trick = emptyList(),
            tricksPlayed = 12,
            heartsBroken = false,
        )
    }
}
