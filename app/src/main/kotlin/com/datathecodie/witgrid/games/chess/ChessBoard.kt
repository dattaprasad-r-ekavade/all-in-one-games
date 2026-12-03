package com.datathecodie.witgrid.games.chess

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.chess.ChessState
import com.datathecodie.witgrid.engine.chess.Move
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.tactics.Piece
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType
import com.datathecodie.witgrid.engine.tactics.cellToSquare
import com.datathecodie.witgrid.games.tactics.ChessBoardPalette
import com.datathecodie.witgrid.games.tactics.drawChessPiece
import com.datathecodie.witgrid.games.tactics.rememberChessPiecePainters
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.board.drawFittedBoardText
import com.datathecodie.witgrid.ui.theme.WitgridTheme

/** Tap-to-move chess board with legal-move markers and an optional AI hint. */
@Composable
fun ChessBoard(
    state: ChessState,
    enabled: Boolean,
    suggestedAction: Move?,
    onAction: (Move) -> Unit,
    options: ChessBoardOptions = LocalChessBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selectedFrom by remember(state) { mutableStateOf<Cell?>(null) }
    val board = state.board
    val humanColor = state.match.humanColor
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val piecePainters = rememberChessPiecePainters()
    val coordinateOnLight = NumberStyles.coordinate.copy(color = ChessBoardPalette.coordinateOn(light = true))
    val coordinateOnDark = NumberStyles.coordinate.copy(color = ChessBoardPalette.coordinateOn(light = false))
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val isOngoing = ChessEngine.outcome(state) == MatchOutcome.ONGOING
    val checkedKing = chessCheckedKingCell(state)
    val legalTargets = remember(state, selectedFrom, isOngoing) {
        if (!isOngoing) {
            emptySet()
        } else {
            selectedFrom?.let { from ->
                ChessEngine.legalActions(state).filter { it.from == from }.map { it.to }.toSet()
            }.orEmpty()
        }
    }

    BoardCanvas(
        gridSize = BOARD_SIZE,
        cellDescription = { displayCell ->
            val engineCell = ChessBoardInput.displayCellToEngineCell(humanColor, displayCell)
            describeChessCell(board.pieceAt(engineCell), engineCell, engineCell == checkedKing)
        },
        modifier = modifier,
        reduceMotion = options.reduceMotion,
        hapticsEnabled = options.hapticsEnabled,
        dragPaintEnabled = false,
        drawCell = { displayCell, bounds ->
            val engineCell = ChessBoardInput.displayCellToEngineCell(humanColor, displayCell)
            val row = engineCell.index / BOARD_SIZE
            val column = engineCell.index % BOARD_SIZE
            val lightSquare = (row + column) % 2 == 0
            drawRect(ChessBoardPalette.square(lightSquare), topLeft = bounds.topLeft, size = bounds.size)
            val coordinateStyle = if (lightSquare) coordinateOnLight else coordinateOnDark

            drawMoveHighlight(bounds, engineCell, selectedFrom, suggestedAction, colors.accentSoft)
            drawChessPiece(board.pieceAt(engineCell), bounds, piecePainters)
            if (engineCell == checkedKing) {
                drawCircle(
                    colors.accent,
                    radius = bounds.width * CHECKED_KING_RADIUS,
                    center = bounds.center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * CHECKED_KING_STROKE),
                )
            }

            val displayRow = displayCell.index / BOARD_SIZE
            val displayColumn = displayCell.index % BOARD_SIZE
            if (displayColumn == 0) {
                val rank = 8 - row
                drawFittedBoardText(
                    textMeasurer.measure(rank.toString(), coordinateStyle),
                    Rect(bounds.left + 2f, bounds.top + 1f, bounds.left + bounds.width * 0.36f, bounds.top + bounds.height * 0.4f),
                    horizontalBias = 0f, verticalBias = 0f,
                )
            }
            if (displayRow == BOARD_SIZE - 1) {
                val file = column
                drawFittedBoardText(
                    textMeasurer.measure(('a' + file).toString(), coordinateStyle),
                    Rect(bounds.right - bounds.width * 0.36f, bounds.bottom - bounds.height * 0.4f, bounds.right - 2f, bounds.bottom - 1f),
                    horizontalBias = 1f, verticalBias = 1f,
                )
            }
            if (engineCell in legalTargets) {
                val occupied = board.pieceAt(engineCell) != null
                drawCircle(
                    color = colors.accent.copy(alpha = LEGAL_TARGET_ALPHA),
                    radius = bounds.width * if (occupied) OCCUPIED_TARGET_RADIUS else EMPTY_TARGET_RADIUS,
                    center = bounds.center,
                    style = if (occupied) {
                        androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * TARGET_STROKE_WIDTH)
                    } else {
                        androidx.compose.ui.graphics.drawscope.Fill
                    },
                )
            }
        },
        onCellTap = { displayCell ->
            if (enabled && isOngoing) {
                val tap = ChessBoardInput.tap(state, selectedFrom, displayCell)
                if (tap.action != null) {
                    selectedFrom = null
                    haptics.placement()
                    onAction(tap.action)
                } else {
                    if (tap.selectedFrom != selectedFrom) haptics.mark()
                    selectedFrom = tap.selectedFrom
                }
            }
        },
        onDragPaint = {},
        onLongPress = {},
        onUndo = {},
    )
}

