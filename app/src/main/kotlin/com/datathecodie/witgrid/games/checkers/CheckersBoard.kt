package com.datathecodie.witgrid.games.checkers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun CheckersBoard(
    state: CheckersPosition,
    enabled: Boolean,
    suggestedAction: CheckersMove?,
    onAction: (CheckersMove) -> Unit,
    modifier: Modifier = Modifier,
    options: CheckersBoardOptions = LocalCheckersBoardOptions.current,
) {
    var selectedPath by remember(state) { mutableStateOf(emptyList<Int>()) }
    val legalMoves = remember(state) { CheckersEngine.legalActions(state) }
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val selectableSquares = remember(legalMoves, state.turn, enabled) {
        if (enabled && state.turn.isHuman) legalMoves.map { it.path.first() }.toSet() else emptySet()
    }
    val reachableSquares = remember(legalMoves, selectedPath) {
        if (selectedPath.isEmpty()) emptySet() else legalMoves
            .filter { it.path.size > selectedPath.size && it.path.take(selectedPath.size) == selectedPath }
            .map { it.path[selectedPath.size] }
            .toSet()
    }

    BoardCanvas(
        gridSize = BOARD_WIDTH,
        cellDescription = { cell -> describeSquare(state, cell) },
        modifier = modifier,
        solved = false,
        reduceMotion = options.reduceMotion,
        hapticsEnabled = options.hapticsEnabled && enabled,
        dragPaintEnabled = false,
        drawCell = { cell, bounds ->
            drawCheckersSquare(
                state = state,
                square = cell.index,
                bounds = bounds,
                selectedPath = selectedPath,
                selectableSquares = selectableSquares,
                reachableSquares = reachableSquares,
                suggestedAction = suggestedAction,
                colors = colors,
            )
        },
        onCellTap = { cell ->
            if (enabled) {
                val result = CheckersBoardInput.tap(state, selectedPath, cell.index)
                when {
                    result.action != null -> {
                        haptics.placement()
                        selectedPath = emptyList()
                        onAction(result.action)
                    }
                    result.selection.isNotEmpty() -> {
                        haptics.mark()
                        selectedPath = result.selection
                    }
                    else -> selectedPath = emptyList()
                }
            }
        },
        onDragPaint = {},
        onLongPress = {},
        onUndo = {},
    )
}

@Composable
private fun describeSquare(state: CheckersPosition, cell: Cell): String {
    val description = checkersSquareDescription(state, cell.index)
    val pieceLabel = stringResource(description.pieceLabelResourceId)
    return stringResource(
        R.string.checkers_cell_accessibility_label,
        description.row,
        description.column,
        description.coordinate,
        pieceLabel,
    )
}

internal data class CheckersSquareDescription(
    val row: Int,
    val column: Int,
    val coordinate: String,
    val pieceLabelResourceId: Int,
)

internal fun checkersPieceLabelResource(piece: CheckersPiece?): Int = when (piece) {
    null -> R.string.checkers_square_empty
    CheckersPiece.HUMAN_MAN -> R.string.checkers_human_man
    CheckersPiece.HUMAN_KING -> R.string.checkers_human_king
    CheckersPiece.COMPUTER_MAN -> R.string.checkers_computer_man
    CheckersPiece.COMPUTER_KING -> R.string.checkers_computer_king
}

internal fun checkersSquareDescription(state: CheckersPosition, square: Int): CheckersSquareDescription {
    require(square in 0 until BOARD_SIZE) { "Square outside Checkers board" }
    val row = square / BOARD_WIDTH
    val column = square % BOARD_WIDTH
    return CheckersSquareDescription(
        row = row + 1,
        column = column + 1,
        coordinate = "${'a' + column}${BOARD_WIDTH - row}",
        pieceLabelResourceId = checkersPieceLabelResource(state.board[square]),
    )
}

private fun DrawScope.drawCheckersSquare(
    state: CheckersPosition,
    square: Int,
    bounds: Rect,
    selectedPath: List<Int>,
    selectableSquares: Set<Int>,
    reachableSquares: Set<Int>,
    suggestedAction: CheckersMove?,
    colors: WitgridColors,
) {
    val row = square / BOARD_WIDTH
    val column = square % BOARD_WIDTH
    val dark = (row + column) % 2 == 1
    drawRect(if (dark) colors.mutedInk.copy(alpha = DARK_SQUARE_ALPHA) else colors.card, bounds.topLeft, bounds.size)

    if (suggestedAction?.path?.contains(square) == true) {
        drawRect(colors.accentSoft, bounds.topLeft, bounds.size)
    }
    if (square in selectedPath) {
        drawRect(colors.accent.copy(alpha = SELECTED_ALPHA), bounds.topLeft, bounds.size)
    }
    if (square in reachableSquares) {
        drawCircle(colors.accent.copy(alpha = TARGET_ALPHA), bounds.width * TARGET_RADIUS, bounds.center)
    }

    val piece = CheckersBoardInput.pieceAt(state, square) ?: return
    val fill = when (checkersPieceStyle(piece)) {
        CheckersPieceStyle.HUMAN -> colors.accentSoft
        CheckersPieceStyle.COMPUTER -> colors.mutedInk
    }
    val outline = colors.ink
    val radius = bounds.width * PIECE_RADIUS
    if (selectedPath.isEmpty() && square in selectableSquares) {
        drawCircle(
            colors.accent.copy(alpha = SELECTABLE_ALPHA),
            radius + bounds.width * SELECTABLE_RING_GAP,
            bounds.center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * SELECTABLE_RING_WIDTH),
        )
    }
    drawCircle(fill, radius, bounds.center)
    drawCircle(outline, radius, bounds.center, style = androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * OUTLINE_WIDTH))
    if (checkersPieceHasKingMark(piece)) {
        drawCircle(colors.accent, radius * KING_INNER_RADIUS, bounds.center, style = androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * KING_RING_WIDTH))
        drawCircle(colors.accent, radius * KING_DOT_RADIUS, bounds.center)
    }
}

internal enum class CheckersPieceStyle { HUMAN, COMPUTER }

internal fun checkersPieceStyle(piece: CheckersPiece): CheckersPieceStyle =
    if (piece.playerId == HUMAN_PLAYER_ID) CheckersPieceStyle.HUMAN else CheckersPieceStyle.COMPUTER

internal fun checkersPieceHasKingMark(piece: CheckersPiece): Boolean = piece.isKing

private const val BOARD_WIDTH = 8
private const val BOARD_SIZE = BOARD_WIDTH * BOARD_WIDTH
private const val HUMAN_PLAYER_ID = 0
private const val DARK_SQUARE_ALPHA = 0.18f
private const val SELECTED_ALPHA = 0.28f
private const val TARGET_ALPHA = 0.72f
private const val TARGET_RADIUS = 0.13f
private const val SELECTABLE_ALPHA = 0.5f
private const val SELECTABLE_RING_GAP = 0.035f
private const val SELECTABLE_RING_WIDTH = 0.045f
private const val PIECE_RADIUS = 0.36f
private const val OUTLINE_WIDTH = 0.045f
private const val KING_INNER_RADIUS = 0.62f
private const val KING_RING_WIDTH = 0.055f
private const val KING_DOT_RADIUS = 0.12f
