package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckersAiTest {
    @Test
    fun everyStrengthReturnsARepeatableLegalMoveFromThePosition() {
        for (strength in Pack.entries) {
            val state = CheckersEngine.initialState(CheckersEngine.newMatch(806L, strength))
            val first = checkNotNull(CheckersEngine.computerAction(state, strength))
            val restored = CheckersEngine.decodeState(CheckersEngine.encodeState(state))

            assertTrue(first in CheckersEngine.legalActions(state))
            assertEquals(first, CheckersEngine.computerAction(state, strength))
            assertEquals(first, CheckersEngine.computerAction(restored, strength))
        }
    }

    @Test
    fun searchRespectsTheForcedMultiCaptureAction() {
        val state = position(
            pieces = mapOf(
                40 to CheckersPiece.HUMAN_MAN,
                33 to CheckersPiece.COMPUTER_MAN,
                19 to CheckersPiece.COMPUTER_MAN,
                42 to CheckersPiece.HUMAN_MAN,
            ),
            turn = human,
        )
        val forcedMove = CheckersMove(listOf(40, 26, 12))

        assertEquals(listOf(forcedMove), CheckersEngine.legalActions(state))
        assertEquals(forcedMove, CheckersEngine.computerAction(state, Pack.EXPERT))
        assertEquals(forcedMove, CheckersEngine.hintAction(state))
    }

    private fun position(
        pieces: Map<Int, CheckersPiece>,
        turn: MatchPlayer,
    ): CheckersPosition {
        val board = MutableList<CheckersPiece?>(BOARD_SIZE) { null }
        pieces.forEach { (square, piece) -> board[square] = piece }
        return CheckersPosition(CheckersMatch(19L, Pack.EXPERT), board, turn)
    }

    private companion object {
        const val BOARD_SIZE = 64
        val human = MatchPlayer(0, isHuman = true)
    }
}
