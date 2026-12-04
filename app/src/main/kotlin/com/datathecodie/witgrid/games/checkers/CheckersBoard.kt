package com.datathecodie.witgrid.games.checkers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.scale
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
import com.datathecodie.witgrid.ui.style.stickerColorsFor
import com.datathecodie.witgrid.ui.style.WitgridMotion
import androidx.compose.ui.unit.dp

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
    var previousBoard by remember(state.match.seed) { mutableStateOf(state.board) }
    var movingPiece by remember(state.match.seed) { mutableStateOf<Pair<Int, Int>?>(null) }
    var crownedSquare by remember(state.match.seed) { mutableStateOf<Int?>(null) }
    var capturedPieces by remember(state.match.seed) { mutableStateOf(emptyList<Pair<Int, CheckersPiece>>()) }
    val moveProgress = remember(state.match.seed) { Animatable(1f) }
    LaunchedEffect(state) {
        val beforeBoard = previousBoard
        val to = beforeBoard.indices.firstOrNull { beforeBoard[it] == null && state.board[it] != null }
        val destinationPiece = to?.let { state.board[it] }
        val from = beforeBoard.indices.firstOrNull { index ->
            val oldPiece = beforeBoard[index]
            oldPiece != null && state.board[index] == null && oldPiece.playerId == destinationPiece?.playerId
        }
        capturedPieces = if (from == null) emptyList() else beforeBoard.indices.mapNotNull { index ->
            val piece = beforeBoard[index]
            if (index != from && piece != null && state.board[index] == null) index to piece else null
        }
        crownedSquare = if (from != null && to != null && beforeBoard[from]?.isKing == false && state.board[to]?.isKing == true) to else null
        previousBoard = state.board
        movingPiece = if (from != null && to != null) from to to else null
        if (movingPiece != null && !options.reduceMotion) {
            moveProgress.snapTo(0f)
            moveProgress.animateTo(1f, tween(CheckersMotion.moveDurationMillis(false), easing = WitgridMotion.Settle))
        } else {
            moveProgress.snapTo(1f)
        }
        movingPiece = null
        capturedPieces = emptyList()
        crownedSquare = null
    }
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
        modifier = modifier.border(4.dp, colors.ink, RoundedCornerShape(8.dp)),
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
                movingPiece = movingPiece,
                moveProgress = moveProgress.value,
                capturedPieces = capturedPieces,
                crownedSquare = crownedSquare,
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
    movingPiece: Pair<Int, Int>?,
    moveProgress: Float,
    capturedPieces: List<Pair<Int, CheckersPiece>>,
    crownedSquare: Int?,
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

    val radius = bounds.width * PIECE_RADIUS
    val animating = movingPiece != null && moveProgress < 1f
    val piece = CheckersBoardInput.pieceAt(state, square)
    // The moving disc waits for the last square's pass: cells are painted in index order, so a disc drawn
    // with its own square would be covered by every later square it slides across.
    if (piece != null && !(animating && movingPiece?.second == square)) {
        if (selectedPath.isEmpty() && square in selectableSquares) {
            drawCircle(
                colors.accent.copy(alpha = SELECTABLE_ALPHA),
                radius + bounds.width * SELECTABLE_RING_GAP,
                bounds.center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(bounds.width * SELECTABLE_RING_WIDTH),
            )
        }
        drawCheckersPiece(piece, bounds.center, radius, bounds.width, colors)
    }
    if (square != BOARD_SIZE - 1 || !animating || movingPiece == null) return

    for ((capturedSquare, capturedPiece) in capturedPieces) {
        val capturedColor = if (checkersPieceStyle(capturedPiece) == CheckersPieceStyle.HUMAN) colors.accent else colors.ink
        val capturedCenter = Offset(
            (capturedSquare % BOARD_WIDTH + 0.5f) * bounds.width,
            (capturedSquare / BOARD_WIDTH + 0.5f) * bounds.height,
        )
        drawCircle(capturedColor.copy(alpha = 1f - moveProgress), radius * (1f - moveProgress), capturedCenter)
    }
    val (from, to) = movingPiece
    val movedPiece = CheckersBoardInput.pieceAt(state, to) ?: return
    val point = CheckersMotion.position(
        CheckersMotion.Point(from % BOARD_WIDTH + 0.5f, from / BOARD_WIDTH + 0.5f),
        CheckersMotion.Point(to % BOARD_WIDTH + 0.5f, to / BOARD_WIDTH + 0.5f),
        moveProgress,
    )
    val center = Offset(point.x * bounds.width, point.y * bounds.height)
    val pop = if (crownedSquare == to) 1f + CROWN_POP * (1f - moveProgress) else 1f
    scale(pop, pivot = center) {
        drawCheckersPiece(movedPiece, center, radius, bounds.width, colors)
    }
}

private fun DrawScope.drawCheckersPiece(
    piece: CheckersPiece,
    center: Offset,
    radius: Float,
    squareWidth: Float,
    colors: WitgridColors,
) {
    val fill = when (checkersPieceStyle(piece)) {
        CheckersPieceStyle.HUMAN -> colors.accent
        CheckersPieceStyle.COMPUTER -> colors.ink
    }
    val outline = colors.ink
    drawCircle(outline.copy(alpha = 0.18f), radius, center + Offset(0f, squareWidth * 0.045f))
    drawCircle(stickerColorsFor(fill).lip, radius, center + Offset(0f, squareWidth * 0.035f))
    drawCircle(fill, radius, center)
    drawCircle(outline, radius, center, style = androidx.compose.ui.graphics.drawscope.Stroke(squareWidth * OUTLINE_WIDTH * 1.35f))
    drawCircle(fill.copy(alpha = 0.32f), radius * 0.48f, center - Offset(radius * 0.18f, radius * 0.2f))
    if (checkersPieceHasKingMark(piece)) {
        val crownColor = if (checkersPieceStyle(piece) == CheckersPieceStyle.HUMAN) colors.ink else colors.accent
        val crownWidth = radius * 1.05f
        val crownHeight = radius * 0.52f
        val crownTop = center.y - crownHeight * 0.34f
        val crownLeft = center.x - crownWidth / 2f
        val round = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(crownColor, Offset(crownLeft, crownTop + crownHeight), Offset(crownLeft + crownWidth, crownTop + crownHeight), radius * 0.22f, cap = round)
        drawLine(crownColor, Offset(crownLeft, crownTop + crownHeight), Offset(crownLeft + crownWidth * 0.16f, crownTop), radius * 0.2f, cap = round)
        drawLine(crownColor, Offset(crownLeft + crownWidth * 0.16f, crownTop), Offset(center.x, crownTop + crownHeight * 0.48f), radius * 0.2f, cap = round)
        drawLine(crownColor, Offset(center.x, crownTop + crownHeight * 0.48f), Offset(crownLeft + crownWidth * 0.84f, crownTop), radius * 0.2f, cap = round)
        drawLine(crownColor, Offset(crownLeft + crownWidth * 0.84f, crownTop), Offset(crownLeft + crownWidth, crownTop + crownHeight), radius * 0.2f, cap = round)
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
private const val CROWN_POP = 0.16f
