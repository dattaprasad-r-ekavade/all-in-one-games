package com.datathecodie.witgrid.ui.screens.play

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.futoshiki.FutoshikiState
import com.datathecodie.witgrid.engine.killersudoku.KillerSudokuState
import com.datathecodie.witgrid.engine.minisudoku.MiniSudokuState
import com.datathecodie.witgrid.engine.nonogram.NonogramState
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersPackBands
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersPuzzle
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersRules
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersState
import com.datathecodie.witgrid.engine.sudoku.SudokuState
import com.datathecodie.witgrid.games.AssetBankSource
import com.datathecodie.witgrid.games.GameModule
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.futoshiki.FutoshikiBoard
import com.datathecodie.witgrid.games.killersudoku.KillerSudokuBoard
import com.datathecodie.witgrid.games.minisudoku.MiniSudokuBoard
import com.datathecodie.witgrid.games.nonogram.NonogramBoard
import com.datathecodie.witgrid.games.skyscrapers.SkyscrapersBoard
import com.datathecodie.witgrid.games.sudoku.SudokuBoard
import com.datathecodie.witgrid.ui.board.BoardViewportMode
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.board.MinimumBoardGridTextSize
import com.datathecodie.witgrid.ui.board.MinimumBoardTextSize
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayLayoutMatrixTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun everyGameFitsPhoneSizesThemesAndFontScales() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bank = AssetBankSource(context.assets)
        val directory = File(context.cacheDir, "u4-play").apply { mkdirs() }
        var sample by mutableStateOf(Sample())
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, sample.fontScale)) {
                WitgridTheme(darkTheme = sample.dark) {
                    Box(Modifier.requiredSize(sample.width.dp, sample.height.dp).testTag("play-sample")) {
                        SamplePlay(sample, bank)
                    }
                }
            }
        }
        val clippedLabels = mutableListOf<String>()
        val toolLabels = listOf(R.string.button_undo, R.string.button_redo, R.string.button_restart,
            R.string.button_hint, R.string.minisudoku_mode_notes, R.string.play_erase)
            .map(context::getString)
        val countLabels = (0..9).map { context.getString(R.string.play_digit_left, it) }
        directory.listFiles()?.forEach { file -> if (file.extension == "png") file.delete() }
        val widths = listOf(360 to 780, 432 to 936)
        widths.forEach { (width, height) ->
            listOf(false, true).forEach { dark ->
                listOf(1f, 1.3f).forEach { scale ->
                    GameRegistry.games.forEach { module ->
                        composeRule.runOnIdle { sample = Sample(module.id, width, height, dark, scale) }
                        composeRule.waitForIdle()
                        val bitmap = composeRule.onNodeWithTag("play-sample").captureToImage().asAndroidBitmap()
                        assertEquals(width, bitmap.width)
                        assertEquals(height, bitmap.height)
                        val name = "${module.id}-$width-${if (dark) "dark" else "light"}-$scale.png"
                        File(directory, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        bitmap.recycle()
                        val root = composeRule.onNodeWithTag("play-sample").fetchSemanticsNode().boundsInRoot
                        val board = composeRule.onNodeWithTag("play-board").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        val tools = composeRule.onNodeWithTag("play-toolbar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        assertTrue("Board must fit width", board.left >= root.left && board.right <= root.right)
                        assertTrue("Board must fit above tools", board.bottom <= tools.top)
                        if (playBoardForcesSquare(module.id)) {
                            assertEquals("Board slot is square", board.width, board.height, 1f)
                        }
                        composeRule.onNodeWithText(context.getString(R.string.button_hint)).assertIsDisplayed()
                        if (module.id == "minisudoku") {
                            val digits = composeRule.onNodeWithTag("play-digit-pad").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                            assertTrue("Digit pad fits above tools", digits.bottom <= tools.top)
                            composeRule.onNodeWithText(context.getString(R.string.play_erase)).assertIsDisplayed()
                        }
                        if (module.id == "futoshiki") {
                            val key = composeRule.onNodeWithContentDescription(
                                context.getString(R.string.minisudoku_digit_button_accessibility, 1),
                            ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                            assertTrue("Futoshiki must reserve a full digit key height in $sample", key.height >= 48f)
                        }
                        // All labels, including every row and column clue, must fit their measured boxes.
                        composeRule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                            val results = mutableListOf<TextLayoutResult>()
                            if (node.config.contains(SemanticsActions.GetTextLayoutResult)) node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                            results.forEach { result ->
                                // Compose rounds measured text boxes to integer pixels; allow that single pixel.
                                val fits = (0 until result.lineCount).all { line ->
                                    result.getLineRight(line) - result.getLineLeft(line) <= result.size.width + 1f &&
                                        result.getLineBottom(line) <= result.size.height + 1f &&
                                        !result.isLineEllipsized(line)
                                }
                                val minimumFontSize = if (result.layoutInput.text.text in toolLabels ||
                                    result.layoutInput.text.text in countLabels
                                ) {
                                    MinimumBoardTextSize
                                } else {
                                    MinimumBoardGridTextSize
                                }
                                assertTrue(
                                    "$sample: ${result.layoutInput.text} respects its $minimumFontSize text floor",
                                    result.layoutInput.style.fontSize >= minimumFontSize,
                                )
                                if (!fits || (result.layoutInput.text.text in toolLabels && result.lineCount != 1)) clippedLabels.add("$sample: ${result.layoutInput.text}; size=${result.size}")
                            }
                        }

                    }
                }
            }
        }
        val expectedShots = widths.size * 2 * 2 * GameRegistry.games.size
        assertEquals(expectedShots, directory.listFiles()?.count { it.extension == "png" })
        assertTrue("Clipped labels: $clippedLabels", clippedLabels.isEmpty())
    }

    @Test
    fun howToPlayAndRestartActionsWork() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var restarts = 0
        composeRule.setContent {
            WitgridTheme {
                PlayScreenLayout(LevelRef("crowns", "test", Pack.EASY, levelNumber = 613), 123_000,
                    true, true, false, null, null, false, board = {}, gameControls = {},
                    onUndo = {}, onRedo = {}, onRequestHint = {}, onBack = {},
                    onRestart = { restarts++ }, hintCredits = "3")
            }
        }
        composeRule.onNodeWithText("Level 613").assertIsDisplayed()
        composeRule.onNodeWithText("Easy", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("2:03").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.play_rules)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.htp_crowns_goal)).assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().uiAutomation.performGlobalAction(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(context.getString(R.string.button_restart)).performClick()
        composeRule.onAllNodes(hasText(context.getString(R.string.button_restart))).fetchSemanticsNodes().last().let {
            composeRule.runOnIdle { it.config[SemanticsActions.OnClick].action?.invoke() }
        }
        composeRule.runOnIdle { assertEquals(1, restarts) }
    }

    @Test
    fun landscapeWithStatusMessageAndEnlargedNoticeDoesNotCrash() {
        composeRule.setContent {
            WitgridTheme {
                Box(Modifier.requiredSize(840.dp, 360.dp)) {
                    PlayScreenLayout(
                        levelRef = LevelRef("tactics", "test", Pack.EASY, levelNumber = 1),
                        elapsedTimeMillis = 0L,
                        canUndo = false,
                        canRedo = false,
                        saveFailed = true,
                        firstLevelTip = "Tap a piece then tap its destination.",
                        statusMessage = "White to move · Mate in 2",
                        hintOperationPending = false,
                        enlargedBoardMode = true,
                        board = { Box(Modifier.testTag("landscape-board")) },
                        gameControls = {},
                        onUndo = {},
                        onRedo = {},
                        onRequestHint = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("play-status", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("play-toolbar").assertIsDisplayed()
    }

    @Test
    fun everyGameFitsLandscapeAtShortScreenWithLargeFont() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bank = AssetBankSource(context.assets)
        val directory = File(context.cacheDir, "u10-landscape").apply { mkdirs() }
        var sample by mutableStateOf(Sample("crowns", width = 840, height = 360, fontScale = 1.3f))
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, sample.fontScale)) {
                WitgridTheme(darkTheme = sample.dark) {
                    Box(Modifier.requiredSize(sample.width.dp, sample.height.dp).testTag("play-sample")) {
                        SamplePlay(sample, bank)
                    }
                }
            }
        }
        val clippedLabels = mutableListOf<String>()
        val toolLabels = listOf(
            R.string.button_undo, R.string.button_redo, R.string.button_restart,
            R.string.button_hint, R.string.minisudoku_mode_notes, R.string.play_erase,
        ).map(context::getString)
        val countLabels = (0..9).map { context.getString(R.string.play_digit_left, it) }

        val gamesToTest = GameRegistry.games.map { it.id }
        gamesToTest.forEach { gameId ->
            listOf(false, true).forEach { dark ->
                composeRule.runOnIdle { sample = Sample(gameId, width = 840, height = 360, dark = dark, fontScale = 1.3f) }
                composeRule.waitForIdle()

                val bitmap = composeRule.onNodeWithTag("play-sample").captureToImage().asAndroidBitmap()
                assertEquals(840, bitmap.width)
                assertEquals(360, bitmap.height)
                val name = "$gameId-840x360-${if (dark) "dark" else "light"}-1.3.png"
                File(directory, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()

                val root = composeRule.onNodeWithTag("play-sample").fetchSemanticsNode().boundsInRoot
                val board = composeRule.onNodeWithTag("play-board").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val tools = composeRule.onNodeWithTag("play-toolbar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot

                assertTrue("Board must be within horizontal bounds", board.left >= root.left && board.right <= root.right)
                assertTrue("Board must fit within vertical bounds", board.top >= root.top && board.bottom <= root.bottom)
                assertTrue("Tools must be beside the board to the right", tools.left >= board.right)
                if (playBoardForcesSquare(gameId)) {
                    assertEquals("Board slot is square", board.width, board.height, 1f)
                }
                assertTrue("Board has usable height (at least 200 dp)", board.height >= 200f)

                composeRule.onNodeWithText(context.getString(R.string.button_hint)).assertIsDisplayed()

                if (gameId == "minisudoku") {
                    val digits = composeRule.onNodeWithTag("play-digit-pad").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    assertTrue("Digit pad must be beside the board to the right", digits.left >= board.right)
                    composeRule.onNodeWithText(context.getString(R.string.play_erase)).assertIsDisplayed()
                }

                if (gameId == "sudoku") {
                    val digits = composeRule.onNodeWithTag("play-digit-pad").assertIsDisplayed()
                        .fetchSemanticsNode().boundsInRoot
                    assertTrue("Sudoku keypad must be in the side column", digits.left >= board.right)
                    for (digit in 1..9) {
                        val key = composeRule.onNodeWithContentDescription(
                            context.getString(R.string.minisudoku_digit_button_accessibility, digit),
                        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        assertTrue("Sudoku key $digit must have its full touch height", key.height >= 48f)
                    }
                }

                if (gameId == "skyscrapers") {
                    composeRule.onNodeWithText(context.getString(R.string.minisudoku_clear_cell)).assertIsDisplayed()
                    composeRule.onNodeWithText(context.getString(R.string.minisudoku_mode_notes)).assertIsDisplayed()
                    composeRule.onNodeWithText(context.getString(R.string.minisudoku_mode_digits)).assertIsDisplayed()
                }

                composeRule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                    val results = mutableListOf<TextLayoutResult>()
                    if (node.config.contains(SemanticsActions.GetTextLayoutResult)) node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                    results.forEach { result ->
                        val fits = (0 until result.lineCount).all { line ->
                            result.getLineRight(line) - result.getLineLeft(line) <= result.size.width + 1f &&
                                result.getLineBottom(line) <= result.size.height + 1f &&
                                !result.isLineEllipsized(line)
                        }
                        val minimumFontSize = if (result.layoutInput.text.text in toolLabels ||
                            result.layoutInput.text.text in countLabels
                        ) {
                            MinimumBoardTextSize
                        } else {
                            MinimumBoardGridTextSize
                        }
                        assertTrue(
                            "$sample: ${result.layoutInput.text} respects its $minimumFontSize text floor",
                            result.layoutInput.style.fontSize >= minimumFontSize,
                        )
                        if (!fits || (result.layoutInput.text.text in toolLabels && result.lineCount != 1)) {
                            clippedLabels.add("$sample: ${result.layoutInput.text}; size=${result.size}")
                        }
                    }
                }
            }
        }
        assertTrue("Clipped labels in landscape: $clippedLabels", clippedLabels.isEmpty())
    }
}

private typealias SampleLayout = @Composable (@Composable () -> Unit, @Composable () -> Unit, (@Composable () -> Unit)?) -> Unit

private fun sampleContent(content: @Composable (SampleLayout) -> Unit) = content

private data class Sample(val gameId: String = "crowns", val width: Int = 360, val height: Int = 780,
    val dark: Boolean = false, val fontScale: Float = 1f)

@Composable
private fun SamplePlay(sample: Sample, bank: AssetBankSource) {
    val (ref, state, boardContent) = if (sample.gameId == "skyscrapers") {
        val puzzle = skyscrapersSampleFixture(4)
        val levelRef = LevelRef("skyscrapers", "SK-SAMPLE", Pack.EASY, levelNumber = 1)
        val skyscrapersState = SkyscrapersState.initial(puzzle)
        Triple(
            levelRef,
            skyscrapersState,
            sampleContent { layout ->
                SkyscrapersBoard(skyscrapersState, {}, {}, layout = { board, controls -> layout(board, controls, null) })
            },
        )
    } else {
        @Suppress("UNCHECKED_CAST")
        val module = requireNotNull(GameRegistry.find(sample.gameId)) as GameModule<Any, Any>
        val levelRef = LevelRef.forLevel(613, module.levelRefs(Pack.EXPERT, bank))
        val gameState = module.newState(module.loadLevel(levelRef, bank))
        Triple(
            levelRef,
            gameState,
            sampleContent { layout ->
                when (gameState) {
                    is MiniSudokuState -> MiniSudokuBoard(gameState, {}, {}, playLayout = { board, actions ->
                        layout(board, { PlaySudokuDigits(gameState, actions) }, { PlaySudokuTools(actions) })
                    })
                    is SudokuState -> SudokuBoard(gameState, {}, {}, playLayout = { board, actions ->
                        layout(board, { PlaySudokuDigits(gameState.puzzle.size, gameState.digits, actions) }, { PlaySudokuTools(actions) })
                    })
                    is KillerSudokuState -> KillerSudokuBoard(gameState, {}, {}, playLayout = { board, actions ->
                        layout(board, { PlaySudokuDigits(gameState.puzzle.size, gameState.digits, actions) }, { PlaySudokuTools(actions) })
                    })
                    is FutoshikiState -> FutoshikiBoard(gameState, {}, {}, playLayout = { board, actions ->
                        layout(board, { PlaySudokuDigits(gameState.puzzle.size, gameState.digits, actions) }, { PlaySudokuTools(actions) })
                    })
                    is NonogramState -> NonogramBoard(gameState, {}, {}, layout = { board, controls -> layout(board, controls, null) })
                    is SkyscrapersState -> SkyscrapersBoard(gameState, {}, {}, layout = { board, controls -> layout(board, controls, null) })
                    else -> layout({ module.Board(gameState, {}, {}) }, {}, null)
                }
            },
        )
    }
    val layout: SampleLayout = { board, controls, tools ->
        PlayScreenLayout(ref, 123_000, true, false, false, null, playPuzzleStatus(state), false,
            board = board, gameControls = controls, onUndo = {}, onRedo = {}, onRequestHint = {},
            onBack = {}, hintCredits = "3", modeTools = tools)
    }
    CompositionLocalProvider(LocalBoardViewportMode provides BoardViewportMode(embedded = true)) {
        boardContent(layout)
    }
}

private fun skyscrapersSampleFixture(size: Int = 4): SkyscrapersPuzzle {
    val solution = List(size * size) { index -> (index / size + index % size) % size + 1 }
    val rows = solution.chunked(size)
    val columns = List(size) { column -> rows.map { it[column] } }
    return SkyscrapersPuzzle(
        id = "SK-LAYOUT-$size",
        size = size,
        topClues = columns.map(SkyscrapersRules::countVisible),
        bottomClues = columns.map { SkyscrapersRules.countVisible(it.asReversed()) },
        leftClues = rows.map(SkyscrapersRules::countVisible),
        rightClues = rows.map { SkyscrapersRules.countVisible(it.asReversed()) },
        solution = solution,
        pack = SkyscrapersPackBands.packForSize(size),
        storedGrade = "none:0",
    )
}
