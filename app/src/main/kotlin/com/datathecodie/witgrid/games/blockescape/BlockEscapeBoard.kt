package com.datathecodie.witgrid.games.blockescape

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun BlockEscapeBoard(
    state: BlockEscapeState,
    onAction: (SlideBlock) -> Unit,
    onUndo: () -> Unit,
    options: BlockEscapeBoardOptions = LocalBlockEscapeBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val highlighted = LocalBoardHighlightCells.current.map { it.index }.toSet()
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val height = if (constraints.hasBoundedHeight) maxHeight.value else maxWidth.value
        val metrics = remember(state.puzzle.boardSize, maxWidth.value, height) {
            BlockEscapeBoardLayout.calculate(state.puzzle.boardSize, maxWidth.value, height)
        }
        val cellPx = with(LocalDensity.current) { metrics.cellSizeDp.dp.toPx() }
        Box(Modifier.size(metrics.boardSizeDp.dp).testTag("blockescape-board")) {
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = colors.card,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
                val cell = size.width / state.puzzle.boardSize
                for (line in 0..state.puzzle.boardSize) {
                    val position = line * cell
                    drawLine(colors.cardEdge, Offset(position, 0f), Offset(position, size.height), 1.dp.toPx())
                    drawLine(colors.cardEdge, Offset(0f, position), Offset(size.width, position), 1.dp.toPx())
                }
                val exitY = (state.puzzle.boardSize / 2 - 1) * cell
                drawLine(colors.accent, Offset(size.width, exitY + cell * 0.2f), Offset(size.width, exitY + cell * 0.8f), 4.dp.toPx())
                for (index in highlighted) {
                    if (index in 0 until state.puzzle.boardSize * state.puzzle.boardSize) {
                        val row = index / state.puzzle.boardSize
                        val column = index % state.puzzle.boardSize
                        drawRoundRect(
                            color = colors.accent.copy(alpha = 0.22f),
                            topLeft = Offset(column * cell, row * cell),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                        )
                    }
                }
            }
            state.blocks.forEach { block ->
                BlockTile(
                    block = block,
                    state = state,
                    cellSizeDp = metrics.cellSizeDp,
                    cellSizePx = cellPx,
                    highlighted = block.isKey || highlighted.any { index ->
                        BlockEscapeBoardInput.blockAt(
                            state,
                            index / state.puzzle.boardSize,
                            index % state.puzzle.boardSize,
                        )?.id == block.id
                    },
                    onAction = { action ->
                        haptics.placement()
                        onAction(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun BlockTile(
    block: BlockEscapeBlock,
    state: BlockEscapeState,
    cellSizeDp: Float,
    cellSizePx: Float,
    highlighted: Boolean,
    onAction: (SlideBlock) -> Unit,
) {
    val colors = WitgridTheme.colors
    val animatedRow = remember(block.id) { Animatable(block.row.toFloat()) }
    val animatedColumn = remember(block.id) { Animatable(block.column.toFloat()) }
    LaunchedEffect(block.row, block.column) {
        val distance = maxOf(
            abs(block.row.toFloat() - animatedRow.value),
            abs(block.column.toFloat() - animatedColumn.value),
        ).roundToInt()
        if (distance > 0) {
            val duration = 120 + 25 * distance
            val easing = Easing { fraction -> 1f - (1f - fraction) * (1f - fraction) }
            if (block.orientation == BlockOrientation.HORIZONTAL) {
                animatedColumn.animateTo(block.column.toFloat(), tween(duration, easing = easing))
            } else {
                animatedRow.animateTo(block.row.toFloat(), tween(duration, easing = easing))
            }
        }
    }
    val orientationLabel = stringResource(
        if (block.orientation == BlockOrientation.HORIZONTAL) {
            R.string.blockescape_orientation_horizontal
        } else {
            R.string.blockescape_orientation_vertical
        },
    )
    val blockLabel = stringResource(
        if (block.isKey) R.string.blockescape_key_accessibility_label else R.string.blockescape_block_accessibility_label,
        block.row + 1,
        block.column + 1,
        orientationLabel,
        block.length,
    )
    val moveLeftLabel = stringResource(R.string.blockescape_action_move_left)
    val moveRightLabel = stringResource(R.string.blockescape_action_move_right)
    val moveUpLabel = stringResource(R.string.blockescape_action_move_up)
    val moveDownLabel = stringResource(R.string.blockescape_action_move_down)
    val accessibilityMoves = remember(state, block.id) {
        BlockEscapeBoardInput.accessibilityMoves(state, block.id)
    }
    val accessibilityActions = accessibilityMoves.map { move ->
        val label = when (move.direction) {
            BlockMoveDirection.LEFT -> moveLeftLabel
            BlockMoveDirection.RIGHT -> moveRightLabel
            BlockMoveDirection.UP -> moveUpLabel
            BlockMoveDirection.DOWN -> moveDownLabel
        }
        CustomAccessibilityAction(label = label) {
            onAction(move.action)
            true
        }
    }
    val blockWidth = if (block.orientation == BlockOrientation.HORIZONTAL) {
        block.length * cellSizeDp
    } else {
        cellSizeDp
    }
    val blockHeight = if (block.orientation == BlockOrientation.VERTICAL) {
        block.length * cellSizeDp
    } else {
        cellSizeDp
    }
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (animatedColumn.value * cellSizeDp.dp.toPx()).roundToInt(),
                    y = (animatedRow.value * cellSizeDp.dp.toPx()).roundToInt(),
                )
            }
            .size(width = blockWidth.dp, height = blockHeight.dp)
            .testTag("blockescape-block-${block.id}")
            .clip(RoundedCornerShape(9.dp))
            .background(if (block.isKey) colors.accent else colors.cardEdge)
            .clickable(
                enabled = !state.escaped,
                role = Role.Button,
                onClick = {
                    BlockEscapeBoardInput.accessibilityAction(state, block.id)?.let(onAction)
                },
            )
            .pointerInput(state, block.id, cellSizePx) {
                if (state.escaped) return@pointerInput
                var delta = Offset.Zero
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragEnd = {
                        val blockDelta = if (block.orientation == BlockOrientation.HORIZONTAL) delta.x else delta.y
                        val velocity = velocityTracker.calculateVelocity()
                        val axisVelocity = if (block.orientation == BlockOrientation.HORIZONTAL) velocity.x else velocity.y
                        val action = if (abs(axisVelocity) >= QUICK_FLICK_VELOCITY_PX_PER_SECOND) {
                            BlockEscapeBoardInput.actionForSwipe(state, block.id, delta.x, delta.y)
                        } else {
                            BlockEscapeBoardInput.actionForDrag(state, block.id, delta.x, delta.y, cellSizePx)
                        }
                        if (blockDelta != 0f) action?.let(onAction)
                        delta = Offset.Zero
                    },
                    onDragCancel = { delta = Offset.Zero },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        delta += dragAmount
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                    },
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = blockLabel
                if (accessibilityActions.isNotEmpty()) {
                    customActions = accessibilityActions
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                color = if (highlighted) colors.ink else colors.mutedInk,
                topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(1.dp.toPx()),
            )
            if (block.isKey) {
                drawLine(colors.onAccent, Offset(size.width * 0.68f, size.height / 2f), Offset(size.width - 2.dp.toPx(), size.height / 2f), 2.dp.toPx())
            }
        }
    }
}

private const val QUICK_FLICK_VELOCITY_PX_PER_SECOND = 1_000f
