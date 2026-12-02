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
import com.datathecodie.witgrid.ui.theme.WitgridColors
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
            val lineColors = DotsBoxesLineColors(
                human = dotsBoxesHumanLineColor(colors),
                computer = dotsBoxesComputerLineColor(colors),
                neutral = colors.ink,
                hint = colors.accent,
                paper = colors.paper,
            )

            for (row in 0 until rows) {
                for (column in 0 until rows) {
                    val owner = state.boxOwners[row * rows + column]
                    if (owner != 0) {
                        val ownerColor = (if (owner == 1) lineColors.human else lineColors.computer)
                            .copy(alpha = CLAIMED_BOX_ALPHA)
                        val boxLeft = (column + 1) * spacing + lineWidth
                        val boxTop = (row + 1) * spacing + lineWidth
                        val boxSize = spacing - lineWidth * 2
                        drawRect(ownerColor, Offset(boxLeft, boxTop), Size(boxSize, boxSize))
                        // Shape patterns keep box ownership clear when the two fills look alike.
                        if (owner == 1) {
                            val markerRadius = spacing * BOX_MARKER_RADIUS_FRACTION
                            for (markerRow in 0..1) {
                                for (markerColumn in 0..1) {
                                    drawCircle(
                                        color = colors.ink,
                                        radius = markerRadius,
                                        center = Offset(
                                            boxLeft + boxSize * (0.35f + markerColumn * 0.3f),
                                            boxTop + boxSize * (0.35f + markerRow * 0.3f),
                                        ),
                                    )
                                }
                            }
                        } else {
                            val markerInset = boxSize * BOX_MARKER_INSET_FRACTION
                            drawLine(
                                color = colors.ink,
                                start = Offset(boxLeft + markerInset, boxTop + boxSize - markerInset),
                                end = Offset(boxLeft + boxSize - markerInset, boxTop + markerInset),
                                strokeWidth = lineWidth * BOX_MARKER_LINE_MULTIPLIER,
                                cap = StrokeCap.Round,
                            )
                        }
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
                        lineColors,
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
                        lineColors,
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
    lineColors: DotsBoxesLineColors,
    highlighted: DotsBoxesEdge?,
) {
    val humanLineColor = lineColors.human
    val computerLineColor = lineColors.computer
    val neutralLineColor = lineColors.neutral
    val accent = lineColors.hint
    val paperColor = lineColors.paper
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
    val owner = DotsBoxesEngine.lineOwner(state, edge)
    val lineColor = when (owner) {
        1 -> humanLineColor
        2 -> computerLineColor
        else -> neutralLineColor
    }
    if (!drawn) {
        drawLine(
            color = neutralLineColor.copy(alpha = EMPTY_TRACK_ALPHA),
            start = start,
            end = end,
            strokeWidth = lineWidth * EMPTY_TRACK_WIDTH_MULTIPLIER,
            cap = StrokeCap.Round,
        )
    }
    if (drawn || edge == hinted) {
        val color = if (edge == hinted) accent else lineColor
        val width = when {
            edge == hinted -> lineWidth * HINT_LINE_MULTIPLIER
            edge == highlighted -> lineWidth * LAST_MOVE_LINE_MULTIPLIER
            else -> lineWidth
        }
        drawLine(color = color, start = start, end = end, strokeWidth = width, cap = StrokeCap.Round)
    }
    // A steady ring on the computer's last line marks it until the player moves, without flashing.
    // It is hollow so it does not read as another grid dot.
    if (edge == highlighted) {
        val middle = Offset((start.x + end.x) / 2, (start.y + end.y) / 2)
        drawCircle(lineColor, lineWidth * LAST_MOVE_RING_MULTIPLIER, middle)
        drawCircle(paperColor, lineWidth * LAST_MOVE_RING_MULTIPLIER * LAST_MOVE_RING_HOLE_FRACTION, middle)
    }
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
private const val EMPTY_TRACK_ALPHA = 0.10f
private const val EMPTY_TRACK_WIDTH_MULTIPLIER = 1.6f
private const val CLAIMED_BOX_ALPHA = 0.25f
private const val LAST_MOVE_LINE_MULTIPLIER = 1.4f
private const val LAST_MOVE_RING_MULTIPLIER = 1.7f
private const val LAST_MOVE_RING_HOLE_FRACTION = 0.5f
private const val THUMBNAIL_DOT_FRACTION = 0.07f
private const val THUMBNAIL_LINE_FRACTION = 0.05f
private const val BOX_MARKER_RADIUS_FRACTION = 0.035f
private const val BOX_MARKER_INSET_FRACTION = 0.25f
private const val BOX_MARKER_LINE_MULTIPLIER = 1.4f

internal class DotsBoxesLineColors(
    val human: Color,
    val computer: Color,
    val neutral: Color,
    val hint: Color,
    val paper: Color,
)

/** The player's lines use the accent; the computer's use full ink, so the two differ in hue and brightness. */
internal fun dotsBoxesHumanLineColor(colors: WitgridColors): Color = colors.accent

internal fun dotsBoxesComputerLineColor(colors: WitgridColors): Color = colors.ink