@Composable
private fun describeChessCell(piece: Piece?, cell: Cell, inCheck: Boolean): String {
    val base = stringResource(
        R.string.tactics_cell_accessibility_label,
        cell.index / BOARD_SIZE + 1,
        cell.index % BOARD_SIZE + 1,
        cellToSquare(cell),
        chessPieceLabel(piece),
    )
    return if (inCheck) "$base, ${stringResource(R.string.chess_king_in_check)}" else base
}

@Composable
private fun chessPieceLabel(piece: Piece?): String {
    if (piece == null) return stringResource(R.string.tactics_square_empty)
    val resource = when (piece.type) {
        PieceType.KING -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_king else R.string.tactics_black_king
        PieceType.QUEEN -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_queen else R.string.tactics_black_queen
        PieceType.ROOK -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_rook else R.string.tactics_black_rook
        PieceType.BISHOP -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_bishop else R.string.tactics_black_bishop
        PieceType.KNIGHT -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_knight else R.string.tactics_black_knight
        PieceType.PAWN -> if (piece.color == PieceColor.WHITE) R.string.tactics_white_pawn else R.string.tactics_black_pawn
    }
    return stringResource(resource)
}

internal fun chessCheckedKingCell(state: ChessState): Cell? =
    state.board.sideToMove.takeIf { state.board.isCheck() }?.let(state.board::kingCell)

private fun DrawScope.drawMoveHighlight(
    bounds: Rect,
    cell: Cell,
    selectedFrom: Cell?,
    suggestedAction: Move?,
    highlight: androidx.compose.ui.graphics.Color,
) {
    val suggested = suggestedAction?.let { cell == it.from || cell == it.to } == true
    if (suggested) drawRect(highlight, topLeft = bounds.topLeft, size = bounds.size)
    if (cell == selectedFrom) drawRect(highlight.copy(alpha = SELECTION_ALPHA), topLeft = bounds.topLeft, size = bounds.size)
}

private const val BOARD_SIZE = 8
private const val LEGAL_TARGET_ALPHA = 0.72f
private const val EMPTY_TARGET_RADIUS = 0.13f
private const val OCCUPIED_TARGET_RADIUS = 0.34f
private const val TARGET_STROKE_WIDTH = 0.07f
private const val SELECTION_ALPHA = 0.8f
private const val CHECKED_KING_RADIUS = 0.43f
private const val CHECKED_KING_STROKE = 0.07f
