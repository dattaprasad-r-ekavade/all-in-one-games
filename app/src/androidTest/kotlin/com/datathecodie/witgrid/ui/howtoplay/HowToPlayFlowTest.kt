package com.datathecodie.witgrid.ui.howtoplay

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.datathecodie.witgrid.MainActivity
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Plan 6.6: the sheet opens by itself on the first play only, and the info button reopens it. */
@RunWith(AndroidJUnit4::class)
class HowToPlayFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = context.applicationContext as WitgridApp

    @Before
    fun startFreshAtHome() {
        runBlocking {
            app.playerDataRepository.resetHowToPlaySeen()
            app.database.levelProgressDao().getForGame(GAME_ID).forEach { progress ->
                app.database.levelProgressDao().delete(GAME_ID, progress.levelId)
            }
        }
        // The application object outlives each test's activity, so an earlier test may have left it on a game.
        InstrumentationRegistry.getInstrumentation().runOnMainSync { app.navigator.returnHome() }
    }

    @Test
    fun firstPlayShowsSheetOnceAndInfoButtonCanReopenIt() {
        val gameName = context.getString(R.string.game_crowns)
        val sheetTitle = context.getString(R.string.play_rules_title, gameName)

        openFirstLevel(gameName)
        waitForText(sheetTitle)
        composeRule.onNodeWithText(context.getString(R.string.htp_play)).performScrollTo().performClick()
        waitForNoText(sheetTitle)
        composeRule.waitUntil(WAIT_TIMEOUT_MILLIS) {
            runBlocking { GAME_ID in app.playerDataRepository.playerData.first().howToPlaySeen }
        }

        InstrumentationRegistry.getInstrumentation().runOnMainSync { app.navigator.returnHome() }
        openFirstLevel(gameName)
        composeRule.waitForIdle()
        assertTrue(
            "The How to play sheet must not open by itself a second time",
            composeRule.onAllNodesWithText(sheetTitle).fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithContentDescription(context.getString(R.string.play_rules)).performClick()
        waitForText(sheetTitle)
        composeRule.onNodeWithText(sheetTitle).assertIsDisplayed()
    }

    private fun openFirstLevel(gameName: String) {
        waitForText(gameName)
        composeRule.onNodeWithText(gameName).performScrollTo().performClick()
        val play = composeRule.onNode(hasGamePagePlayDescription(context.getString(R.string.gamepage_play)))
        composeRule.waitUntil(WAIT_TIMEOUT_MILLIS) { runCatching { play.fetchSemanticsNode() }.isSuccess }
        play.performClick()
        composeRule.waitUntil(WAIT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithTag("play-board").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** "Play" alone, or "Play, Level 1, Easy" once the selected level has a number. */
    private fun hasGamePagePlayDescription(playText: String): SemanticsMatcher =
        SemanticsMatcher("game page Play button ($playText)") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { description ->
                description == playText || description.startsWith("$playText, ")
            }
        }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForNoText(text: String) {
        composeRule.waitUntil(WAIT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    private companion object {
        const val GAME_ID = "crowns"
        const val WAIT_TIMEOUT_MILLIS = 20_000L
    }
}
