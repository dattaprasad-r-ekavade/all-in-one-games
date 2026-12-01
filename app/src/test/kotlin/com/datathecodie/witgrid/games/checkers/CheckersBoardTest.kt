package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CheckersBoardTest {
    @Test
    fun pieceLabelsDistinguishEmptyAndEachSidesOrdinaryPieceAndKingWithoutUsingTacticsStrings() {
        val board = MutableList<CheckersPiece?>(64) { null }
        board[1] = CheckersPiece.COMPUTER_MAN
        board[10] = CheckersPiece.COMPUTER_KING
        board[49] = CheckersPiece.HUMAN_MAN
        board[58] = CheckersPiece.HUMAN_KING
        val state = CheckersPosition(
            match = CheckersMatch(seed = 5L, strength = Pack.EASY),
            board = board,
            turn = MatchPlayer(id = 0, isHuman = true),
        )

        val emptySquare = checkersSquareDescription(state, 0)
        val computerManSquare = checkersSquareDescription(state, 1)
        val computerKingSquare = checkersSquareDescription(state, 10)
        val humanManSquare = checkersSquareDescription(state, 49)
        val humanKingSquare = checkersSquareDescription(state, 58)

        assertEquals(CheckersSquareDescription(1, 1, "a8", R.string.checkers_square_empty), emptySquare)
        assertEquals(CheckersSquareDescription(1, 2, "b8", R.string.checkers_computer_man), computerManSquare)
        assertEquals(CheckersSquareDescription(2, 3, "c7", R.string.checkers_computer_king), computerKingSquare)
        assertEquals(CheckersSquareDescription(7, 2, "b2", R.string.checkers_human_man), humanManSquare)
        assertEquals(CheckersSquareDescription(8, 3, "c1", R.string.checkers_human_king), humanKingSquare)

        val checkersLabels = setOf(
            checkersPieceLabelResource(null),
            checkersPieceLabelResource(CheckersPiece.HUMAN_MAN),
            checkersPieceLabelResource(CheckersPiece.HUMAN_KING),
            checkersPieceLabelResource(CheckersPiece.COMPUTER_MAN),
            checkersPieceLabelResource(CheckersPiece.COMPUTER_KING),
        )
        assertEquals(5, checkersLabels.size)

        val tacticsLabels = setOf(
            R.string.tactics_square_empty,
            R.string.tactics_white_pawn,
            R.string.tactics_white_king,
            R.string.tactics_black_pawn,
            R.string.tactics_black_king,
        )
        for (label in checkersLabels) {
            assertNotEquals(true, label in tacticsLabels)
        }

        assertThrows(IllegalArgumentException::class.java) {
            checkersSquareDescription(state, 64)
        }
    }

    @Test
    fun pieceStylesSeparateSidesAndOnlyKingsReceiveTheKingMark() {
        assertNotEquals(checkersPieceStyle(CheckersPiece.HUMAN_MAN), checkersPieceStyle(CheckersPiece.COMPUTER_MAN))
        assertEquals(checkersPieceStyle(CheckersPiece.HUMAN_MAN), checkersPieceStyle(CheckersPiece.HUMAN_KING))
        assertEquals(checkersPieceStyle(CheckersPiece.COMPUTER_MAN), checkersPieceStyle(CheckersPiece.COMPUTER_KING))
        assertEquals(false, checkersPieceHasKingMark(CheckersPiece.HUMAN_MAN))
        assertEquals(false, checkersPieceHasKingMark(CheckersPiece.COMPUTER_MAN))
        assertEquals(true, checkersPieceHasKingMark(CheckersPiece.HUMAN_KING))
        assertEquals(true, checkersPieceHasKingMark(CheckersPiece.COMPUTER_KING))
    }
}
