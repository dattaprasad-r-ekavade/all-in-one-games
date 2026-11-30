package com.datathecodie.witgrid.engine.checkers.spec

import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class CheckersSpecMovesTest {
    @Test
    fun standardStartHasTwelveMenEachAndSevenOpeningMoves() {
        val state = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.EASY))

        // A 64-square board with the twelve dark squares per side filled in the standard places.
        assertEquals(64, state.board.size)
        assertEquals(positionWith(standardStartPieces()).board, state.board)
        assertEquals(12, state.board.count { it == CheckersPiece.HUMAN_MAN })
        assertEquals(12, state.board.count { it == CheckersPiece.COMPUTER_MAN })
        assertEquals(0, state.board.count { it?.isKing == true })

        // Only the front rank of the human (row 5) can move. Each has one or two forward diagonals
        // and rows 6 and 7 are blocked by their own men.
        assertExactlyLegal(
            state,
            listOf(40, 33),
            listOf(42, 33),
            listOf(42, 35),
            listOf(44, 35),
            listOf(44, 37),
            listOf(46, 37),
            listOf(46, 39),
        )
    }

    @Test
    fun humanManMovesOnlyForwardOneDiagonalSquare() {
        // The man on 33 (row 4) may go to 24 or 26. Squares 40 and 42 are behind it and not legal.
        val state = positionWith(
            mapOf(33 to CheckersPiece.HUMAN_MAN, 1 to CheckersPiece.COMPUTER_MAN),
        )

        assertExactlyLegal(state, listOf(33, 24), listOf(33, 26))
    }

    @Test
    fun computerManMovesOnlyForwardOneDiagonalSquare() {
        // Computer men advance toward row 7. The man on 26 (row 3) may go to 33 or 35, not 17 or 19.
        val state = positionWith(
            mapOf(26 to CheckersPiece.COMPUTER_MAN, 40 to CheckersPiece.HUMAN_MAN),
            turn = computerSeat,
        )

        assertExactlyLegal(state, listOf(26, 33), listOf(26, 35))
    }

    @Test
    fun kingMovesOneSquareDiagonallyInBothDirections() {
        // A king on 33 may use all four diagonals: 24, 26 (forward) and 40, 42 (backward).
        // Two-square moves such as 33 to 15 or 51 are not legal.
        val state = positionWith(
            mapOf(33 to CheckersPiece.HUMAN_KING, 1 to CheckersPiece.COMPUTER_MAN),
        )

        assertExactlyLegal(state, listOf(33, 24), listOf(33, 26), listOf(33, 40), listOf(33, 42))
    }

    @Test
    fun menCannotCaptureBackwards() {
        // The human man on 26 cannot jump backward over 35, so its forward steps remain legal.
        val state = positionWith(
            mapOf(26 to CheckersPiece.HUMAN_MAN, 35 to CheckersPiece.COMPUTER_MAN),
        )

        assertExactlyLegal(state, listOf(26, 17), listOf(26, 19))
    }

    @Test
    fun captureIsForcedSoNoSimpleMoveIsLegal() {
        // The human man on 40 can jump 33 to land on 26. The man on 44 could step to 35 or 37,
        // but those simple moves are not legal while a capture exists.
        val state = positionWith(
            mapOf(
                40 to CheckersPiece.HUMAN_MAN,
                33 to CheckersPiece.COMPUTER_MAN,
                44 to CheckersPiece.HUMAN_MAN,
                1 to CheckersPiece.COMPUTER_MAN,
            ),
        )

        assertExactlyLegal(state, listOf(40, 26))
    }

    @Test
    fun multiJumpIsOneActionThatMustBeCompleted() {
        // The man on 40 jumps 33 to 26, then jumps 19 to 12. The path 40 to 26 alone is not legal,
        // because the capture sequence has to be finished in the same move.
        val state = positionWith(
            mapOf(
                40 to CheckersPiece.HUMAN_MAN,
                33 to CheckersPiece.COMPUTER_MAN,
                19 to CheckersPiece.COMPUTER_MAN,
                1 to CheckersPiece.COMPUTER_MAN,
            ),
        )

        assertExactlyLegal(state, listOf(40, 26, 12))
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(state, CheckersMove(listOf(40, 26)))
        }

        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(40, 26, 12)))
        assertEquals(CheckersPiece.HUMAN_MAN, after.board[12])
        assertEquals(null, after.board[40])
        assertEquals(null, after.board[33])
        assertEquals(null, after.board[19])
        assertEquals(computerSeat, after.turn)
    }

    @Test
    fun crowningOnTheFarRankEndsTheMoveEvenIfTheKingCouldJumpOn() {
        // The man on 35 jumps 26 to 17, then jumps 10 to 3 and is crowned on row 0.
        // As a king on 3 it could also jump 12 to 21, but the move must end at the crowning square.
        // Jumping back over 26 to 35 is not allowed because a captured piece cannot be jumped twice.
        val state = positionWith(
            mapOf(
                35 to CheckersPiece.HUMAN_MAN,
                26 to CheckersPiece.COMPUTER_MAN,
                10 to CheckersPiece.COMPUTER_MAN,
                12 to CheckersPiece.COMPUTER_MAN,
            ),
        )

        assertExactlyLegal(state, listOf(35, 17, 3))
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(state, CheckersMove(listOf(35, 17, 3, 21)))
        }

        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(35, 17, 3)))
        assertEquals(CheckersPiece.HUMAN_KING, after.board[3])
        assertEquals(CheckersPiece.COMPUTER_MAN, after.board[12])
        assertEquals(null, after.board[10])
        assertEquals(null, after.board[26])
        assertEquals(computerSeat, after.turn)
    }

    @Test
    fun humanManCrownsOnSimpleMoveAndTurnPasses() {
        // Row 0 is the human's crowning rank. Both moves from 10 reach it, so both crown.
        val state = positionWith(
            mapOf(10 to CheckersPiece.HUMAN_MAN, 37 to CheckersPiece.COMPUTER_MAN),
        )

        assertExactlyLegal(state, listOf(10, 1), listOf(10, 3))
        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(10, 1)))
        assertEquals(CheckersPiece.HUMAN_KING, after.board[1])
        assertEquals(computerSeat, after.turn)
    }

    @Test
    fun computerManCrownsOnTheFarRankAtRowSeven() {
        // Computer men crown on row 7. From 49 both forward squares, 56 and 58, reach it.
        val state = positionWith(
            mapOf(49 to CheckersPiece.COMPUTER_MAN, 33 to CheckersPiece.HUMAN_MAN),
            turn = computerSeat,
        )

        assertExactlyLegal(state, listOf(49, 56), listOf(49, 58))
        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(49, 56)))
        assertEquals(CheckersPiece.COMPUTER_KING, after.board[56])
        assertEquals(humanSeat, after.turn)
    }
}
