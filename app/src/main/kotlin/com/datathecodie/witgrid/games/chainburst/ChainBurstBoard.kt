package com.datathecodie.witgrid.games.chainburst

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.board.drawFittedBoardText
import com.datathecodie.witgrid.ui.theme.boardGlyphStyle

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
    val density = androidx.compose.ui.platform.LocalDensity.current
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val cellLabel: @Composable (Cell) -> String = { cell ->
        val accessibility = chainBurstCellAccessibility(state, cell.index)
        val ownerLabel = when (accessibility.owner) {
            ChainBurstCellOwner.EMPTY -> stringResource(R.string.chainburst_owner_empty)
            ChainBurstCellOwner.HUMAN -> stringResource(R.string.chainburst_owner_human)
            ChainBurstCellOwner.COMPUTER -> stringResource(R.string.chainburst_owner_computer)
        }
        stringResource(
            R.string.chainburst_cell_accessibility_label,
            cell.index / ChainBurstRules.COLUMNS + 1,
            cell.index % ChainBurstRules.COLUMNS + 1,
            ownerLabel,
            accessibility.orbCount,
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChainBurstLegendMark(isComputer = false)
            Text(stringResource(R.string.chainburst_legend_you), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(16.dp))
            ChainBurstLegendMark(isComputer = true)
            Text(stringResource(R.string.chainburst_legend_computer), style = MaterialTheme.typography.labelMedium)
        }
        BoardCanvas(
        gridSize = ChainBurstRules.ROWS,
        cellDescription = cellLabel,
        solved = false,
        reduceMotion = options.reduceMotion,
        hapticsEnabled = options.hapticsEnabled && enabled,
        dragPaintEnabled = false,
        drawCell = { cell, bounds ->
            val owner = state.owners[cell.index]
            drawChainBurstCell(
                bounds = bounds,
                orbCount = chainBurstDisplayedOrbCount(cell.index, state.orbs[cell.index]),
                owner = owner,
                humanColor = colors.accent,
                computerColor = colors.ink,
                markColor = colors.paper,
                highlightColor = colors.ink,
                countStyle = with(density) {
                    androidx.compose.ui.text.TextStyle(
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                    ).merge(boardGlyphStyle(bounds.width.toDp(), NumberStyles.boardMark, 0.55f))
                },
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
}

@Composable
private fun ChainBurstLegendMark(isComputer: Boolean) {
    val colors = WitgridTheme.colors
    Canvas(Modifier.size(16.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2
        drawCircle(if (isComputer) colors.ink else colors.accent, radius, center)
        if (isComputer) {
            drawLine(
                colors.paper,
                Offset(center.x - radius * 0.4f, center.y - radius * 0.4f),
                Offset(center.x + radius * 0.4f, center.y + radius * 0.4f),
                radius * 0.2f,
            )
        } else {
            drawCircle(colors.paper, radius * 0.22f, center)
        }
    }
}

private fun DrawScope.drawChainBurstCell(
    bounds: Rect,
    orbCount: Int,
    owner: Int,
    humanColor: Color,
    computerColor: Color,
    markColor: Color,
    highlightColor: Color,
    countStyle: TextStyle,
    textMeasurer: TextMeasurer,
    highlighted: Boolean,
) {
    if (highlighted) {
        drawCircle(highlightColor, bounds.width * 0.45f, bounds.center, style = Stroke(bounds.width * 0.035f))
    }
    if (orbCount == 0) return
    val fill = if (owner == ChainBurstRules.HUMAN_PLAYER_ID) humanColor else computerColor
    val radius = bounds.width * if (orbCount == 1) 0.16f else 0.12f
    val positions = when (orbCount) {
        1 -> listOf(bounds.center)
        2 -> listOf(Offset(bounds.center.x - radius * 1.15f, bounds.center.y), Offset(bounds.center.x + radius * 1.15f, bounds.center.y))
        3 -> listOf(
            Offset(bounds.center.x, bounds.center.y - radius),
            Offset(bounds.center.x - radius * 1.05f, bounds.center.y + radius * 0.8f),
            Offset(bounds.center.x + radius * 1.05f, bounds.center.y + radius * 0.8f),
        )
        else -> listOf(
            Offset(bounds.center.x - radius * 0.85f, bounds.center.y - radius * 0.85f),
            Offset(bounds.center.x + radius * 0.85f, bounds.center.y - radius * 0.85f),
            Offset(bounds.center.x - radius * 0.85f, bounds.center.y + radius * 0.85f),
            Offset(bounds.center.x + radius * 0.85f, bounds.center.y + radius * 0.85f),
        )
    }
    positions.forEach { center ->
        drawCircle(fill, radius, center)
        if (owner == ChainBurstRules.HUMAN_PLAYER_ID) {
            drawCircle(markColor, radius * 0.22f, center)
        } else {
            drawLine(
                markColor,
                Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
                Offset(center.x + radius * 0.3f, center.y + radius * 0.3f),
                strokeWidth = radius * 0.22f,
            )
        }
    }
    drawFittedBoardText(
        textMeasurer.measure(orbCount.toString(), countStyle),
        Rect(bounds.left + 2f, bounds.top + 2f, bounds.left + bounds.width * 0.4f, bounds.top + bounds.height * 0.4f),
        horizontalBias = 0f, verticalBias = 0f,
    )
}

internal fun chainBurstDisplayedOrbCount(cell: Int, orbCount: Int): Int =
    orbCount.coerceIn(0, ChainBurstRules.criticalMass(cell))

internal fun chainBurstCellAccessibility(
    state: ChainBurstState,
    cell: Int,
): ChainBurstCellAccessibility {
    require(cell in state.owners.indices && cell in state.orbs.indices)
    val owner = when (state.owners[cell]) {
        0 -> ChainBurstCellOwner.EMPTY
        ChainBurstRules.HUMAN_PLAYER_ID -> ChainBurstCellOwner.HUMAN
        ChainBurstRules.COMPUTER_PLAYER_ID -> ChainBurstCellOwner.COMPUTER
        else -> throw IllegalArgumentException("Invalid Chain Burst owner")
    }
    return ChainBurstCellAccessibility(owner, chainBurstDisplayedOrbCount(cell, state.orbs[cell]))
}

internal data class ChainBurstCellAccessibility(
    val owner: ChainBurstCellOwner,
    val orbCount: Int,
)

internal enum class ChainBurstCellOwner {
    EMPTY,
    HUMAN,
    COMPUTER,
}
