package com.datathecodie.witgrid.games.numbermerge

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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.ui.board.BoardHaptics
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.board.MinimumBoardGridTextSize
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.style.WitgridMotion
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.motionDuration
import com.datathecodie.witgrid.ui.style.sticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor
import com.datathecodie.witgrid.ui.theme.DisplayFamily
import com.datathecodie.witgrid.ui.theme.WitgridTheme

private val NumberMergePalette = listOf(
    Color(0xFFFF6B6B), Color(0xFFFF9F43), Color(0xFFFFD166), Color(0xFFB8E986),
    Color(0xFF5ED6A6), Color(0xFF4ECDC4), Color(0xFF55B8F0), Color(0xFF7088F5),
    Color(0xFF9B7EF5), Color(0xFFD47CF0), Color(0xFFF47FAE), Color(0xFFB8C0CC),
)
private val NumberMergeTileStyles = listOf(
    TextStyle(fontFamily = DisplayFamily, fontSize = 38.sp, lineHeight = 40.sp),
    TextStyle(fontFamily = DisplayFamily, fontSize = 31.sp, lineHeight = 40.sp),
    TextStyle(fontFamily = DisplayFamily, fontSize = 25.sp, lineHeight = 40.sp),
)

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
    val leftActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.LEFT))
    val rightActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.RIGHT))
    val upActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.UP))
    val downActionLabel = stringResource(numberMergeSwipeLabel(NumberMergeAction.DOWN))
    val undoActionLabel = stringResource(R.string.board_undo_action)
    var previousState by remember(state.puzzle.bankId) { mutableStateOf(state) }
    var motionPlan by remember(state.puzzle.bankId) { mutableStateOf(numberMergeMotionPlan(state, state)) }
    val slide = remember(state.puzzle.bankId) { Animatable(1f) }
    val mergeScale = remember(state.puzzle.bankId) { Animatable(1f) }
    val spawnScale = remember(state.puzzle.bankId) { Animatable(1f) }

    LaunchedEffect(state, options.reduceMotion) {
        if (state != previousState) {
            val nextPlan = numberMergeMotionPlan(previousState, state)
            previousState = state
            spawnScale.snapTo(if (nextPlan.spawnCell == null) 1f else 0f)
            slide.snapTo(0f)
            mergeScale.snapTo(1f)
            motionPlan = nextPlan
            slide.animateTo(1f, tween(durationMillis = motionDuration(WitgridMotion.STANDARD, options.reduceMotion), easing = WitgridMotion.Settle))
            if (nextPlan.merges.isNotEmpty()) {
                mergeScale.snapTo(1f)
                mergeScale.animateTo(1.18f, tween(durationMillis = motionDuration(WitgridMotion.EMPHASIS / 2, options.reduceMotion), easing = WitgridMotion.Overshoot))
                mergeScale.animateTo(1f, tween(durationMillis = motionDuration(WitgridMotion.EMPHASIS / 2, options.reduceMotion), easing = WitgridMotion.Settle))
            }
            if (nextPlan.spawnCell != null) {
                spawnScale.animateTo(1f, tween(durationMillis = motionDuration(WitgridMotion.QUICK, options.reduceMotion), easing = WitgridMotion.Overshoot))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .sticker(stickerColorsFor(colors.card), cornerRadius = 24.dp, outlineWidth = 4.dp, lipHeight = 6.dp)
            .testTag("numbermerge-board")
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(leftActionLabel) { performAccessibleSwipe(state, NumberMergeAction.LEFT, latestOnAction.value, haptics) },
                    CustomAccessibilityAction(rightActionLabel) { performAccessibleSwipe(state, NumberMergeAction.RIGHT, latestOnAction.value, haptics) },
                    CustomAccessibilityAction(upActionLabel) { performAccessibleSwipe(state, NumberMergeAction.UP, latestOnAction.value, haptics) },
                    CustomAccessibilityAction(downActionLabel) { performAccessibleSwipe(state, NumberMergeAction.DOWN, latestOnAction.value, haptics) },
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
                    onDragStart = { dragX = 0f; dragY = 0f },
                    onDragEnd = {
                        val action = NumberMergeBoardInput.actionForDelta(state, dragX, dragY, viewConfiguration.touchSlop)
                        if (action != null) {
                            haptics.placement()
                            latestOnAction.value(action)
                        }
                    },
                    onDragCancel = { dragX = 0f; dragY = 0f },
                    onDrag = { change, amount -> dragX += amount.x; dragY += amount.y; change.consume() },
                )
            }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.tiles.forEachIndexed { rowIndex, row ->
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEachIndexed { columnIndex, tile ->
                    val spoken = numberMergeCellAccessibility(rowIndex, columnIndex, tile)
                    val content = if (spoken.empty) stringResource(R.string.numbermerge_cell_empty)
                    else stringResource(R.string.numbermerge_cell_value, spoken.tile)
                    val label = stringResource(R.string.numbermerge_cell_accessibility, spoken.row, spoken.column, content)
                    val destination = rowIndex to columnIndex
                    val isMerged = motionPlan.merges.any { it.cell == destination }
                    val move = motionPlan.moves.firstOrNull { it.to == destination && it.value == tile }
                        ?: if (isMerged) motionPlan.moves.firstOrNull { it.to == destination } else null
                    val isSpawn = motionPlan.spawnCell == destination
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxSize()
                            .semantics { contentDescription = label }
                            .testTag("numbermerge-cell-$rowIndex-$columnIndex"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val cellDp = maxWidth
                        val density = LocalDensity.current
                        val offsetX = with(density) { (((move?.from?.second ?: columnIndex) - columnIndex) * (cellDp + 6.dp).toPx() * (1f - slide.value)).toDp() }
                        val offsetY = with(density) { (((move?.from?.first ?: rowIndex) - rowIndex) * (cellDp + 6.dp).toPx() * (1f - slide.value)).toDp() }
                        val scale = when {
                            isSpawn -> spawnScale.value
                            isMerged -> mergeScale.value
                            else -> 1f
                        }
                        Canvas(Modifier.fillMaxSize()) {
                            if (tile == 0) {
                                val inset = size.minDimension * 0.08f
                                drawRoundRect(
                                    color = if (colors.isDark) colors.paper.copy(alpha = 0.42f) else colors.cardEdge.copy(alpha = 0.68f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.2f),
                                )
                            }
                        }
                        if (tile > 0) {
                            val fill = numberMergeTileColor(tile)
                            val stickerColors = stickerColorsFor(fill)
                            Box(
                                modifier = Modifier.fillMaxSize().offset(x = offsetX, y = offsetY).scale(scale),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.fillMaxSize().padding(1.dp)) {
                                    drawSticker(Offset.Zero, size, size.minDimension * 0.22f, stickerColors)
                                }
                                val textColor = numberMergeTextColor(fill)
                                val count = tile.toString().length
                                FittedBoardText(
                                    text = tile.toString(),
                                    color = textColor,
                                    style = NumberMergeTileStyles[when {
                                        count >= 4 -> 2
                                        count == 3 -> 1
                                        else -> 0
                                    }],
                                    textAlign = TextAlign.Center,
                                    minimumFontSize = MinimumBoardGridTextSize,
                                    modifier = Modifier.fillMaxWidth(0.84f),
                                )
                                val repeatMarkCount = numberMergePaletteCycle(tile, NumberMergePalette.size)
                                if (repeatMarkCount > 0) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        val markWidth = 6.dp.toPx()
                                        val gap = 2.dp.toPx()
                                        val totalWidth = repeatMarkCount.coerceAtMost(5) * markWidth + (repeatMarkCount.coerceAtMost(5) - 1) * gap
                                        repeat(repeatMarkCount.coerceAtMost(5)) { mark ->
                                            drawRoundRect(textColor.copy(alpha = 0.8f), Offset((size.width - totalWidth) / 2f + mark * (markWidth + gap), size.height - 8.dp.toPx()), Size(markWidth, 3.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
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
}

internal fun numberMergePaletteCycle(tile: Int, paletteSize: Int): Int {
    require(tile > 0 && tile.countOneBits() == 1)
    require(paletteSize > 0)
    return (Integer.numberOfTrailingZeros(tile) - 1) / paletteSize
}

internal fun numberMergeTileColor(tile: Int): Color {
    require(tile > 0 && tile.countOneBits() == 1)
    val rank = Integer.numberOfTrailingZeros(tile) - 1
    return NumberMergePalette[rank % NumberMergePalette.size]
}

internal fun numberMergeTextColor(fill: Color): Color =
    if (fill.luminance() > 0.25f) Color(0xFF252238) else Color.White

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
