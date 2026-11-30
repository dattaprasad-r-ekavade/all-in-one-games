package com.datathecodie.witgrid.games.mazepaint

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.Roll
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun MazePaintBoard(
    state: MazePaintState,
    onAction: (Roll) -> Unit,
    onUndo: () -> Unit,
    options: MazePaintBoardOptions = LocalMazePaintBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val puzzle = state.puzzle
    var previousBallCell by remember(puzzle.bankId) { mutableStateOf(state.ballCell) }
    val ballProgress = remember(puzzle.bankId) { Animatable(1f) }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val latestOnAction = rememberUpdatedState(onAction)
    val highlighted = LocalBoardHighlightCells.current.map { it.index }.toSet()
    val viewConfiguration = LocalViewConfiguration.current
    val colors = WitgridTheme.colors
    val undoLabel = stringResource(R.string.board_undo_action)

    LaunchedEffect(state.ballCell, options.reduceMotion) {
        if (state.ballCell == previousBallCell || options.reduceMotion) {
            ballProgress.snapTo(1f)
            previousBallCell = state.ballCell
        } else {
            ballProgress.snapTo(0f)
            ballProgress.animateTo(1f, tween(durationMillis = BALL_MOVE_MILLIS))
            previousBallCell = state.ballCell
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                collectionInfo = CollectionInfo(rowCount = puzzle.height, columnCount = puzzle.width)
                customActions = listOf(
                    CustomAccessibilityAction(undoLabel) {
                        haptics.undo()
                        onUndo()
                        true
                    },
                )
            }
            .pointerInput(state, options.hapticsEnabled, options.reduceMotion, viewConfiguration) {
                var horizontal = 0f
                var vertical = 0f
                detectDragGestures(
                    onDragStart = {
                        horizontal = 0f
                        vertical = 0f
                    },
                    onDragEnd = {
                        val direction = MazePaintBoardInput.directionForSwipe(
                            horizontal,
                            vertical,
                            viewConfiguration.touchSlop,
                        ) ?: return@detectDragGestures
                        if (MazePaintBoardInput.canRoll(puzzle, state, direction)) {
                            haptics.placement()
                            latestOnAction.value(Roll(direction))
                        }
                    },
                    onDragCancel = {
                        horizontal = 0f
                        vertical = 0f
                    },
                    onDrag = { change, amount ->
                        horizontal += amount.x
                        vertical += amount.y
                        change.consume()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val boardModifier = Modifier
            .fillMaxWidth()
            .aspectRatio(puzzle.width.toFloat() / puzzle.height.toFloat())
            .padding(8.dp)

        Box(modifier = boardModifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellWidth = size.width / puzzle.width
                val cellHeight = size.height / puzzle.height

                for (cell in 0 until puzzle.width * puzzle.height) {
                    val row = cell / puzzle.width
                    val column = cell % puzzle.width
                    val left = column * cellWidth
                    val top = row * cellHeight
                    val cellRect = Offset(left, top)
                    val cellSize = Size(cellWidth, cellHeight)
                    when {
                        cell in puzzle.wallCells -> drawRect(colors.ink, cellRect, cellSize)
                        cell in state.paintedCells -> drawRect(colors.accentSoft, cellRect, cellSize)
                        else -> drawRect(colors.card, cellRect, cellSize)
                    }
                    if (cell in highlighted) {
                        drawRect(
                            color = colors.accent,
                            topLeft = cellRect,
                            size = cellSize,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }

                for (column in 0..puzzle.width) {
                    val x = column * cellWidth
                    drawLine(colors.ink, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
                }
                for (row in 0..puzzle.height) {
                    val y = row * cellHeight
                    drawLine(colors.ink, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5.dp.toPx())
                }

                val previousColumn = previousBallCell % puzzle.width
                val previousRow = previousBallCell / puzzle.width
                val currentColumn = state.ballCell % puzzle.width
                val currentRow = state.ballCell / puzzle.width
                val ballCenter = Offset(
                    (previousColumn + (currentColumn - previousColumn) * ballProgress.value + 0.5f) * cellWidth,
                    (previousRow + (currentRow - previousRow) * ballProgress.value + 0.5f) * cellHeight,
                )
                drawCircle(
                    color = colors.accent,
                    radius = minOf(cellWidth, cellHeight) * 0.27f,
                    center = ballCenter,
                )
                drawCircle(
                    color = colors.ink,
                    radius = minOf(cellWidth, cellHeight) * 0.27f,
                    center = ballCenter,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (row in 0 until puzzle.height) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        for (column in 0 until puzzle.width) {
                            val label = stringResource(R.string.board_cell_accessibility_label, row + 1, column + 1)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .semantics {
                                        contentDescription = label
                                        role = Role.Image
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val BALL_MOVE_MILLIS = 180
