package com.datathecodie.witgrid.games.tictactoe

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMark
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun TicTacToeBoard(
    state: TicTacToeState,
    enabled: Boolean,
    suggestedAction: TicTacToePosition?,
    onAction: (TicTacToePosition) -> Unit,
    options: TicTacToeBoardOptions = LocalTicTacToeBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    BoardCanvas(
        gridSize = state.match.boardSize,
        cellDescription = { cell -> describeCell(state, cell) },
        modifier = modifier.fillMaxWidth(),
        solved = TicTacToeEngine.outcome(state) != MatchOutcome.ONGOING,
        reduceMotion = options.reduceMotion,
        hapticsEnabled = options.hapticsEnabled,
        dragPaintEnabled = false,
        drawCell = { cell, bounds ->
            val mark = state.board[cell.index]
            if (suggestedAction?.let { it.row * state.match.boardSize + it.column } == cell.index) {
                drawRect(
                    color = colors.accent,
                    topLeft = bounds.topLeft + Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(
                        bounds.width - 6.dp.toPx(),
                        bounds.height - 6.dp.toPx(),
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
            }
            if (mark != null) {
                val inset = minOf(bounds.width, bounds.height) * MARK_INSET_FRACTION
                val stroke = minOf(bounds.width, bounds.height) * MARK_STROKE_FRACTION
                when (mark) {
                    TicTacToeMark.X -> {
                        drawLine(colors.ink, bounds.topLeft + Offset(inset, inset), bounds.bottomRight - Offset(inset, inset), stroke, cap = StrokeCap.Round)
                        drawLine(colors.ink, Offset(bounds.right - inset, bounds.top + inset), Offset(bounds.left + inset, bounds.bottom - inset), stroke, cap = StrokeCap.Round)
                    }
                    TicTacToeMark.O -> drawCircle(
                        color = colors.accent,
                        radius = minOf(bounds.width, bounds.height) * CIRCLE_RADIUS_FRACTION,
                        center = bounds.center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                    )
                }
            }
        },
        onCellTap = { cell ->
            if (enabled) {
                TicTacToeBoardInput.tapCell(state, cell.index)?.let { action ->
                    haptics.placement()
                    onAction(action)
                }
            }
        },
        onDragPaint = {},
        onLongPress = {},
        onUndo = {},
    )
}

@Composable
private fun describeCell(state: TicTacToeState, cell: Cell): String {
    val mark = state.board[cell.index]
    val location = stringResource(
        R.string.board_cell_accessibility_label,
        cell.index / state.match.boardSize + 1,
        cell.index % state.match.boardSize + 1,
    )
    return if (mark == null) {
        "$location, ${stringResource(R.string.tactics_square_empty)}"
    } else {
        "$location, ${mark.name}"
    }
}

private const val MARK_INSET_FRACTION = 0.22f
private const val MARK_STROKE_FRACTION = 0.075f
private const val CIRCLE_RADIUS_FRACTION = 0.29f
