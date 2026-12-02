package com.datathecodie.witgrid.games.fourinrow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun FourInRowBoard(
    state: FourInRowState,
    enabled: Boolean,
    suggestedAction: FourInRowAction?,
    onAction: (FourInRowAction) -> Unit,
    options: FourInRowBoardOptions = LocalFourInRowBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val suggestedColumn = (suggestedAction as? FourInRowAction.Drop)?.column

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(BOARD_ASPECT_RATIO)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardCornerRadius = BOARD_CORNER_RADIUS_DP.dp.toPx()
                drawRoundRect(
                    color = colors.card,
                    cornerRadius = CornerRadius(boardCornerRadius, boardCornerRadius),
                )
                val cellWidthPx = size.width / FourInRowEngine.COLUMNS
                val cellHeightPx = size.height / FourInRowEngine.ROWS
                val radius = minOf(cellWidthPx, cellHeightPx) * HOLE_RADIUS_FRACTION
                for (topRow in 0 until FourInRowEngine.ROWS) {
                    for (column in 0 until FourInRowEngine.COLUMNS) {
                        val engineRow = FourInRowEngine.ROWS - 1 - topRow
                        val center = Offset(
                            x = (column + 0.5f) * cellWidthPx,
                            y = (topRow + 0.5f) * cellHeightPx,
                        )
                        if (column == suggestedColumn && enabled) {
                            drawCircle(
                                color = colors.accentSoft,
                                radius = minOf(cellWidthPx, cellHeightPx) * HIGHLIGHT_RADIUS_FRACTION,
                                center = center,
                            )
                        }
                        val player = state.cells[engineRow * FourInRowEngine.COLUMNS + column]
                        when (player) {
                            HUMAN_PLAYER_ID -> {
                                drawCircle(colors.accent, radius, center)
                                drawCircle(colors.paper, radius * PLAYER_MARK_FRACTION, center)
                            }
                            COMPUTER_PLAYER_ID -> {
                                drawCircle(colors.ink, radius, center)
                                drawLine(
                                    colors.paper,
                                    Offset(center.x - radius * PLAYER_MARK_FRACTION, center.y),
                                    Offset(center.x + radius * PLAYER_MARK_FRACTION, center.y),
                                    strokeWidth = radius * COMPUTER_MARK_WIDTH_MULTIPLIER,
                                    cap = StrokeCap.Round,
                                )
                            }
                            else -> {
                                drawCircle(colors.paper, radius, center)
                                drawCircle(
                                    color = colors.ink,
                                    radius = radius,
                                    center = center,
                                    style = Stroke(HOLE_EDGE_WIDTH_DP.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                repeat(FourInRowEngine.COLUMNS) { column ->
                    val action = dropActionForColumn(state, column, enabled)
                    val columnAccessibility = fourInRowColumnAccessibility(state, column)
                    val youLabel = stringResource(R.string.fourinrow_owner_you)
                    val computerLabel = stringResource(R.string.fourinrow_owner_computer)
                    val emptyLabel = stringResource(R.string.fourinrow_column_empty)
                    val columnContents = columnAccessibility.players.joinToString { player ->
                        if (player == HUMAN_PLAYER_ID) youLabel else computerLabel
                    }.ifEmpty { emptyLabel }
                    val availability = if (columnAccessibility.isFull) {
                        stringResource(R.string.fourinrow_column_full)
                    } else {
                        stringResource(R.string.fourinrow_column_has_space)
                    }
                    val description = stringResource(
                        R.string.fourinrow_column_accessibility,
                        column + 1,
                        columnContents,
                        availability,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { contentDescription = description }
                            .clickable(
                                enabled = action != null,
                                role = Role.Button,
                                onClick = {
                                    haptics.placement()
                                    onAction(requireNotNull(action))
                                },
                            ),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            FourInRowLegendMark(isComputer = false)
            Text(stringResource(R.string.fourinrow_owner_you), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(16.dp))
            FourInRowLegendMark(isComputer = true)
            Text(stringResource(R.string.fourinrow_owner_computer), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun FourInRowLegendMark(isComputer: Boolean) {
    val colors = WitgridTheme.colors
    Canvas(Modifier.size(16.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2
        drawCircle(if (isComputer) colors.ink else colors.accent, radius, center)
        if (isComputer) {
            drawLine(colors.paper, Offset(center.x - radius * 0.35f, center.y), Offset(center.x + radius * 0.35f, center.y), radius * 0.2f, cap = StrokeCap.Round)
        } else {
            drawCircle(colors.paper, radius * 0.22f, center)
        }
    }
}

internal fun fourInRowColumnAccessibility(state: FourInRowState, column: Int): FourInRowColumnAccessibility {
    require(column in 0 until FourInRowEngine.COLUMNS)
    val players = (0 until FourInRowEngine.ROWS).mapNotNull { row ->
        state.cells[row * FourInRowEngine.COLUMNS + column].takeIf { it == HUMAN_PLAYER_ID || it == COMPUTER_PLAYER_ID }
    }
    return FourInRowColumnAccessibility(players, players.size == FourInRowEngine.ROWS)
}

internal data class FourInRowColumnAccessibility(val players: List<Int>, val isFull: Boolean)

private const val HUMAN_PLAYER_ID = 0
private const val COMPUTER_PLAYER_ID = 1
private const val BOARD_ASPECT_RATIO = 7f / 6f
private const val BOARD_CORNER_RADIUS_DP = 12f
private const val HOLE_RADIUS_FRACTION = 0.36f
private const val HOLE_EDGE_WIDTH_DP = 1.5f
private const val HIGHLIGHT_RADIUS_FRACTION = 0.46f
private const val PLAYER_MARK_FRACTION = 0.38f
private const val COMPUTER_MARK_WIDTH_MULTIPLIER = 0.28f
