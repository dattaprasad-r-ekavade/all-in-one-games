package com.datathecodie.witgrid.games.tictactoe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMark
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.board.MIN_BOARD_CELL_SIZE
import com.datathecodie.witgrid.ui.board.PannableBoardViewport
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun TicTacToeBoard(
    state: TicTacToeState,
    enabled: Boolean,
    suggestedAction: TicTacToePosition?,
    onAction: (TicTacToePosition) -> Unit,
    options: TicTacToeBoardOptions = LocalTicTacToeBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val highlightedCells = LocalBoardHighlightCells.current
    val viewportMode = LocalBoardViewportMode.current
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val viewConfiguration = LocalViewConfiguration.current
    val latestState = rememberUpdatedState(state)
    val latestEnabled = rememberUpdatedState(enabled)
    val latestOnAction = rememberUpdatedState(onAction)
    val gridSize = state.match.boardSize
    val solved = TicTacToeEngine.outcome(state) != MatchOutcome.ONGOING
    val waveProgress = remember { Animatable(1f) }

    LaunchedEffect(solved, options.reduceMotion) {
        if (solved && !options.reduceMotion) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(1f, animationSpec = tween(durationMillis = WAVE_DURATION_MILLIS))
        } else {
            waveProgress.snapTo(1f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (viewportMode.embedded) 0.dp else Spacing.screenMargin)
            .aspectRatio(1f),
    ) {
        val viewportSide = maxWidth
        val contentSide = if (viewportMode.enlarged) {
            maxOf(viewportSide, MIN_BOARD_CELL_SIZE * gridSize)
        } else {
            viewportSide
        }
        val panEnabled = viewportMode.enlarged && contentSide > viewportSide

        val tapModifier = Modifier.pointerInput(gridSize, panEnabled, haptics, viewConfiguration) {
            awaitEachGesture {
                val firstDown = awaitFirstDown(requireUnconsumed = false)
                if (!panEnabled) firstDown.consume()

                val boardWidth = size.width.toFloat()
                val boardHeight = size.height.toFloat()
                val startCellIndex = TicTacToeBoardInput.cellIndexAt(
                    x = firstDown.position.x,
                    y = firstDown.position.y,
                    boardWidth = boardWidth,
                    boardHeight = boardHeight,
                    gridSize = gridSize,
                )
                val initialPositions = mutableMapOf(firstDown.id to firstDown.position)
                var hasMoved = false
                var isMultiTouch = false
                var consumedByParent = false

                while (true) {
                    val event = awaitPointerEvent()
                    val activePointers = event.changes.filter { change -> change.pressed }
                    event.changes.forEach { change ->
                        val startPosition = initialPositions.getOrPut(change.id) { change.position }
                        if ((change.position - startPosition).getDistance() > viewConfiguration.touchSlop) {
                            hasMoved = true
                        }
                        if (panEnabled && change.isConsumed) {
                            consumedByParent = true
                        }
                    }
                    if (activePointers.size >= TWO_POINTER_COUNT && !hasMoved) {
                        isMultiTouch = true
                    }
                    if (!panEnabled) {
                        event.changes.forEach(PointerInputChange::consume)
                    }
                    if (activePointers.isEmpty()) {
                        val upChange = event.changes.firstOrNull { change -> change.id == firstDown.id }
                        if (!hasMoved && !isMultiTouch && !consumedByParent && startCellIndex != null && upChange != null) {
                            val endCellIndex = TicTacToeBoardInput.cellIndexAt(
                                x = upChange.position.x,
                                y = upChange.position.y,
                                boardWidth = boardWidth,
                                boardHeight = boardHeight,
                                gridSize = gridSize,
                            )
                            if (endCellIndex == startCellIndex) {
                                TicTacToeBoardInput.tapAt(
                                    state = latestState.value,
                                    x = upChange.position.x,
                                    y = upChange.position.y,
                                    boardWidth = boardWidth,
                                    boardHeight = boardHeight,
                                    enabled = latestEnabled.value,
                                )?.let { action ->
                                    haptics.placement()
                                    latestOnAction.value(action)
                                }
                            }
                        }
                        break
                    }
                }
            }
        }

        PannableBoardViewport(
            modifier = Modifier.fillMaxSize(),
            contentWidth = contentSide,
            contentHeight = contentSide,
            enabled = panEnabled,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize().then(tapModifier)) {
                    drawRect(colors.paper)
                    val cellWidth = size.width / gridSize
                    val cellHeight = size.height / gridSize
                    for (row in 0 until gridSize) {
                        for (column in 0 until gridSize) {
                            val cell = Cell(row * gridSize + column)
                            val bounds = Rect(
                                left = column * cellWidth,
                                top = row * cellHeight,
                                right = (column + 1) * cellWidth,
                                bottom = (row + 1) * cellHeight,
                            )
                            val mark = state.board[cell.index]
                            if (suggestedAction?.let { it.row * gridSize + it.column } == cell.index) {
                                drawRect(
                                    color = colors.accent,
                                    topLeft = bounds.topLeft + Offset(3.dp.toPx(), 3.dp.toPx()),
                                    size = Size(bounds.width - 6.dp.toPx(), bounds.height - 6.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                            if (mark != null) {
                                val inset = minOf(bounds.width, bounds.height) * MARK_INSET_FRACTION
                                val stroke = minOf(bounds.width, bounds.height) * MARK_STROKE_FRACTION
                                when (mark) {
                                    TicTacToeMark.X -> {
                                        drawLine(
                                            colors.ink,
                                            bounds.topLeft + Offset(inset, inset),
                                            bounds.bottomRight - Offset(inset, inset),
                                            stroke,
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            colors.ink,
                                            Offset(bounds.right - inset, bounds.top + inset),
                                            Offset(bounds.left + inset, bounds.bottom - inset),
                                            stroke,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                    TicTacToeMark.O -> drawCircle(
                                        color = colors.accent,
                                        radius = minOf(bounds.width, bounds.height) * CIRCLE_RADIUS_FRACTION,
                                        center = bounds.center,
                                        style = Stroke(width = stroke),
                                    )
                                }
                            }
                            if (cell in highlightedCells) {
                                drawRect(
                                    color = colors.accent.copy(alpha = HINT_HIGHLIGHT_ALPHA),
                                    topLeft = bounds.topLeft,
                                    size = bounds.size,
                                )
                                val highlightInset = HINT_HIGHLIGHT_STROKE_DP.dp.toPx() / 2f
                                drawRect(
                                    color = colors.accent,
                                    topLeft = bounds.topLeft + Offset(highlightInset, highlightInset),
                                    size = Size(bounds.width - 2f * highlightInset, bounds.height - 2f * highlightInset),
                                    style = Stroke(width = 2f * highlightInset),
                                )
                            }
                        }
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

                Layout(
                    content = {
                        repeat(gridSize * gridSize) { index ->
                            val cell = Cell(index)
                            val baseDescription = describeCell(state, cell)
                            val description = if (cell in highlightedCells) {
                                stringResource(R.string.board_highlighted_cell_accessibility, baseDescription)
                            } else {
                                baseDescription
                            }
                            val action = if (TicTacToeBoardInput.isCellClickable(state, index, enabled)) {
                                TicTacToeBoardInput.tapCell(state, index)
                            } else {
                                null
                            }
                            val cellModifier = Modifier.semantics {
                                contentDescription = description
                                if (action != null) {
                                    role = Role.Button
                                    onClick {
                                        haptics.placement()
                                        latestOnAction.value(action)
                                        true
                                    }
                                }
                            }
                            Spacer(cellModifier)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics {
                            collectionInfo = CollectionInfo(rowCount = gridSize, columnCount = gridSize)
                        },
                ) { measurables, constraints ->
                    val boardWidth = constraints.maxWidth
                    val boardHeight = constraints.maxHeight
                    val placeables = measurables.mapIndexed { index, measurable ->
                        val row = index / gridSize
                        val column = index % gridSize
                        val left = column * boardWidth / gridSize
                        val right = (column + 1) * boardWidth / gridSize
                        val top = row * boardHeight / gridSize
                        val bottom = (row + 1) * boardHeight / gridSize
                        measurable.measure(Constraints.fixed(right - left, bottom - top))
                    }
                    layout(boardWidth, boardHeight) {
                        placeables.forEachIndexed { index, placeable ->
                            val row = index / gridSize
                            val column = index % gridSize
                            placeable.place(
                                x = column * boardWidth / gridSize,
                                y = row * boardHeight / gridSize,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun describeCell(state: TicTacToeState, cell: Cell): String {
    val mark = state.board[cell.index]
    val location = stringResource(
        R.string.board_cell_accessibility_label,
        cell.index / state.match.boardSize + 1,
        cell.index % state.match.boardSize + 1,
    )
    return if (mark == null) {
        "$location, ${stringResource(R.string.tactics_square_empty)}"
    } else {
        "$location, ${mark.name}"
    }
}

private const val MARK_INSET_FRACTION = 0.22f
private const val MARK_STROKE_FRACTION = 0.075f
private const val CIRCLE_RADIUS_FRACTION = 0.29f
private const val GRID_LINE_WIDTH_DP = 1f
private const val GRID_LINE_ALPHA = 0.45f
private const val WAVE_ALPHA = 0.18f
private const val WAVE_DURATION_MILLIS = 850
private const val WAVE_EDGE_WIDTH_DP = 4f
private const val WAVE_WIDTH_DP = 28f
private const val HINT_HIGHLIGHT_ALPHA = 0.28f
private const val HINT_HIGHLIGHT_STROKE_DP = 3f
private const val TWO_POINTER_COUNT = 2
