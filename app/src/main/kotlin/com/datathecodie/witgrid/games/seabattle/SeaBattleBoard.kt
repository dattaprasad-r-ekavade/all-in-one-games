package com.datathecodie.witgrid.games.seabattle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.board.MIN_BOARD_CELL_SIZE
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
    val enlarged = LocalBoardViewportMode.current.enlarged
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val hintedCell = (suggestedAction as? SeaBattleAction.Fire)?.cell
    val canPlaceFleet = enabled && state.humanFleet == null
    val placeFleet = remember(state, enabled) {
        if (enabled) SeaBattleBoardInput.placeFleetAction(state) else null
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val boardSize = SeaBattleState.BOARD_SIZE
        val enlargedWidth = MIN_BOARD_CELL_SIZE * boardSize + (boardSize - 1).dp
        val fleetModifier = if (enlarged && maxWidth < enlargedWidth) {
            Modifier.horizontalScroll(rememberScrollState()).width(enlargedWidth)
        } else {
            Modifier.fillMaxWidth()
        }
        Column(
            modifier = fleetModifier.verticalScroll(rememberScrollState()),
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
}

@Composable
private fun SeaBattleGrid(
    state: SeaBattleState,
    side: SeaBattleBoardSide,
    hintedCell: Int?,
    colors: WitgridColors,
    hapticsEnabled: Boolean,
    enabled: Boolean,
    onCellTap: (Cell) -> Unit,
) {
    val haptics = rememberBoardHaptics(hapticsEnabled && enabled)
    Column(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        repeat(SeaBattleState.BOARD_SIZE) { row ->
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                repeat(SeaBattleState.BOARD_SIZE) { column ->
                    val cell = Cell(row * SeaBattleState.BOARD_SIZE + column)
                    val mark = SeaBattleBoardInput.mark(state, side, cell.index)
                    val markDescription = when (mark) {
                        SeaBattleCellMark.WATER -> stringResource(R.string.seabattle_mark_water)
                        SeaBattleCellMark.SHIP -> stringResource(R.string.seabattle_mark_ship)
                        SeaBattleCellMark.HIT -> stringResource(R.string.seabattle_mark_hit)
                        SeaBattleCellMark.MISS -> stringResource(R.string.seabattle_mark_miss)
                    }
                    val description = stringResource(
                        R.string.seabattle_cell_accessibility_label,
                        row + 1,
                        column + 1,
                        markDescription,
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .semantics { contentDescription = description }
                            .then(
                                if (seaBattleCellIsInteractive(side, enabled)) {
                                    Modifier.clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Button,
                                    ) {
                                        haptics.mark()
                                        onCellTap(cell)
                                        }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawSeaBattleCell(
                                bounds = Rect(0f, 0f, size.width, size.height),
                                mark = mark,
                                hinted = cell.index == hintedCell,
                                colors = colors,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun seaBattleCellIsInteractive(side: SeaBattleBoardSide, enabled: Boolean): Boolean =
    side == SeaBattleBoardSide.COMPUTER && enabled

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
