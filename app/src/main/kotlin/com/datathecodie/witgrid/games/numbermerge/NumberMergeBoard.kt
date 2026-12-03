package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.boardGlyphStyle
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.ui.board.BoardHaptics
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import androidx.compose.ui.res.stringResource

@Composable
fun NumberMergeBoard(
    state: NumberMergeState,
    onAction: (NumberMergeAction) -> Unit,
    onUndo: () -> Unit,
    options: NumberMergeBoardOptions = LocalNumberMergeBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val latestOnAction = rememberUpdatedState(onAction)
    val latestOnUndo = rememberUpdatedState(onUndo)
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val dimension = state.tiles.size
    val leftActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.LEFT))
    val rightActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.RIGHT))
    val upActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.UP))
    val downActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.DOWN))
    val undoActionLabel = stringResource(R.string.board_undo_action)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("numbermerge-board")
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(leftActionLabel) {
                        performAccessibleSwipe(state, NumberMergeAction.LEFT, latestOnAction.value, haptics)
                    },
                    CustomAccessibilityAction(rightActionLabel) {
                        performAccessibleSwipe(state, NumberMergeAction.RIGHT, latestOnAction.value, haptics)
                    },
                    CustomAccessibilityAction(upActionLabel) {
                        performAccessibleSwipe(state, NumberMergeAction.UP, latestOnAction.value, haptics)
                    },
                    CustomAccessibilityAction(downActionLabel) {
                        performAccessibleSwipe(state, NumberMergeAction.DOWN, latestOnAction.value, haptics)
                    },
                    CustomAccessibilityAction(undoActionLabel) {
                        haptics.undo()
                        latestOnUndo.value()
                        true
                    },
                )
            }
            .pointerInput(state, options.reduceMotion, haptics) {
                var dragX = 0f
                var dragY = 0f
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDragEnd = {
                        val action = NumberMergeBoardInput.actionForDelta(
                            state = state,
                            deltaX = dragX,
                            deltaY = dragY,
                            minimumDistance = viewConfiguration.touchSlop,
                        )
                        if (action != null) {
                            haptics.placement()
                            latestOnAction.value(action)
                        }
                    },
                    onDragCancel = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, amount ->
                        dragX += amount.x
                        dragY += amount.y
                        change.consume()
                    },
                )
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.tiles.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEachIndexed { columnIndex, tile ->
                    val tileColor = if (tile == 0) {
                        colors.card
                    } else {
                        colors.regions[(Integer.numberOfTrailingZeros(tile) - 1) % colors.regions.size].color
                    }
                    val spoken = numberMergeCellAccessibility(rowIndex, columnIndex, tile)
                    val content = if (spoken.empty) {
                        stringResource(R.string.numbermerge_cell_empty)
                    } else {
                        stringResource(R.string.numbermerge_cell_value, spoken.tile)
                    }
                    val label = stringResource(
                        R.string.numbermerge_cell_accessibility,
                        spoken.row,
                        spoken.column,
                        content,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(tileColor, RoundedCornerShape(10.dp))
                            .semantics { contentDescription = label }
                            .testTag("numbermerge-cell-$rowIndex-$columnIndex")
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (tile != 0) {
                            BoxWithConstraints {
                                FittedBoardText(
                                    text = tile.toString(),
                                    color = colors.ink,
                                    style = with(LocalDensity.current) {
                                        boardGlyphStyle(
                                            maxWidth, NumberStyles.cell.copy(fontWeight = FontWeight.Bold),
                                            characterCount = tile.toString().length,
                                        )
                                    },
                                    textAlign = TextAlign.Center,
                                )
                            }
                            val repeatMarkCount = numberMergePaletteCycle(tile, colors.regions.size)
                            if (repeatMarkCount > 0) {
                                Canvas(Modifier.matchParentSize()) {
                                    val markWidth = 8.dp.toPx()
                                    val markHeight = 3.dp.toPx()
                                    val gap = 2.dp.toPx()
                                    val totalWidth = repeatMarkCount * markWidth + (repeatMarkCount - 1) * gap
                                    repeat(repeatMarkCount) { mark ->
                                        val left = (size.width - totalWidth) / 2f + mark * (markWidth + gap)
                                        drawRect(
                                            color = colors.ink,
                                            topLeft = androidx.compose.ui.geometry.Offset(left, size.height - 7.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(markWidth, markHeight),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun numberMergePaletteCycle(tile: Int, paletteSize: Int): Int {
    require(tile > 0 && tile.countOneBits() == 1)
    require(paletteSize > 0)
    return (Integer.numberOfTrailingZeros(tile) - 1) / paletteSize
}

private fun performAccessibleSwipe(
    state: NumberMergeState,
    action: NumberMergeAction,
    onAction: (NumberMergeAction) -> Unit,
    haptics: BoardHaptics,
): Boolean {
    if (!NumberMergeBoardInput.canSwipe(state, action)) return false
    haptics.placement()
    onAction(action)
    return true
}
