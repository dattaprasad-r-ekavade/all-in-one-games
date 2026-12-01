package com.datathecodie.witgrid.games.wordsearch

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchRules
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.ui.board.AccessibilityCells
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.board.MIN_BOARD_CELL_SIZE
import com.datathecodie.witgrid.ui.board.PannableBoardViewport
import com.datathecodie.witgrid.ui.board.boardGestureInput
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun WordSearchBoard(
    state: WordSearchState,
    onAction: (Select) -> Unit,
    onUndo: () -> Unit,
    options: WordSearchBoardOptions = LocalWordSearchBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val viewportMode = LocalBoardViewportMode.current
    val horizontalPadding = if (viewportMode.embedded) 0.dp else Spacing.screenMargin
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = horizontalPadding)) {
        // A square host keeps one scrolling word row so the grid can use the rest.
        // A taller host keeps a full-width square and wraps the list underneath.
        val wordBandSeparate = maxHeight > maxWidth + Spacing.minTouchTarget
        if (wordBandSeparate) {
            Column(Modifier.fillMaxSize()) {
                WordSearchGrid(
                    state = state,
                    onAction = onAction,
                    onUndo = onUndo,
                    options = options,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                )
                WordList(
                    state = state,
                    colors = colors,
                    wrap = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = Spacing.sm, bottom = Spacing.sm),
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                WordSearchGrid(
                    state = state,
                    onAction = onAction,
                    onUndo = onUndo,
                    options = options,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                WordList(
                    state = state,
                    colors = colors,
                    wrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = Spacing.xs, bottom = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun WordSearchGrid(
    state: WordSearchState,
    onAction: (Select) -> Unit,
    onUndo: () -> Unit,
    options: WordSearchBoardOptions,
    modifier: Modifier,
) {
    val puzzle = state.puzzle
    val gridSize = puzzle.width
    require(puzzle.height == gridSize) { "Word Search board draws square grids" }
    val colors = WitgridTheme.colors
    val highlightedCells = LocalBoardHighlightCells.current
    val viewportMode = LocalBoardViewportMode.current
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val textMeasurer = rememberTextMeasurer()
    val foundCells = remember(state) { WordSearchBoardInput.foundCellIndices(state) }
    val foundLines = remember(state) { WordSearchBoardInput.foundLines(state) }
    var anchor by remember(state.puzzle.bankId, state.foundWords) { mutableStateOf<Int?>(null) }
    var previewCells by remember { mutableStateOf<List<Int>>(emptyList()) }
    val latestOnAction = rememberUpdatedState(onAction)
    val latestOnUndo = rememberUpdatedState(onUndo)
    val solved = WordSearchRules.isWon(puzzle, state)
    val waveProgress = remember { Animatable(1f) }

    LaunchedEffect(solved, options.reduceMotion) {
        if (solved && !options.reduceMotion) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(1f, animationSpec = tween(durationMillis = WAVE_DURATION_MILLIS))
        } else {
            waveProgress.snapTo(1f)
        }
    }

    val cellDescription: @Composable (Cell) -> String = { cell ->
        val label = wordSearchCellLabel(WordSearchBoardInput.cellSpeech(state, cell.index))
        val description = stringResource(label.stringResId, label.letter, label.row, label.column)
        if (cell in highlightedCells) {
            stringResource(R.string.board_highlighted_cell_accessibility, description)
        } else {
            description
        }
    }
    val latestCellDescription = rememberUpdatedState(cellDescription)
    val clearActionLabel = stringResource(R.string.board_cell_clear_action)
    val undoActionLabel = stringResource(R.string.board_undo_action)

    fun commit(start: Int, end: Int) {
        anchor = null
        if (solved) return
        val action = WordSearchBoardInput.selection(state, start, end)
        if (action != null) {
            haptics.placement()
            latestOnAction.value(action)
        } else {
            haptics.clear()
        }
    }

    BoxWithConstraints(modifier) {
        val contentWidth = if (viewportMode.enlarged) maxOf(maxWidth, MIN_BOARD_CELL_SIZE * gridSize) else maxWidth
        val contentHeight = if (viewportMode.enlarged) maxOf(maxHeight, MIN_BOARD_CELL_SIZE * gridSize) else maxHeight
        val panEnabled = viewportMode.enlarged && (contentWidth > maxWidth || contentHeight > maxHeight)
        PannableBoardViewport(
            modifier = Modifier.fillMaxSize(),
            contentWidth = contentWidth,
            contentHeight = contentHeight,
            enabled = panEnabled,
        ) {
            Box(Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier.fillMaxSize().boardGestureInput(
                        gridSize = gridSize,
                        haptics = haptics,
                        dragPaintEnabled = !panEnabled,
                        panEnabled = panEnabled,
                        onCellTap = { cell ->
                            if (!solved) {
                                val start = anchor
                                if (start == null) anchor = cell.index else commit(start, cell.index)
                            }
                        },
                        onDragPaint = { path ->
                            previewCells = emptyList()
                            if (path.isNotEmpty()) commit(path.first().index, path.last().index)
                        },
                        onDragPreview = { path ->
                            // An empty path is the gesture reset after a tap. Keep the first-cell anchor.
                            if (path.isNotEmpty()) {
                                anchor = null
                                previewCells = if (path.size < 2) {
                                    emptyList()
                                } else {
                                    WordSearchBoardInput.snappedCells(
                                        puzzle,
                                        path.first().index,
                                        path.last().index,
                                    )
                                }
                            } else {
                                previewCells = emptyList()
                            }
                        },
                        onLongPress = { anchor = null },
                        onUndo = { latestOnUndo.value() },
                    ),
                ) {
                    drawRect(colors.paper)
                    val cellWidth = size.width / gridSize
                    val cellHeight = size.height / gridSize
                    for (index in 0 until gridSize * gridSize) {
                        val column = index % gridSize
                        val row = index / gridSize
                        val bounds = Rect(
                            left = column * cellWidth,
                            top = row * cellHeight,
                            right = (column + 1) * cellWidth,
                            bottom = (row + 1) * cellHeight,
                        )
                        val letter = puzzle.rows[row][column].toString()
                        val layout = textMeasurer.measure(
                            AnnotatedString(letter),
                            style = NumberStyles.cell.copy(color = colors.ink),
                        )
                        val letterScale = minOf(
                            1f,
                            bounds.width * LETTER_FRACTION / layout.size.width.coerceAtLeast(1),
                            bounds.height * LETTER_FRACTION / layout.size.height.coerceAtLeast(1),
                        )
                        scale(letterScale, pivot = bounds.center) {
                            drawText(
                                layout,
                                topLeft = Offset(
                                    bounds.center.x - layout.size.width / 2f,
                                    bounds.center.y - layout.size.height / 2f,
                                ),
                            )
                        }
                        if (index in foundCells) {
                            val underlineY = bounds.bottom - bounds.height * 0.16f
                            drawLine(
                                colors.ink,
                                Offset(bounds.left + bounds.width * 0.22f, underlineY),
                                Offset(bounds.right - bounds.width * 0.22f, underlineY),
                                strokeWidth = bounds.height * 0.06f,
                                cap = StrokeCap.Round,
                            )
                        }
                        if (Cell(index) in highlightedCells) {
                            drawRect(
                                color = colors.accent.copy(alpha = HINT_HIGHLIGHT_ALPHA),
                                topLeft = bounds.topLeft,
                                size = bounds.size,
                            )
                            val inset = HINT_HIGHLIGHT_STROKE_DP.dp.toPx() / 2f
                            drawRect(
                                color = colors.accent,
                                topLeft = bounds.topLeft + Offset(inset, inset),
                                size = Size(bounds.width - 2f * inset, bounds.height - 2f * inset),
                                style = Stroke(width = 2f * inset),
                            )
                        }
                        if (index == anchor) {
                            val inset = minOf(bounds.width, bounds.height) * 0.12f
                            drawRect(
                                color = colors.ink,
                                topLeft = bounds.topLeft + Offset(inset, inset),
                                size = Size(bounds.width - 2f * inset, bounds.height - 2f * inset),
                                style = Stroke(width = bounds.height * 0.06f),
                            )
                        }
                    }

                    foundLines.forEach { line ->
                        drawWordLine(line, gridSize, cellWidth, cellHeight, colors, found = true)
                    }
                    if (previewCells.size >= 2) {
                        drawWordLine(previewCells, gridSize, cellWidth, cellHeight, colors, found = false)
                    }

                    val lineWidth = GRID_LINE_WIDTH_DP.dp.toPx()
                    val lineColor = colors.ink.copy(alpha = GRID_LINE_ALPHA)
                    for (line in 0..gridSize) {
                        val x = line * cellWidth
                        val y = line * cellHeight
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), lineWidth)
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), lineWidth)
                    }

                    if (solved && !options.reduceMotion && waveProgress.value < 1f) {
                        val waveX = waveProgress.value * size.width
                        val waveWidth = WAVE_WIDTH_DP.dp.toPx()
                        drawRect(
                            color = colors.accent.copy(alpha = WAVE_ALPHA),
                            topLeft = Offset((waveX - waveWidth / 2f).coerceAtLeast(0f), 0f),
                            size = Size(width = waveWidth, height = size.height),
                        )
                        drawLine(
                            color = colors.accent,
                            start = Offset(waveX, 0f),
                            end = Offset(waveX, size.height),
                            strokeWidth = WAVE_EDGE_WIDTH_DP.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                AccessibilityCells(
                    gridSize = gridSize,
                    cellDescription = latestCellDescription,
                    onCellTap = rememberUpdatedState { cell: Cell ->
                        if (!solved) {
                            val start = anchor
                            if (start == null) anchor = cell.index else commit(start, cell.index)
                        }
                    },
                    onLongPress = rememberUpdatedState { _: Cell -> anchor = null },
                    onUndo = latestOnUndo,
                    haptics = haptics,
                    clearActionLabel = clearActionLabel,
                    undoActionLabel = undoActionLabel,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun DrawScope.drawWordLine(
    cells: List<Int>,
    gridSize: Int,
    cellWidth: Float,
    cellHeight: Float,
    colors: WitgridColors,
    found: Boolean,
) {
    if (cells.size < 2) return
    fun center(index: Int): Offset {
        val column = index % gridSize
        val row = index / gridSize
        return Offset((column + 0.5f) * cellWidth, (row + 0.5f) * cellHeight)
    }
    val start = center(cells.first())
    val end = center(cells.last())
    val stroke = minOf(cellWidth, cellHeight) * if (found) 0.14f else 0.08f
    drawLine(
        color = if (found) colors.accent else colors.ink,
        start = start,
        end = end,
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    // End dots mark a kept word. The in-progress line has none, so colour is not the only signal.
    if (found) {
        drawCircle(colors.ink, stroke * 0.85f, start)
        drawCircle(colors.ink, stroke * 0.85f, end)
    }
}

@Composable
private fun WordList(
    state: WordSearchState,
    colors: WitgridColors,
    wrap: Boolean,
    modifier: Modifier,
) {
    if (wrap) {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            state.puzzle.words.forEach { word ->
                WordChip(state, word, colors)
            }
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.puzzle.words.forEach { word ->
                WordChip(state, word, colors)
            }
        }
    }
}

@Composable
private fun WordChip(
    state: WordSearchState,
    word: String,
    colors: WitgridColors,
) {
    val speech = WordSearchBoardInput.wordSpeech(state, word)
    val label = wordSearchWordLabel(speech)
    val description = stringResource(label.stringResId, label.word)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = Spacing.minTouchTarget, minHeight = Spacing.minTouchTarget)
            .padding(horizontal = Spacing.xs)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = word,
            color = if (speech.found) colors.mutedInk else colors.ink,
            style = MaterialTheme.typography.titleMedium,
            textDecoration = if (speech.found) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1,
        )
    }
}

internal data class WordSearchCellLabel(
    @StringRes val stringResId: Int,
    val letter: String,
    val row: Int,
    val column: Int,
)

internal data class WordSearchWordLabel(
    @StringRes val stringResId: Int,
    val word: String,
)

internal fun wordSearchCellLabel(speech: WordSearchCellSpeech): WordSearchCellLabel = WordSearchCellLabel(
    stringResId = if (speech.found) R.string.wordsearch_cell_found else R.string.wordsearch_cell_not_found,
    letter = speech.letter.toString(),
    row = speech.row,
    column = speech.column,
)

internal fun wordSearchWordLabel(speech: WordSearchWordSpeech): WordSearchWordLabel = WordSearchWordLabel(
    stringResId = if (speech.found) R.string.wordsearch_word_found else R.string.wordsearch_word_not_found,
    word = speech.word,
)

private const val LETTER_FRACTION = 0.72f
private const val GRID_LINE_WIDTH_DP = 1f
private const val GRID_LINE_ALPHA = 0.45f
private const val WAVE_ALPHA = 0.18f
private const val WAVE_DURATION_MILLIS = 850
private const val WAVE_EDGE_WIDTH_DP = 4f
private const val WAVE_WIDTH_DP = 28f
private const val HINT_HIGHLIGHT_ALPHA = 0.28f
private const val HINT_HIGHLIGHT_STROKE_DP = 3f
