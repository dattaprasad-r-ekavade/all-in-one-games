package com.datathecodie.witgrid.engine.tictactoe.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.4 and F3: the computer plays at a strength given to computerAction. A 3x3 board is a
 * match built with Pack.EASY, and the Expert strength is passed separately to the computer.
 */
class TicTacToeSpecComputerTest {
    @Test
    fun expertNeverLosesOnThreeByThreeAgainstEveryHumanReplySequence() {
        // The human (X) moves first. Every human move is tried, and the computer always answers
        // with Expert. The search is small: at most 9 * 7 * 5 * 3 * 1 finished lines.
        val match = TicTacToeEngine.newMatch(5L, Pack.EASY)
        var finishedGames = 0

        fun explore(state: TicTacToeState) {
            val mover = TicTacToeEngine.sideToMove(state)
            if (mover == null) {
                finishedGames += 1
                assertTrue(TicTacToeEngine.outcome(state) != MatchOutcome.LOSS) {
                    "Expert lost on board ${state.board}"
                }
                return
            }
            if (mover.isHuman) {
                TicTacToeEngine.legalActions(state).forEach { human ->
                    explore(TicTacToeEngine.applyAction(state, human))
                }
            } else {
                val reply = checkNotNull(TicTacToeEngine.computerAction(state, Pack.EXPERT))
                assertTrue(reply in TicTacToeEngine.legalActions(state)) {
                    "Expert chose an illegal move $reply on board ${state.board}"
                }
                explore(TicTacToeEngine.applyAction(state, reply))
            }
        }

        explore(TicTacToeEngine.initialState(match))
        assertTrue(finishedGames > 0)
    }

    @Test
    fun expertTakesAnImmediateComputerWin() {
        // O has (0,0) and (0,1) and (0,2) is empty, so O wins there. X has three marks but no line.
        val match = TicTacToeEngine.newMatch(12L, Pack.EASY)
        val state = positionOf(match, boardOf("OO.", "XX.", "..X"))
        val move = TicTacToeEngine.computerAction(state, Pack.EXPERT)
        assertEquals(TicTacToePosition(0, 2), move)
        assertEquals(
            MatchOutcome.LOSS,
            TicTacToeEngine.outcome(TicTacToeEngine.applyAction(state, checkNotNull(move))),
        )
    }

    @Test
    fun expertBlocksAnImmediateHumanWin() {
        // X has (0,0) and (0,1); (0,2) completes the row. O has no line of its own to finish,
        // and X has no second threat, so every other move lets X win at (0,2).
        val match = TicTacToeEngine.newMatch(13L, Pack.EASY)
        val state = positionOf(match, boardOf("XX.", ".O.", ".XO"))
        assertEquals(TicTacToePosition(0, 2), TicTacToeEngine.computerAction(state, Pack.EXPERT))
    }

    @Test
    fun hintIsTheExpertMoveOnTheHumanTurnAndNullOnTheComputerTurn() {
        listOf(Pack.EASY, Pack.MEDIUM).forEach { pack ->
            val match = TicTacToeEngine.newMatch(21L, pack)
            val start = TicTacToeEngine.initialState(match)
            val hint = checkNotNull(TicTacToeEngine.hintAction(start))
            assertTrue(hint in TicTacToeEngine.legalActions(start))
            assertEquals(TicTacToeEngine.computerAction(start, Pack.EXPERT), hint)

            val afterHuman = TicTacToeEngine.applyAction(start, hint)
            assertNull(TicTacToeEngine.hintAction(afterHuman))
        }
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        val firstMatch = TicTacToeEngine.newMatch(77L, Pack.EASY)
        val secondMatch = TicTacToeEngine.newMatch(77L, Pack.EASY)
        assertEquals(firstMatch, secondMatch)

        val firstState = playCells(firstMatch, 1 to 1)
        val secondState = playCells(secondMatch, 1 to 1)
        assertEquals(firstState, secondState)
        Pack.values().forEach { strength ->
            assertEquals(
                TicTacToeEngine.computerAction(firstState, strength),
                TicTacToeEngine.computerAction(secondState, strength),
            )
        }

        val bigMatch = TicTacToeEngine.newMatch(77L, Pack.MEDIUM)
        val bigState = playCells(bigMatch, 2 to 2)
        val bigMove = TicTacToeEngine.computerAction(bigState, Pack.MEDIUM)
        assertEquals(bigMove, TicTacToeEngine.computerAction(bigState, Pack.MEDIUM))
        assertTrue(bigMove in TicTacToeEngine.legalActions(bigState))
    }

    @Test
    fun codecRoundTripsEveryBoardSizeMidGameAndKeepsTheOutcome() {
        val states = listOf(
            playCells(TicTacToeEngine.newMatch(-5L, Pack.EASY), 0 to 0, 1 to 1),
            playCells(TicTacToeEngine.newMatch(12L, Pack.MEDIUM), 0 to 0, 2 to 2, 4 to 4),
            playCells(TicTacToeEngine.newMatch(99L, Pack.HARD), 3 to 3, 0 to 0),
            playCells(TicTacToeEngine.newMatch(1L, Pack.EASY), 0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2),
        )
        states.forEach { state ->
            val encoded = TicTacToeEngine.encodeState(state)
            val decoded = TicTacToeEngine.decodeState(encoded)
            assertEquals(state, decoded)
            assertEquals(state.match, decoded.match)
            assertEquals(TicTacToeEngine.sideToMove(state), TicTacToeEngine.sideToMove(decoded))
            assertEquals(TicTacToeEngine.legalActions(state), TicTacToeEngine.legalActions(decoded))
            assertEquals(TicTacToeEngine.outcome(state), TicTacToeEngine.outcome(decoded))
            assertArrayEquals(encoded, TicTacToeEngine.encodeState(decoded))
        }
    }

    @Test
    fun codecRejectsTruncatedExtendedAndCorruptedData() {
        val encoded = TicTacToeEngine.encodeState(
            playCells(TicTacToeEngine.newMatch(3L, Pack.EASY), 0 to 0),
        )
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encoded.copyOf(5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encoded + byteArrayOf(1))
        }
        val corrupted = encoded.copyOf()
        corrupted[0] = (corrupted[0].toInt() xor 1).toByte()
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(corrupted)
        }
    }
}
