package com.datathecodie.witgrid.games.fourinrow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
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

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().aspectRatio(BOARD_ASPECT_RATIO),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                            HUMAN_PLAYER_ID -> drawCircle(colors.accent, radius, center)
                            COMPUTER_PLAYER_ID -> drawCircle(colors.ink, radius, center)
                            else -> {
                                drawCircle(colors.paper, radius, center)
                                drawCircle(
                                    color = colors.ink.copy(alpha = HOLE_EDGE_ALPHA),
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
                    val description = stringResource(
                        R.string.board_cell_accessibility_label,
                        1,
                        column + 1,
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
    }
}

private const val HUMAN_PLAYER_ID = 0
private const val COMPUTER_PLAYER_ID = 1
private const val BOARD_ASPECT_RATIO = 7f / 6f
private const val BOARD_CORNER_RADIUS_DP = 12f
private const val HOLE_RADIUS_FRACTION = 0.36f
private const val HOLE_EDGE_ALPHA = 0.32f
private const val HOLE_EDGE_WIDTH_DP = 1.5f
private const val HIGHLIGHT_RADIUS_FRACTION = 0.46f
