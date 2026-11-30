package com.datathecodie.witgrid.engine.reversi.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiMatch
import com.datathecodie.witgrid.engine.reversi.ReversiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Hand-made Reversi positions for the computer opponent, hints and the state codec (plan 17.4).
 * Cell index is row * 8 + column, with row 0 at the top. Black is player 0 (the human), white is player 1.
 */
class ReversiAiCodecSpecTest {
    private fun cell(row: Int, column: Int): Int = row * 8 + column

    private fun emptyBoard(): MutableList<ReversiDisc> = MutableList(64) { ReversiDisc.EMPTY }

    // Black played d3 from the standard opening, flipping d4. White (the computer) is to move when playerId is 1.
    private fun afterBlackD3(playerId: Int, seed: Long = 7L, strength: Pack = Pack.HARD): ReversiState {
        val board = emptyBoard()
        board[cell(2, 3)] = ReversiDisc.BLACK
        board[cell(3, 3)] = ReversiDisc.BLACK
        board[cell(3, 4)] = ReversiDisc.BLACK
        board[cell(4, 3)] = ReversiDisc.BLACK
        board[cell(4, 4)] = ReversiDisc.WHITE
        return ReversiState(ReversiMatch(seed, strength), board.toList(), playerId)
    }

    @Test
    fun hintOnTheHumanTurnIsALegalAction() {
        val start = ReversiEngine.initialState(ReversiMatch(3L, Pack.MEDIUM))
        val hint = ReversiEngine.hintAction(start)

        assertTrue(hint != null && hint in ReversiEngine.legalActions(start))
    }

    @Test
    fun hintOnTheComputerTurnIsNull() {
        assertNull(ReversiEngine.hintAction(afterBlackD3(playerId = 1)))
    }

    @Test
    fun expertTakesTheMoveThatWinsTheGameImmediately() {
        // White (the computer) is to move. Every square is white except black at row 0, column 1,
        // and empty squares at row 0, column 0 and row 7, column 7.
        // Row 0, column 0 brackets the black disc against white at row 0, column 2, so it is legal.
        // Row 7, column 7 touches only white and no black line, so it is not legal.
        // After the move black has no disc and neither side can place: the game ends with white ahead.
        val board = MutableList(64) { ReversiDisc.WHITE }
        board[cell(0, 0)] = ReversiDisc.EMPTY
        board[cell(0, 1)] = ReversiDisc.BLACK
        board[cell(7, 7)] = ReversiDisc.EMPTY
        val state = ReversiState(ReversiMatch(5L, Pack.EXPERT), board.toList(), 1)

        assertEquals(listOf(ReversiAction.Place(cell(0, 0))), ReversiEngine.legalActions(state))
        assertEquals(ReversiAction.Place(cell(0, 0)), ReversiEngine.computerAction(state, Pack.EXPERT))

        val next = ReversiEngine.applyAction(state, ReversiAction.Place(cell(0, 0)))

        assertNull(ReversiEngine.sideToMove(next))
        assertEquals(MatchOutcome.LOSS, ReversiEngine.outcome(next))
    }

    @Test
    fun computerMoveIsLegalAndTheSameForTheSameSeedAndState() {
        val state = afterBlackD3(playerId = 1, seed = 42L)
        val sameStateAgain = afterBlackD3(playerId = 1, seed = 42L)

        for (strength in listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD, Pack.EXPERT)) {
            val first = ReversiEngine.computerAction(state, strength)
            val second = ReversiEngine.computerAction(sameStateAgain, strength)
            val repeated = ReversiEngine.computerAction(state, strength)

            assertTrue(first != null && first in ReversiEngine.legalActions(state))
            assertEquals(first, second)
            assertEquals(first, repeated)
        }
    }

    @Test
    fun stateCodecRoundTripsTheWholePosition() {
        val fullWithBlackWin = ReversiState(
            ReversiMatch(12L, Pack.HARD),
            List(64) { if (it < 40) ReversiDisc.BLACK else ReversiDisc.WHITE },
            0,
        )
        val states = listOf(
            ReversiEngine.initialState(ReversiMatch(9L, Pack.EASY)),
            afterBlackD3(playerId = 1, seed = 11L, strength = Pack.EXPERT),
            fullWithBlackWin,
        )

        for (state in states) {
            val decoded = ReversiEngine.decodeState(ReversiEngine.encodeState(state))

            assertEquals(state, decoded)
            assertEquals(state.match, ReversiEngine.matchOf(decoded))
            assertEquals(state.currentPlayerId, decoded.currentPlayerId)
            assertEquals(ReversiEngine.legalActions(state), ReversiEngine.legalActions(decoded))
            assertEquals(ReversiEngine.outcome(state), ReversiEngine.outcome(decoded))
        }
    }

    @Test
    fun encodingTheSameStateTwiceGivesTheSameBytes() {
        val state = afterBlackD3(playerId = 1)

        assertTrue(ReversiEngine.encodeState(state).contentEquals(ReversiEngine.encodeState(state)))
    }

    @Test
    fun malformedStateBytesAreRejected() {
        assertThrows(Exception::class.java) {
            ReversiEngine.decodeState(ByteArray(0))
        }
        assertThrows(Exception::class.java) {
            ReversiEngine.decodeState(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
        }
    }
}
