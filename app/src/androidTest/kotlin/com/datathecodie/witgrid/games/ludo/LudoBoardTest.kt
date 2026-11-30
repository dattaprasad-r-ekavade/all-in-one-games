package com.datathecodie.witgrid.games.ludo

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoEngine
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.LudoState
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LudoBoardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun legalFinalTokenMoveWinsMatchThroughBoard() {
        var state = winningFixture()
        var emittedAction: LudoAction? = null
        composeRule.setContent {
            WitgridTheme {
                LudoBoard(
                    state = state,
                    enabled = true,
                    suggestedAction = null,
                    onAction = { action ->
                        emittedAction = action
                        state = LudoEngine.applyAction(state, action)
                    },
                    options = LudoBoardOptions(hapticsEnabled = false, reduceMotion = true),
                )
            }
        }

        composeRule.onNodeWithTag("ludo-token-0-3").performClick()

        composeRule.runOnIdle {
            assertEquals(LudoAction.MoveToken(3), emittedAction)
            assertEquals(57, state.tokenProgress[0][3])
            assertEquals(0, state.winner)
            assertEquals(MatchOutcome.WIN, LudoEngine.outcome(state))
        }
    }

    private fun winningFixture() = LudoState(
        match = LudoMatch(seed = 41L, strength = Pack.EASY),
        tokenProgress = listOf(
            listOf(57, 57, 57, 51),
            List(4) { -1 },
            List(4) { -1 },
            List(4) { -1 },
        ),
        currentPlayer = 0,
        diceRollCount = 12,
        pendingRoll = 6,
        winner = null,
    )
}
