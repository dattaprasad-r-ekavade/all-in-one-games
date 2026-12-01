package com.datathecodie.witgrid.games.sliding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.datathecodie.witgrid.R
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun SlidingBoard(
    state: SlidingState,
    onAction: (SlideTile) -> Unit,
    onUndo: () -> Unit,
    options: SlidingBoardOptions = LocalSlidingBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val textMeasurer = rememberTextMeasurer()
    val hintedCell = LocalBoardHighlightCells.current.firstOrNull()?.index
    val undoLabel = stringResource(slidingUndoLabel())
    val latestUndo = rememberUpdatedState(onUndo)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(undoLabel) {
                        haptics.undo()
                        latestUndo.value()
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val height = if (constraints.hasBoundedHeight) maxHeight.value else maxWidth.value
        val metrics = remember(state.puzzle.size, maxWidth.value, height) {
            SlidingBoardLayout.calculate(state.puzzle.size, maxWidth.value, height)
        }
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(metrics.gapDp.dp),
        ) {
            for (rowIndex in 0 until state.puzzle.size) {
                Row(horizontalArrangement = Arrangement.spacedBy(metrics.gapDp.dp)) {
                    for (columnIndex in 0 until state.puzzle.size) {
                        val cell = rowIndex * state.puzzle.size + columnIndex
                        val tile = state.tiles[cell]
                        val hinted = SlidingBoardInput.isHinted(cell, hintedCell)
                        val spoken = slidingCellAccessibility(state, cell)
                        val content = if (spoken.blank) {
                            stringResource(slidingContentLabel(spoken))
                        } else {
                            stringResource(slidingContentLabel(spoken), spoken.tile)
                        }
                        val movement = stringResource(slidingMovementLabel(spoken))
                        val description = stringResource(
                            R.string.sliding_cell_accessibility,
                            spoken.row,
                            spoken.column,
                            content,
                            movement,
                        )
                        Box(
                            modifier = Modifier
                                .size(metrics.cellSizeDp.dp)
                                .testTag("sliding-cell-$cell")
                                .semantics {
                                    contentDescription = description
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    enabled = tile != 0,
                                ) {
                                    val action = SlidingBoardInput.tapCell(state, cell)
                                    if (action != null) {
                                        haptics.placement()
                                        onAction(action)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            SlidingTileFace(
                                value = tile,
                                hinted = hinted,
                                colors = colors,
                                textMeasurer = textMeasurer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidingTileFace(
    value: Int,
    hinted: Boolean,
    colors: WitgridColors,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(2.dp),
    ) {
        val fill = if (value == 0) colors.paper else colors.card
        val outline = if (hinted) colors.accent else colors.ink.copy(alpha = 0.62f)
        drawRoundRect(
            color = fill,
            cornerRadius = CornerRadius(size.minDimension * 0.1f),
        )
        drawRoundRect(
            color = outline,
            cornerRadius = CornerRadius(size.minDimension * 0.1f),
            style = Stroke(width = if (hinted) 3.dp.toPx() else 1.5.dp.toPx()),
        )
        if (value != 0) {
    // Tile glyph size follows the available cell pixels at every system font scale.
    val fontSize = (size.minDimension / 3.4f).coerceIn(14.sp.toPx(), 38.sp.toPx())
            val layout = textMeasurer.measure(
                AnnotatedString(value.toString()),
                style = androidx.compose.ui.text.TextStyle(
                    color = colors.ink,
                    fontSize = fontSize.toSp(),
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    (size.width - layout.size.width) / 2f,
                    (size.height - layout.size.height) / 2f,
                ),
            )
        }
    }
}
