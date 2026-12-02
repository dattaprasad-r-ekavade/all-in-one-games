package com.datathecodie.witgrid.smoke

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.games.GameModule
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayGameModule
import com.datathecodie.witgrid.games.PlayRegistry
import com.datathecodie.witgrid.ui.board.BoardViewportMode
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.screens.play.PlayScreenLayout
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens every registered board from a generated level or a new match.
 * Family B is the solo catalog whose engines expose [com.datathecodie.witgrid.engine.core.PlayEngine.hintAction].
 * Family A engines expose a technique step instead, so those boards are opened without a hint line.
 */
@RunWith(AndroidJUnit4::class)
class ExpansionSmokeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun boardsOpenForEasyAndExpertAcrossWidthThemeAndFontScale() {
        val boards = gameBoards() + playBoards() + matchBoards()
        assertTrue("Registries must list games", boards.isNotEmpty())
        var frame by mutableStateOf(
            SmokeFrame(boards.first(), widthDp = SCREEN_WIDTHS.first(), dark = false, fontScale = FONT_SCALES.first()),
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, frame.fontScale)) {
                WitgridTheme(darkTheme = frame.dark) {
                    Box(Modifier.requiredSize(frame.widthDp.dp, SCREEN_HEIGHT_DP.dp).testTag("smoke-root")) {
                        SmokePlay(frame.board)
                    }
                }
            }
        }
        SCREEN_WIDTHS.forEach { widthDp ->
            listOf(false, true).forEach { dark ->
                FONT_SCALES.forEach { fontScale ->
                    boards.forEach { board ->
                        val label = "${board.label} ${widthDp}dp ${if (dark) "dark" else "light"} font $fontScale"
                        try {
                            composeRule.runOnIdle { frame = SmokeFrame(board, widthDp, dark, fontScale) }
                            composeRule.waitForIdle()
                            val bounds = composeRule.onNodeWithTag("play-board")
                                .assertIsDisplayed()
                                .fetchSemanticsNode()
                                .boundsInRoot
                            assertTrue("$label width", bounds.width > 0f)
                            assertTrue("$label height", bounds.height > 0f)
                        } catch (error: Throwable) {
                            if (error.message?.startsWith(label) == true) throw error
                            throw AssertionError(label, error)
                        }
                    }
                }
            }
        }
    }

    private fun gameBoards(): List<SmokeBoard> = GameRegistry.games.flatMap { module ->
        PACKS.map { pack ->
            val label = "${module.id} $pack open"
            @Suppress("UNCHECKED_CAST")
            val game = module as GameModule<Any, Any>
            val state = try {
                val puzzle = game.engine.generate(SplitMix64(SMOKE_SEED), pack)
                game.engine.initialState(puzzle)
            } catch (error: RuntimeException) {
                throw IllegalStateException("Could not open $label", error)
            }
            SmokeBoard(label, levelRef(module.id, pack), content = { game.Board(state, {}, {}) })
        }
    }

    private fun playBoards(): List<SmokeBoard> = PlayRegistry.games.flatMap { module ->
        PACKS.flatMap { pack ->
            val label = "${module.id} $pack"
            @Suppress("UNCHECKED_CAST")
            val play = module as PlayGameModule<Any, Any, Any>
            val setup = try {
                val puzzle = play.engine.generate(SplitMix64(SMOKE_SEED), pack)
                val initial = play.engine.initialState(puzzle)
                var state = initial
                var moves = 0
                while (moves < HINT_MOVE_LIMIT &&
                    !play.engine.isWon(puzzle, state) &&
                    !play.engine.isLost(puzzle, state)
                ) {
                    val action = play.engine.hintAction(puzzle, state) ?: break
                    state = play.engine.applyAction(state, action)
                    moves++
                }
                Triple(initial, state, moves)
            } catch (error: RuntimeException) {
                throw IllegalStateException("Could not open $label", error)
            }
            val (initial, hinted, moves) = setup
            listOf(
                SmokeBoard("$label open", levelRef(module.id, pack), content = { play.Board(initial, {}, {}) }),
                SmokeBoard("$label hints $moves", levelRef(module.id, pack), content = { play.Board(hinted, {}, {}) }),
            )
        }
    }

    private fun matchBoards(): List<SmokeBoard> = MatchRegistry.games.flatMap { module ->
        PACKS.map { pack ->
            val label = "${module.id} $pack open"
            @Suppress("UNCHECKED_CAST")
            val match = module as MatchGameModule<Any, Any, Any>
            val state = try {
                match.engine.initialState(match.engine.newMatch(SMOKE_SEED, pack))
            } catch (error: RuntimeException) {
                throw IllegalStateException("Could not open $label", error)
            }
            SmokeBoard(
                label,
                match.levelRef(pack, 1L),
                match,
                content = { match.Board(state, enabled = true, suggestedAction = null, onAction = {}) },
            )
        }
    }

    private fun levelRef(gameId: String, pack: Pack): LevelRef =
        LevelRef(gameId, "smoke", pack, levelNumber = 1L)

    @Composable
    private fun SmokePlay(board: SmokeBoard) {
        PlayScreenLayout(
            levelRef = board.levelRef,
            elapsedTimeMillis = 0L,
            canUndo = false,
            canRedo = false,
            saveFailed = false,
            introCoachLine = null,
            statusMessage = null,
            hintOperationPending = false,
            board = {
                CompositionLocalProvider(LocalBoardViewportMode provides BoardViewportMode(embedded = true)) {
                    board.content()
                }
            },
            gameControls = {},
            onUndo = {},
            onRedo = {},
            onRequestHint = {},
            onBack = {},
            matchModule = board.matchModule,
        )
    }

    private class SmokeBoard(
        val label: String,
        val levelRef: LevelRef,
        val matchModule: MatchGameModule<*, *, *>? = null,
        val content: @Composable () -> Unit,
    )

    private class SmokeFrame(
        val board: SmokeBoard,
        val widthDp: Int,
        val dark: Boolean,
        val fontScale: Float,
    )

    private companion object {
        const val SMOKE_SEED = 1L
        const val HINT_MOVE_LIMIT = 20
        const val SCREEN_HEIGHT_DP = 800
        val SCREEN_WIDTHS = listOf(320, 411)
        val FONT_SCALES = listOf(1f, 2f)
        val PACKS = listOf(Pack.EASY, Pack.EXPERT)
    }
}
