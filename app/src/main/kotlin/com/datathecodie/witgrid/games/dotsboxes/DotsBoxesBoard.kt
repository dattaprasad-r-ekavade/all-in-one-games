package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdge
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import com.datathecodie.witgrid.engine.dotsboxes.DrawLine
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun DotsBoxesBoard(
    state: DotsBoxesState,
    enabled: Boolean,
    suggestedAction: DrawLine?,
    onAction: (DrawLine) -> Unit,
    options: DotsBoxesBoardOptions = LocalDotsBoxesBoardOptions.current,
    modifier: Modifier = Modifier,
    computerAction: DrawLine? = null,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val latestOnAction = rememberUpdatedState(onAction)
    val availableActions = DotsBoxesEngine.legalActions(state)
    val accessibilityActions = mutableListOf<CustomAccessibilityAction>()
    for (action in availableActions) {
        val label = stringResource(R.string.dotsboxes_draw_action_label, edgeName(action))
        accessibilityActions += CustomAccessibilityAction(label) {
            if (enabled) {
                haptics.placement()
                latestOnAction.value(action)
                true
            } else {
                false
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    customActions = accessibilityActions
                }
                .pointerInput(state.drawnEdges, enabled) {
                    if (enabled) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.pressed } ?: continue
                                val action = DotsBoxesBoardInput.nearestAction(
                                    state,
                                    (change.position.x / size.width * (state.match.boxRows + 2) - 1) /
                                        state.match.boxRows,
                                    (change.position.y / size.height * (state.match.boxRows + 2) - 1) /
                                        state.match.boxRows,
                                )
                                if (action != null) {
                                    haptics.placement()
                                    latestOnAction.value(action)
                                }
                                change.consume()
                                do {
                                    val releaseEvent = awaitPointerEvent()
                                } while (releaseEvent.changes.any { it.pressed })
                            }
                        }
                    }
                },
        ) {
            val rows = state.match.boxRows
            val spacing = size.width / (rows + 2)
            val dotRadius = spacing * DOT_RADIUS_FRACTION
            val lineWidth = spacing * LINE_WIDTH_FRACTION
            val hinted = suggestedAction?.edge

            for (row in 0 until rows) {
                for (column in 0 until rows) {
                    val owner = state.boxOwners[row * rows + column]
                    if (owner != 0) {
                        val ownerColor = if (owner == 1) colors.accentSoft else colors.cardEdge
                        drawRect(
                            color = ownerColor,
                            topLeft = Offset((column + 1) * spacing + lineWidth, (row + 1) * spacing + lineWidth),
                            size = Size(spacing - lineWidth * 2, spacing - lineWidth * 2),
                        )
                    }
                }
            }

            for (row in 0..rows) {
                for (column in 0 until rows) {
                    drawEdge(
                        DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column),
                        state,
                        hinted,
                        spacing,
                        lineWidth,
                        colors.ink,
                        colors.accent,
                        computerAction?.edge,
                    )
                }
            }
            for (row in 0 until rows) {
                for (column in 0..rows) {
                    drawEdge(
                        DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column),
                        state,
                        hinted,
                        spacing,
                        lineWidth,
                        colors.ink,
                        colors.accent,
                        computerAction?.edge,
                    )
                }
            }
            for (row in 0..rows) {
                for (column in 0..rows) {
                    drawCircle(
                        color = colors.ink,
                        radius = dotRadius,
                        center = Offset((column + 1) * spacing, (row + 1) * spacing),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawEdge(
    edge: DotsBoxesEdge,
    state: DotsBoxesState,
    hinted: DotsBoxesEdge?,
    spacing: Float,
    lineWidth: Float,
    ink: Color,
    accent: Color,
    highlighted: DotsBoxesEdge?,
) {
    val start: Offset
    val end: Offset
    when (edge.orientation) {
        DotsBoxesEdgeOrientation.HORIZONTAL -> {
            start = Offset((edge.column + 1) * spacing, (edge.row + 1) * spacing)
            end = Offset((edge.column + 2) * spacing, (edge.row + 1) * spacing)
        }
        DotsBoxesEdgeOrientation.VERTICAL -> {
            start = Offset((edge.column + 1) * spacing, (edge.row + 1) * spacing)
            end = Offset((edge.column + 1) * spacing, (edge.row + 2) * spacing)
        }
    }
    val drawn = DotsBoxesEngine.isDrawn(state, edge)
    if (edge == highlighted) {
        drawLine(color = Color.White, start = start, end = end, strokeWidth = lineWidth * 2.7f, cap = StrokeCap.Round)
        drawLine(accent, start, end, lineWidth * 1.7f, cap = StrokeCap.Round)
    }
    val color = if (edge == hinted) accent else if (drawn) ink else ink.copy(alpha = EMPTY_EDGE_ALPHA)
    val width = if (edge == hinted) lineWidth * HINT_LINE_MULTIPLIER else lineWidth
    drawLine(color, start, end, width, cap = StrokeCap.Round)
}

@Composable
internal fun DotsBoxesThumbnail(state: DotsBoxesState, modifier: Modifier = Modifier) {
    val colors = WitgridTheme.colors
    Canvas(modifier = modifier.aspectRatio(1f)) {
        val rows = state.match.boxRows
        val spacing = size.minDimension / (rows + 2)
        for (row in 0..rows) {
            for (column in 0..rows) {
                drawCircle(
                    colors.ink,
                    spacing * THUMBNAIL_DOT_FRACTION,
                    Offset((column + 1) * spacing, (row + 1) * spacing),
                )
            }
        }
        for (row in 0..rows) {
            for (column in 0 until rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column)
                if (DotsBoxesEngine.isDrawn(state, edge)) {
                    drawLine(
                        colors.ink,
                        Offset((column + 1) * spacing, (row + 1) * spacing),
                        Offset((column + 2) * spacing, (row + 1) * spacing),
                        spacing * THUMBNAIL_LINE_FRACTION,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        for (row in 0 until rows) {
            for (column in 0..rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column)
                if (DotsBoxesEngine.isDrawn(state, edge)) {
                    drawLine(
                        colors.ink,
                        Offset((column + 1) * spacing, (row + 1) * spacing),
                        Offset((column + 1) * spacing, (row + 2) * spacing),
                        spacing * THUMBNAIL_LINE_FRACTION,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private const val DOT_RADIUS_FRACTION = 0.075f
private const val LINE_WIDTH_FRACTION = 0.065f
private const val HINT_LINE_MULTIPLIER = 1.8f
private const val EMPTY_EDGE_ALPHA = 0.28f
private const val THUMBNAIL_DOT_FRACTION = 0.07f
private const val THUMBNAIL_LINE_FRACTION = 0.05f
