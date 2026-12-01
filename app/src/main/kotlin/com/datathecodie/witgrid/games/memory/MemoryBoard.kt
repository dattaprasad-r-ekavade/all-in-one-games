package com.datathecodie.witgrid.games.memory

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryRules
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun MemoryBoard(
    state: MemoryState,
    onAction: (Flip) -> Unit,
    onUndo: () -> Unit,
    options: MemoryBoardOptions = LocalMemoryBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val hintedCells = LocalBoardHighlightCells.current.map { it.index }.toSet()
    val symbols = remember(state.puzzle) { MemoryRules.symbolsFor(state.puzzle) }
    val gap = Spacing.xs
    val visibleUnmatched = state.faceUp.indices.filter { state.faceUp[it] && !state.matched[it] }
    val onlyVisibleCell = visibleUnmatched.singleOrNull()

    Column(
        modifier = modifier.fillMaxWidth().aspectRatio(state.puzzle.width.toFloat() / state.puzzle.height),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        memoryRemainingFlips(state)?.let { remaining ->
            Text(
                text = stringResource(R.string.play_digit_left, remaining),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        repeat(state.puzzle.height) { rowIndex ->
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                repeat(state.puzzle.width) { columnIndex ->
                    val cell = rowIndex * state.puzzle.width + columnIndex
                    val isFaceUp = state.faceUp[cell]
                    val isMatched = state.matched[cell]
                    val isHinted = cell in hintedCells
                    val canFlip = !isMatched && onlyVisibleCell != cell &&
                        !MemoryRules.isWon(state) && !MemoryRules.isLost(state)
                    val cardLabel = memoryCardLabel(
                        cellIndex = cell,
                        symbol = symbols[cell],
                        isFaceUp = isFaceUp,
                        isMatched = isMatched,
                    )
                    val label = stringResource(cardLabel.stringResId, *cardLabel.args.toTypedArray())
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .semantics { contentDescription = label }
                            .clickable(enabled = canFlip) {
                                haptics.placement()
                                onAction(Flip(cell))
                            }
                            .padding(1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val edge = if (isMatched || isHinted) colors.accent else colors.cardEdge
                            drawRoundRect(
                                color = if (isFaceUp) colors.card else colors.cardEdge,
                                cornerRadius = CornerRadius(8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = edge,
                                cornerRadius = CornerRadius(8.dp.toPx()),
                                style = Stroke(width = if (isHinted) 3.dp.toPx() else 1.5.dp.toPx()),
                            )
                            if (isFaceUp) {
                                drawMemorySymbol(symbols[cell], colors.regions.map { it.color }, colors.ink)
                            } else {
                                val inset = size.minDimension * 0.25f
                                drawRoundRect(
                                    color = colors.paper.copy(alpha = 0.26f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2, size.height - inset * 2),
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMemorySymbol(
    symbol: Int,
    palette: List<Color>,
    inkColor: Color,
) {
    val color = palette[symbol % palette.size].copy(alpha = 1f)
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension * 0.22f
    val innerRadius = radius * 0.72f
    when (symbol % 6) {
        0 -> drawCircle(color, radius, center)
        1 -> drawRect(color, Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2))
        2 -> drawPath(polygon(center, radius, 3, -90f), color)
        3 -> drawPath(polygon(center, radius, 4, -45f), color)
        4 -> {
            drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 3.dp.toPx())
            drawLine(color, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 3.dp.toPx())
        }
        else -> {
            drawCircle(color, radius, center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(color, innerRadius, center)
        }
    }

    val markCount = memorySymbolMarkCount(symbol)
    val markWidth = 8.dp.toPx()
    val markHeight = 3.dp.toPx()
    val markGap = 2.dp.toPx()
    val totalMarkWidth = markCount * markWidth + (markCount - 1) * markGap
    repeat(markCount) { index ->
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(
                x = center.x - totalMarkWidth / 2f + index * (markWidth + markGap),
                y = size.height * 0.83f,
            ),
            size = Size(markWidth, markHeight),
            cornerRadius = CornerRadius(markHeight / 2f),
        )
    }
}

internal fun memorySymbolMarkCount(symbol: Int): Int {
    require(symbol in 0..17)
    return symbol / 6 + 1
}

internal fun memoryRemainingFlips(state: MemoryState): Int? =
    state.puzzle.flipLimit?.let { it + state.extraFlips - state.flipCount }

private fun polygon(
    center: Offset,
    radius: Float,
    points: Int,
    startDegrees: Float,
): Path = Path().apply {
    repeat(points) { point ->
        val angle = Math.toRadians((startDegrees + point * 360f / points).toDouble())
        val x = center.x + kotlin.math.cos(angle).toFloat() * radius
        val y = center.y + kotlin.math.sin(angle).toFloat() * radius
        if (point == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

internal data class MemoryCardLabel(
    @StringRes val stringResId: Int,
    val args: List<Int>,
)

internal fun memoryCardLabel(
    cellIndex: Int,
    symbol: Int,
    isFaceUp: Boolean,
    isMatched: Boolean,
): MemoryCardLabel = when {
    isMatched -> MemoryCardLabel(
        stringResId = R.string.memory_card_matched_accessibility_label,
        args = listOf(cellIndex + 1, symbol + 1),
    )
    isFaceUp -> MemoryCardLabel(
        stringResId = R.string.memory_card_face_up_accessibility_label,
        args = listOf(cellIndex + 1, symbol + 1),
    )
    else -> MemoryCardLabel(
        stringResId = R.string.memory_card_face_down_accessibility_label,
        args = listOf(cellIndex + 1),
    )
}
