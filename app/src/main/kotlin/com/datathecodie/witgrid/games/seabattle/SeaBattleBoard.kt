package com.datathecodie.witgrid.games.seabattle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun SeaBattleBoard(
    state: SeaBattleState,
    enabled: Boolean,
    suggestedAction: SeaBattleAction?,
    onAction: (SeaBattleAction) -> Unit,
    placeFleetLabel: String,
    humanFleetLabel: String,
    targetGridLabel: String,
    options: SeaBattleBoardOptions = LocalSeaBattleBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val hintedCell = (suggestedAction as? SeaBattleAction.Fire)?.cell
    val canPlaceFleet = enabled && state.humanFleet == null
    val placeFleet = remember(state, enabled) {
        if (enabled) SeaBattleBoardInput.placeFleetAction(state) else null
    }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (canPlaceFleet && placeFleet != null) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    haptics.placement()
                    onAction(placeFleet)
                },
            ) {
                Text(placeFleetLabel)
            }
        }

        Text(humanFleetLabel, style = MaterialTheme.typography.titleMedium)
        SeaBattleGrid(
            state = state,
            side = SeaBattleBoardSide.HUMAN,
            hintedCell = null,
            colors = colors,
            reduceMotion = options.reduceMotion,
            hapticsEnabled = options.hapticsEnabled,
            enabled = false,
            onCellTap = {},
        )

        Text(targetGridLabel, style = MaterialTheme.typography.titleMedium)
        SeaBattleGrid(
            state = state,
            side = SeaBattleBoardSide.COMPUTER,
            hintedCell = hintedCell,
            colors = colors,
            reduceMotion = options.reduceMotion,
            hapticsEnabled = options.hapticsEnabled,
            enabled = enabled && state.humanFleet != null && state.humanToMove,
            onCellTap = { cell ->
                SeaBattleBoardInput.fireAction(state, cell.index)?.let { action ->
                    onAction(action)
                }
            },
        )
    }
}

@Composable
private fun SeaBattleGrid(
    state: SeaBattleState,
    side: SeaBattleBoardSide,
    hintedCell: Int?,
    colors: WitgridColors,
    reduceMotion: Boolean,
    hapticsEnabled: Boolean,
    enabled: Boolean,
    onCellTap: (Cell) -> Unit,
) {
    BoardCanvas(
        gridSize = SeaBattleState.BOARD_SIZE,
        cellDescription = { cell ->
            val row = cell.index / SeaBattleState.BOARD_SIZE + 1
            val column = cell.index % SeaBattleState.BOARD_SIZE + 1
            val mark = SeaBattleBoardInput.mark(state, side, cell.index)
            val markDescription = when (mark) {
                SeaBattleCellMark.WATER -> stringResource(R.string.seabattle_mark_water)
                SeaBattleCellMark.SHIP -> stringResource(R.string.seabattle_mark_ship)
                SeaBattleCellMark.HIT -> stringResource(R.string.seabattle_mark_hit)
                SeaBattleCellMark.MISS -> stringResource(R.string.seabattle_mark_miss)
            }
            stringResource(R.string.seabattle_cell_accessibility_label, row, column, markDescription)
        },
        solved = false,
        reduceMotion = reduceMotion,
        hapticsEnabled = hapticsEnabled && enabled,
        dragPaintEnabled = false,
        drawCell = { cell, bounds ->
            drawSeaBattleCell(
                bounds = bounds,
                mark = SeaBattleBoardInput.mark(state, side, cell.index),
                hinted = cell.index == hintedCell,
                colors = colors,
            )
        },
        onCellTap = { cell -> if (enabled) onCellTap(cell) },
        onDragPaint = {},
        onLongPress = {},
        onUndo = {},
    )
}

internal fun DrawScope.drawSeaBattleCell(
    bounds: Rect,
    mark: SeaBattleCellMark,
    hinted: Boolean,
    colors: WitgridColors,
) {
    val inset = bounds.width * 0.18f
    val inner = Rect(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
    val fill = when (mark) {
        SeaBattleCellMark.WATER, SeaBattleCellMark.MISS -> colors.paper
        SeaBattleCellMark.SHIP -> colors.card
        SeaBattleCellMark.HIT -> colors.accentSoft
    }
    drawRect(fill, topLeft = bounds.topLeft, size = bounds.size)
    if (mark == SeaBattleCellMark.SHIP) {
        drawRect(colors.ink.copy(alpha = 0.62f), inner.topLeft, inner.size, style = Stroke(bounds.width * 0.045f))
    }
    if (mark == SeaBattleCellMark.HIT) {
        drawLine(colors.ink, inner.topLeft, inner.bottomRight, bounds.width * 0.07f, cap = StrokeCap.Round)
        drawLine(
            colors.ink,
            Offset(inner.right, inner.top),
            Offset(inner.left, inner.bottom),
            bounds.width * 0.07f,
            cap = StrokeCap.Round,
        )
    }
    if (mark == SeaBattleCellMark.MISS) {
        drawCircle(colors.mutedInk, bounds.width * 0.07f, bounds.center)
    }
    val outline = if (hinted) colors.accent else colors.ink.copy(alpha = 0.22f)
    val outlineWidth = if (hinted) bounds.width * 0.12f else bounds.width * 0.025f
    drawRect(outline, bounds.topLeft, bounds.size, style = Stroke(outlineWidth))
}
