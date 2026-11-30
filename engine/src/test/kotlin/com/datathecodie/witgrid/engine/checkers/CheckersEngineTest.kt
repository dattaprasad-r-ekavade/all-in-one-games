package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckersEngineTest {
    @Test
    fun seededSetupHasTwelvePiecesPerSideAndStartsWithHuman() {
        val match = CheckersEngine.newMatch(31L, Pack.HARD)
        val state = CheckersEngine.initialState(match)

        assertEquals("checkers", CheckersEngine.id)
        assertEquals(match, CheckersEngine.newMatch(31L, Pack.HARD))
        assertEquals(match, CheckersEngine.matchOf(state))
        assertEquals(listOf(human, computer), CheckersEngine.players(match))
        assertEquals(human, CheckersEngine.sideToMove(state))
        assertEquals(12, state.board.count { it?.playerId == human.id })
        assertEquals(12, state.board.count { it?.playerId == computer.id })
        assertTrue(CheckersEngine.legalActions(state).isNotEmpty())
        assertEquals(MatchOutcome.ONGOING, CheckersEngine.outcome(state))
    }

    @Test
    fun capturesAreForcedAndMultiJumpIsOneAction() {
        val state = position(
            pieces = mapOf(40 to CheckersPiece.HUMAN_MAN, 33 to CheckersPiece.COMPUTER_MAN,
                19 to CheckersPiece.COMPUTER_MAN),
        )

        val legal = CheckersEngine.legalActions(state)
        assertEquals(listOf(CheckersMove(listOf(40, 26, 12))), legal)
        val after = CheckersEngine.applyAction(state, legal.single())
        assertEquals(CheckersPiece.HUMAN_MAN, after.board[12])
        assertNull(after.board[33])
        assertNull(after.board[19])
        assertEquals(computer, after.turn)
        assertEquals(0, after.quietPlyCount)
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.applyAction(state, CheckersMove(listOf(40, 33)))
        }
    }

    @Test
    fun menMoveAndCaptureForwardAndCrownAtTheBackRank() {
        val promotion = position(
            pieces = mapOf(17 to CheckersPiece.HUMAN_MAN, 10 to CheckersPiece.COMPUTER_MAN,
                12 to CheckersPiece.COMPUTER_MAN),
        )
        val crownMove = CheckersMove(listOf(17, 3))
        assertEquals(listOf(crownMove), CheckersEngine.legalActions(promotion))
        val after = CheckersEngine.applyAction(promotion, crownMove)
        assertEquals(CheckersPiece.HUMAN_KING, after.board[3])
        assertEquals(1, after.board.count { it == CheckersPiece.COMPUTER_MAN })

        val backwards = position(pieces = mapOf(26 to CheckersPiece.HUMAN_MAN, 33 to CheckersPiece.COMPUTER_MAN))
        assertTrue(CheckersEngine.legalActions(backwards).all { it.path.size == 2 })
    }

    @Test
    fun kingsCaptureBackwardsIncludingFourJumpCyclesBackToOrigin() {
        val cycle = position(
            pieces = mapOf(
                42 to CheckersPiece.HUMAN_KING,
                35 to CheckersPiece.COMPUTER_MAN,
                19 to CheckersPiece.COMPUTER_MAN,
                17 to CheckersPiece.COMPUTER_MAN,
                33 to CheckersPiece.COMPUTER_MAN,
            ),
        )

        val legal = CheckersEngine.legalActions(cycle)
        assertEquals(
            setOf(listOf(42, 28, 10, 24, 42), listOf(42, 24, 10, 28, 42)),
            legal.map { it.path }.toSet(),
        )
        val after = CheckersEngine.applyAction(cycle, CheckersMove(listOf(42, 28, 10, 24, 42)))
        assertEquals(CheckersPiece.HUMAN_KING, after.board[42])
        assertEquals(MatchOutcome.WIN, CheckersEngine.outcome(after))
    }

    @Test
    fun noLegalMoveLosesAndQuietKingMovesDrawAtEightyPlies() {
        val blocked = position(
            pieces = mapOf(10 to CheckersPiece.HUMAN_MAN, 1 to CheckersPiece.COMPUTER_MAN,
                3 to CheckersPiece.COMPUTER_MAN),
            turn = human,
        )
        assertEquals(MatchOutcome.LOSS, CheckersEngine.outcome(blocked))
        assertNull(CheckersEngine.sideToMove(blocked))

        val draw = position(pieces = mapOf(26 to CheckersPiece.HUMAN_KING, 37 to CheckersPiece.COMPUTER_KING),
            turn = human, quietPlyCount = 80)
        assertEquals(MatchOutcome.DRAW, CheckersEngine.outcome(draw))
        assertTrue(CheckersEngine.legalActions(draw).isEmpty())
        assertNull(CheckersEngine.sideToMove(draw))
    }

    @Test
    fun codecRoundTripsWholePositionAndRejectsMalformedSaves() {
        val start = CheckersEngine.initialState(CheckersEngine.newMatch(-88L, Pack.MEDIUM))
        val state = CheckersEngine.applyAction(start, CheckersEngine.legalActions(start).first())
        val encoded = CheckersEngine.encodeState(state)
        val restored = CheckersEngine.decodeState(encoded)

        assertEquals(state, restored)
        assertArrayEquals(encoded, CheckersEngine.encodeState(restored))
        assertEquals(state.match, CheckersEngine.matchOf(restored))
        assertEquals(state.turn, CheckersEngine.sideToMove(restored))
        assertThrows(IllegalArgumentException::class.java) { CheckersEngine.decodeState(encoded.copyOf(5)) }
        assertThrows(IllegalArgumentException::class.java) {
            CheckersEngine.decodeState(encoded + byteArrayOf(0))
        }
    }

    @Test
    fun computerHookReturnsDeterministicLegalActionAndTerminalReturnsNull() {
        val state = CheckersEngine.initialState(CheckersEngine.newMatch(12L, Pack.EASY))
        val action = CheckersEngine.computerAction(state, Pack.EXPERT)
        assertTrue(action != null && action in CheckersEngine.legalActions(state))
        assertEquals(action, CheckersEngine.computerAction(state, Pack.EXPERT))
        assertEquals(action, CheckersEngine.hintAction(state))
        assertEquals(MatchOutcome.ONGOING, CheckersEngine.outcome(state))

        val terminal = position(
            pieces = mapOf(10 to CheckersPiece.HUMAN_MAN, 1 to CheckersPiece.COMPUTER_MAN,
                3 to CheckersPiece.COMPUTER_MAN),
            turn = human,
        )
        assertNull(CheckersEngine.computerAction(terminal, Pack.EXPERT))
    }

    @Test
    fun positionCopiesItsBoardSoCallerChangesCannotRewriteTheMatch() {
        val mutableBoard = MutableList<CheckersPiece?>(64) { null }
        mutableBoard[40] = CheckersPiece.HUMAN_MAN
        val position = CheckersPosition(CheckersMatch(5L, Pack.EASY), mutableBoard, human)

        mutableBoard[40] = null

        assertEquals(CheckersPiece.HUMAN_MAN, position.board[40])
        assertThrows(UnsupportedOperationException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (position.board as MutableList<CheckersPiece?>)[40] = null
        }
    }

    private fun position(
        pieces: Map<Int, CheckersPiece>,
        turn: MatchPlayer = human,
        quietPlyCount: Int = 0,
    ): CheckersPosition {
        val board = MutableList<CheckersPiece?>(64) { null }
        pieces.forEach { (square, piece) -> board[square] = piece }
        return CheckersPosition(CheckersMatch(4L, Pack.EASY), board, turn, quietPlyCount)
    }

    private companion object {
        val human = MatchPlayer(0, isHuman = true)
        val computer = MatchPlayer(1, isHuman = false)
    }
}
