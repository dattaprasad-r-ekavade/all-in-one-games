package com.datathecodie.witgrid.engine.tictactoe

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TicTacToeEngineTest {
    @Test
    fun eachStrengthUsesItsPlannedBoardAndStartsWithHuman() {
        val expected = listOf(3 to 3, 5 to 4, 7 to 5, 7 to 5)
        Pack.values().forEachIndexed { index, pack ->
            val match = TicTacToeEngine.newMatch(42L, pack)
            assertEquals(expected[index], match.boardSize to match.winLength)
            assertEquals(TicTacToeMatch(42L, pack, match.boardSize, match.winLength), match)
            assertEquals(
                listOf(MatchPlayer(0, true), MatchPlayer(1, false)),
                TicTacToeEngine.players(match),
            )
            val state = TicTacToeEngine.initialState(match)
            assertEquals(TicTacToeEngine.players(match).first(), TicTacToeEngine.sideToMove(state))
            assertEquals(match, TicTacToeEngine.matchOf(state))
            assertEquals(MatchOutcome.ONGOING, TicTacToeEngine.outcome(state))
            assertEquals(match.boardSize * match.boardSize, TicTacToeEngine.legalActions(state).size)
        }
    }

    @Test
    fun movesAlternateAndRejectOccupiedOrOutOfRangePositions() {
        val state = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(1L, Pack.EASY))
        val afterHuman = TicTacToeEngine.applyAction(state, TicTacToePosition(1, 1))
        assertEquals(TicTacToeMark.X, afterHuman.board[4])
        assertEquals(TicTacToeMark.O, TicTacToeEngine.computerAction(afterHuman, Pack.EASY)?.let {
            TicTacToeEngine.applyAction(afterHuman, it).board[it.row * 3 + it.column]
        })
        assertEquals(1, afterHuman.turn)
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(afterHuman, TicTacToePosition(1, 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(state, TicTacToePosition(3, 0))
        }
    }

    @Test
    fun horizontalVerticalAndBothDiagonalRunsAreDetected() {
        val lines = listOf(
            listOf(TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X, null, null, null, null, null, null),
            listOf(TicTacToeMark.O, null, null, TicTacToeMark.O, null, null, TicTacToeMark.O, null, null),
            listOf(TicTacToeMark.X, null, null, null, TicTacToeMark.X, null, null, null, TicTacToeMark.X),
            listOf(null, null, TicTacToeMark.O, null, TicTacToeMark.O, null, TicTacToeMark.O, null, null),
        )
        lines.forEach { assertEquals(true, TicTacToeRules.hasWinningLine(it, 3, 3)) }
        assertEquals(false, TicTacToeRules.hasWinningLine(List(9) { null }, 3, 3))
    }

    @Test
    fun humanWinComputerWinAndDrawHaveCorrectOutcomesAndNoFurtherMoves() {
        val start = TicTacToeEngine.initialState(TicTacToeEngine.newMatch(7L, Pack.EASY))
        val humanWin = play(start, 0, 3, 1, 4, 2)
        assertEquals(MatchOutcome.WIN, TicTacToeEngine.outcome(humanWin))
        assertEquals(emptyList<TicTacToePosition>(), TicTacToeEngine.legalActions(humanWin))
        assertNull(TicTacToeEngine.sideToMove(humanWin))
        assertNull(TicTacToeEngine.computerAction(humanWin, Pack.EXPERT))
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(humanWin, TicTacToePosition(2, 2))
        }

        val computerWin = play(start, 0, 1, 2, 4, 3, 7)
        assertEquals(MatchOutcome.LOSS, TicTacToeEngine.outcome(computerWin))

        val drawBoard = listOf(
            TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.X,
            TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.O,
            TicTacToeMark.O, TicTacToeMark.X, TicTacToeMark.X,
        )
        val draw = TicTacToeState(start.match, drawBoard, 1)
        assertEquals(MatchOutcome.DRAW, TicTacToeEngine.outcome(draw))
        assertEquals(emptyList<TicTacToePosition>(), TicTacToeEngine.legalActions(draw))
    }

    @Test
    fun codecRoundTripsMatchAndPositionAndRejectsMalformedData() {
        val match = TicTacToeEngine.newMatch(-99L, Pack.MEDIUM)
        val state = TicTacToeEngine.applyAction(
            TicTacToeEngine.initialState(match),
            TicTacToePosition(2, 3),
        )
        val encoded = TicTacToeEngine.encodeState(state)
        val decoded = TicTacToeEngine.decodeState(encoded)
        assertEquals(state, decoded)
        assertArrayEquals(encoded, TicTacToeEngine.encodeState(decoded))
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encoded.copyOf(5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encoded + byteArrayOf(1))
        }
    }

    @Test
    fun stateAndDecodeRejectIllegalTerminalBoardsAndAttributeWinnerToLineOwner() {
        val easyMatch = TicTacToeEngine.newMatch(10L, Pack.EASY)

        // X has a line (XXX / OO. / O..) with turn = 0 (3 X, 3 O): impossible after X won.
        val xWinOnHumanTurn = listOf(
            TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X,
            TicTacToeMark.O, TicTacToeMark.O, null,
            TicTacToeMark.O, null, null,
        )
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeState(easyMatch, xWinOnHumanTurn, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encodeRawTicTacToeState(easyMatch, 0, xWinOnHumanTurn))
        }

        // O has a line with turn = 1 (4 X, 3 O): impossible after O won.
        val oWinOnComputerTurn = listOf(
            TicTacToeMark.O, TicTacToeMark.X, TicTacToeMark.X,
            TicTacToeMark.O, TicTacToeMark.X, null,
            TicTacToeMark.O, null, TicTacToeMark.X,
        )
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encodeRawTicTacToeState(easyMatch, 1, oWinOnComputerTurn))
        }

        // Both X and O have winning lines.
        val bothLines = listOf(
            TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X,
            TicTacToeMark.O, TicTacToeMark.O, TicTacToeMark.O,
            TicTacToeMark.X, null, null,
        )
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encodeRawTicTacToeState(easyMatch, 1, bothLines))
        }

        // 5x5 parallel X lines with no single legal last move.
        val mediumMatch = TicTacToeEngine.newMatch(11L, Pack.MEDIUM)
        val parallelXLines = listOf(
            TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X, null,
            TicTacToeMark.O, null, TicTacToeMark.O, null, TicTacToeMark.O,
            TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X, null,
            TicTacToeMark.O, null, TicTacToeMark.O, null, TicTacToeMark.O,
            TicTacToeMark.O, null, null, null, null,
        )
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.decodeState(encodeRawTicTacToeState(mediumMatch, 1, parallelXLines))
        }

        // Legal intersecting fork win by X (row 2 and column 0 share cell 6) is accepted as WIN.
        val forkWin = TicTacToeState(
            match = easyMatch,
            board = listOf(
                TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.O,
                TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.O,
                TicTacToeMark.X, TicTacToeMark.X, TicTacToeMark.X,
            ),
            turn = 1,
        )
        assertEquals(MatchOutcome.WIN, TicTacToeEngine.outcome(forkWin))
        assertEquals(forkWin, TicTacToeEngine.decodeState(TicTacToeEngine.encodeState(forkWin)))
    }

    private fun encodeRawTicTacToeState(
        match: TicTacToeMatch,
        turn: Int,
        board: List<TicTacToeMark?>,
    ): ByteArray {
        val bytes = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(bytes).use { output ->
            output.writeInt(0x54545431)
            output.writeByte(1)
            output.writeLong(match.seed)
            output.writeByte(match.strength.ordinal)
            output.writeByte(match.boardSize)
            output.writeByte(match.winLength)
            output.writeByte(turn)
            board.forEach { output.writeByte(it?.code ?: 0) }
        }
        return bytes.toByteArray()
    }

    private fun play(state: TicTacToeState, vararg cells: Int): TicTacToeState {
        var current = state
        cells.forEach { cell ->
            val size = current.match.boardSize
            current = TicTacToeEngine.applyAction(current, TicTacToePosition(cell / size, cell % size))
        }
        return current
    }
}
