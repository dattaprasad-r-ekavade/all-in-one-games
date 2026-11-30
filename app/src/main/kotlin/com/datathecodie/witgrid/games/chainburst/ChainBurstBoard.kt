package com.datathecodie.witgrid.games.chainburst

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun ChainBurstBoard(
    state: ChainBurstState,
    enabled: Boolean,
    suggestedAction: Place?,
    onAction: (Place) -> Unit,
    options: ChainBurstBoardOptions = LocalChainBurstBoardOptions.current,
) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val cellLabel: @Composable (Cell) -> String = { cell ->
        stringResource(
            R.string.board_cell_accessibility_label,
            cell.index / ChainBurstRules.COLUMNS + 1,
            cell.index % ChainBurstRules.COLUMNS + 1,
        )
    }

    BoardCanvas(
        gridSize = ChainBurstRules.ROWS,
        cellDescription = cellLabel,
        solved = false,
        reduceMotion = options.reduceMotion,
        hapticsEnabled = options.hapticsEnabled,
        dragPaintEnabled = false,
        drawCell = { cell, bounds ->
            val owner = state.owners[cell.index]
            drawChainBurstCell(
                bounds = bounds,
                orbCount = state.orbs[cell.index],
                owner = owner,
                humanColor = colors.accent,
                computerColor = colors.mutedInk,
                textColor = colors.ink,
                textMeasurer = textMeasurer,
                highlighted = suggestedAction?.cell == cell.index,
            )
        },
        onCellTap = { cell ->
            val action = chainBurstActionForTap(state, cell.index, enabled)
            if (action != null) {
                haptics.placement()
                onAction(action)
            }
        },
        onDragPaint = {},
        onLongPress = {},
        onUndo = {},
    )
}

private fun DrawScope.drawChainBurstCell(
    bounds: Rect,
    orbCount: Int,
    owner: Int,
    humanColor: Color,
    computerColor: Color,
    textColor: Color,
    textMeasurer: TextMeasurer,
    highlighted: Boolean,
) {
    if (highlighted) {
        drawCircle(textColor, bounds.width * 0.45f, bounds.center, style = Stroke(bounds.width * 0.035f))
    }
    if (orbCount == 0) return
    val fill = if (owner == ChainBurstRules.HUMAN_PLAYER_ID) humanColor else computerColor
    val radius = bounds.width * if (orbCount == 1) 0.16f else 0.12f
    val positions = when (orbCount) {
        1 -> listOf(bounds.center)
        2 -> listOf(Offset(bounds.center.x - radius * 1.15f, bounds.center.y), Offset(bounds.center.x + radius * 1.15f, bounds.center.y))
        else -> listOf(
            Offset(bounds.center.x, bounds.center.y - radius),
            Offset(bounds.center.x - radius * 1.05f, bounds.center.y + radius * 0.8f),
            Offset(bounds.center.x + radius * 1.05f, bounds.center.y + radius * 0.8f),
        )
    }
    positions.forEach { center -> drawCircle(fill, radius, center) }
    val countStyle = TextStyle(color = textColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    drawText(textMeasurer.measure(orbCount.toString(), countStyle), topLeft = Offset(bounds.left + 2f, bounds.top + 2f))
}
