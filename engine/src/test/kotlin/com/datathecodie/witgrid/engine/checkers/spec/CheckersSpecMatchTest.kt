package com.datathecodie.witgrid.engine.checkers.spec

import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckersSpecMatchTest {
    @Test
    fun matchStartsOngoingWithTheHumanToMove() {
        val state = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.EASY))

        assertEquals(MatchOutcome.ONGOING, CheckersEngine.outcome(state))
        assertEquals(humanSeat, CheckersEngine.sideToMove(state))
        assertEquals(2, CheckersEngine.players(CheckersEngine.newMatch(1L, Pack.EASY)).size)
    }

    @Test
    fun humanCapturingTheLastComputerPieceWins() {
        // The human man on 40 jumps the only computer man on 33 and lands on 26.
        // The computer has no pieces left, so the match is won for the human.
        val state = positionWith(
            mapOf(40 to CheckersPiece.HUMAN_MAN, 33 to CheckersPiece.COMPUTER_MAN),
        )

        assertExactlyLegal(state, listOf(40, 26))
        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(40, 26)))

        assertEquals(MatchOutcome.WIN, CheckersEngine.outcome(after))
        assertNull(CheckersEngine.sideToMove(after))
        assertTrue(CheckersEngine.legalActions(after).isEmpty())
    }

    @Test
    fun computerCapturingTheLastHumanPieceLosesForTheHuman() {
        // The computer man on 17 jumps the only human man on 26 and lands on 35.
        // The human has no pieces left, so the human loses.
        val state = positionWith(
            mapOf(17 to CheckersPiece.COMPUTER_MAN, 26 to CheckersPiece.HUMAN_MAN),
            turn = computerSeat,
        )

        assertExactlyLegal(state, listOf(17, 35))
        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(17, 35)))

        assertEquals(MatchOutcome.LOSS, CheckersEngine.outcome(after))
        assertNull(CheckersEngine.sideToMove(after))
        assertTrue(CheckersEngine.legalActions(after).isEmpty())
    }

    @Test
    fun sideToMoveWithNoLegalMovesLosesTheMatch() {
        // The computer man on 7 (row 0) is blocked: 14 holds a human man, and the jump over 14
        // would land on 21, which holds another human man. The computer is to move, so it loses.
        val state = positionWith(
            mapOf(
                7 to CheckersPiece.COMPUTER_MAN,
                14 to CheckersPiece.HUMAN_MAN,
                21 to CheckersPiece.HUMAN_MAN,
            ),
            turn = computerSeat,
        )

        assertTrue(CheckersEngine.legalActions(state).isEmpty())
        assertEquals(MatchOutcome.WIN, CheckersEngine.outcome(state))
        assertNull(CheckersEngine.sideToMove(state))
        assertNull(CheckersEngine.computerAction(state, Pack.EXPERT))
    }

    @Test
    fun humanBlockedAfterTheComputerMoveLoses() {
        // Computer men on 24 and 26 are to move. Moving 24 to 33 blocks the human man on 40.
        // Its only forward square 33 is taken, and the jump over 33 would land on 26, which is
        // also taken. After that move the human has no legal action and the match is lost.
        val state = positionWith(
            mapOf(
                24 to CheckersPiece.COMPUTER_MAN,
                26 to CheckersPiece.COMPUTER_MAN,
                40 to CheckersPiece.HUMAN_MAN,
            ),
            turn = computerSeat,
        )

        val after = CheckersEngine.applyAction(state, CheckersMove(listOf(24, 33)))

        assertTrue(CheckersEngine.legalActions(after).isEmpty())
        assertEquals(MatchOutcome.LOSS, CheckersEngine.outcome(after))
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val start = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.EASY))
        // A man cannot jump from 40 to 26 without a piece on 33 to jump over.
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(start, CheckersMove(listOf(40, 26)))
        }
        // The computer man on 17 cannot be moved on the human's turn.
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(start, CheckersMove(listOf(17, 26)))
        }

        // A human man on 33 cannot move backward to 40.
        val backward = positionWith(
            mapOf(33 to CheckersPiece.HUMAN_MAN, 1 to CheckersPiece.COMPUTER_MAN),
        )
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(backward, CheckersMove(listOf(33, 40)))
        }

        // After the match has ended no action is legal.
        val won = positionWith(
            mapOf(40 to CheckersPiece.HUMAN_MAN, 33 to CheckersPiece.COMPUTER_MAN),
        )
        val ended = CheckersEngine.applyAction(won, CheckersMove(listOf(40, 26)))
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(ended, CheckersMove(listOf(24, 33)))
        }
    }

    @Test
    fun hintOnTheHumanTurnIsALegalAction() {
        val start = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.EASY))

        val hint = requireNotNull(CheckersEngine.hintAction(start))

        assertTrue(CheckersEngine.legalActions(start).contains(hint))
    }

    @Test
    fun hintIsNullOnTheComputerTurn() {
        val computerTurn = positionWith(standardStartPieces(), turn = computerSeat)

        assertNull(CheckersEngine.hintAction(computerTurn))
    }

    @Test
    fun expertTakesAnImmediateWinningCapture() {
        // The human has a single man on 26. Both computer men can jump it: 17 lands on 35 and
        // 19 lands on 33. Either capture takes the human's last piece, so Expert must pick one.
        val state = positionWith(
            mapOf(
                26 to CheckersPiece.HUMAN_MAN,
                17 to CheckersPiece.COMPUTER_MAN,
                19 to CheckersPiece.COMPUTER_MAN,
            ),
            turn = computerSeat,
        )
        assertExactlyLegal(state, listOf(17, 35), listOf(19, 33))

        val choice = requireNotNull(CheckersEngine.computerAction(state, Pack.EXPERT))

        assertTrue(CheckersEngine.legalActions(state).contains(choice))
        assertEquals(MatchOutcome.LOSS, CheckersEngine.outcome(CheckersEngine.applyAction(state, choice)))
    }

    @Test
    fun sameSeedAndStateGiveTheSameComputerMove() {
        val first = positionWith(standardStartPieces(), turn = computerSeat, seed = 77L, strength = Pack.MEDIUM)
        val second = positionWith(standardStartPieces(), turn = computerSeat, seed = 77L, strength = Pack.MEDIUM)

        val firstMove = requireNotNull(CheckersEngine.computerAction(first, Pack.MEDIUM))
        val secondMove = CheckersEngine.computerAction(second, Pack.MEDIUM)
        val restored = CheckersEngine.decodeState(CheckersEngine.encodeState(first))
        val restoredMove = CheckersEngine.computerAction(restored, Pack.MEDIUM)

        assertTrue(CheckersEngine.legalActions(first).contains(firstMove))
        assertEquals(firstMove, secondMove)
        assertEquals(firstMove, restoredMove)
    }

    @Test
    fun codecRoundTripKeepsMatchBoardTurnAndQuietCount() {
        val state = positionWith(
            mapOf(
                33 to CheckersPiece.HUMAN_KING,
                1 to CheckersPiece.COMPUTER_KING,
                12 to CheckersPiece.COMPUTER_MAN,
            ),
            turn = computerSeat,
            quietPlyCount = 7,
            seed = 9L,
            strength = Pack.EXPERT,
        )

        val bytes = CheckersEngine.encodeState(state)
        val restored = CheckersEngine.decodeState(bytes)

        assertEquals(state, restored)
        assertEquals(CheckersMatch(9L, Pack.EXPERT), CheckersEngine.matchOf(restored))
        assertEquals(computerSeat, CheckersEngine.sideToMove(restored))
        assertArrayEquals(bytes, CheckersEngine.encodeState(restored))
    }

    @Test
    fun codecRoundTripKeepsTheStandardStart() {
        val start = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.HARD))

        assertEquals(start, CheckersEngine.decodeState(CheckersEngine.encodeState(start)))
    }

    @Test
    fun codecRejectsMalformedBytes() {
        assertThrows(Exception::class.java) {
            CheckersEngine.decodeState(byteArrayOf(1, 2, 3))
        }
    }
}
