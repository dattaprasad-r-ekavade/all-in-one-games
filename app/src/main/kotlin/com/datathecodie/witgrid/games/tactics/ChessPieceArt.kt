package com.datathecodie.witgrid.games.tactics

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.tactics.Piece
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType

/**
 * Sticker-style piece art (rhosgfx, CC0; dark set recoloured charcoal so the two sides
 * stay apart on any square). Shared by Chess and Chess Puzzles.
 */
@DrawableRes
internal fun chessPieceDrawable(color: PieceColor, type: PieceType): Int = when (color) {
    PieceColor.WHITE -> when (type) {
        PieceType.KING -> R.drawable.chess_piece_white_king
        PieceType.QUEEN -> R.drawable.chess_piece_white_queen
        PieceType.ROOK -> R.drawable.chess_piece_white_rook
        PieceType.BISHOP -> R.drawable.chess_piece_white_bishop
        PieceType.KNIGHT -> R.drawable.chess_piece_white_knight
        PieceType.PAWN -> R.drawable.chess_piece_white_pawn
    }
    PieceColor.BLACK -> when (type) {
        PieceType.KING -> R.drawable.chess_piece_black_king
        PieceType.QUEEN -> R.drawable.chess_piece_black_queen
        PieceType.ROOK -> R.drawable.chess_piece_black_rook
        PieceType.BISHOP -> R.drawable.chess_piece_black_bishop
        PieceType.KNIGHT -> R.drawable.chess_piece_black_knight
        PieceType.PAWN -> R.drawable.chess_piece_black_pawn
    }
}

internal class ChessPiecePainters(private val painters: Map<Pair<PieceColor, PieceType>, Painter>) {
    fun painterFor(piece: Piece): Painter = painters.getValue(piece.color to piece.type)
}

@Composable
internal fun rememberChessPiecePainters(): ChessPiecePainters {
    val painters = PieceColor.entries
        .flatMap { color -> PieceType.entries.map { type -> color to type } }
        .associateWith { (color, type) ->
            rememberVectorPainter(ImageVector.vectorResource(chessPieceDrawable(color, type)))
        }
    return ChessPiecePainters(painters)
}

internal fun DrawScope.drawChessPiece(piece: Piece?, bounds: Rect, painters: ChessPiecePainters) {
    if (piece == null) return
    val inset = bounds.width * PIECE_INSET
    val side = bounds.width - 2 * inset
    translate(bounds.left + inset, bounds.top + inset) {
        with(painters.painterFor(piece)) { draw(Size(side, side)) }
    }
}

/**
 * Fixed wood board so the piece art reads the same in light and dark theme.
 * Coordinates use the other square's colour, as on a printed board.
 */
internal object ChessBoardPalette {
    val lightSquare = Color(0xFFF0D9B5)
    val darkSquare = Color(0xFFB58863)

    fun square(light: Boolean): Color = if (light) lightSquare else darkSquare

    fun coordinateOn(light: Boolean): Color = if (light) darkSquare else lightSquare
}

private const val PIECE_INSET = 0.04f
