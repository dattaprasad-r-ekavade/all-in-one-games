package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.CastlingRights
import com.datathecodie.witgrid.engine.tactics.Piece
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType
import com.datathecodie.witgrid.engine.tactics.TacticsBoard
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChessEngineTest {
    @Test
    fun startsStandardMatchAndAppliesLegalMoves() {
        val match = ChessEngine.newMatch(42L, Pack.HARD)
        val initial = ChessEngine.initialState(match)

        assertEquals("chess", ChessEngine.id)
        assertEquals(match, ChessEngine.matchOf(initial))
        assertEquals(20, ChessEngine.legalActions(initial).size)
        assertEquals(PieceColor.WHITE, initial.board.sideToMove)
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(initial))
        assertEquals(2, ChessEngine.players(match).size)
        assertEquals(ChessEngine.players(match).first(), ChessEngine.sideToMove(initial))
        val legalActions = ChessEngine.legalActions(initial)
        assertTrue(legalActions.contains(requireNotNull(ChessEngine.hintAction(initial))))
        assertTrue(legalActions.contains(requireNotNull(ChessEngine.computerAction(initial, Pack.HARD))))

        val moved = ChessEngine.applyAction(initial, Move(Cell(52), Cell(36)))
        assertEquals(PieceColor.BLACK, moved.board.sideToMove)
        assertEquals(0, moved.halfmoveClock)
        assertEquals(2, moved.positionHistory.size)
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(moved))
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(moved, Move(Cell(52), Cell(36)))
        }
    }

    @Test
    fun detectsCheckmateStalemateAndDrawRules() {
        val match = ChessMatch(5L, Pack.EASY)
        val mateBoard = TacticsBoard.fromFen("7k/6Q1/5K2/8/8/8/8/8 b - -")
        val mate = state(match, mateBoard)
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(mate))
        assertTrue(ChessEngine.legalActions(mate).isEmpty())
        assertNull(ChessEngine.sideToMove(mate))

        val stalemateBoard = TacticsBoard.fromFen("7k/5Q2/5K2/8/8/8/8/8 b - -")
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(state(match, stalemateBoard)))

        val bareKings = TacticsBoard.fromFen("7k/8/8/8/8/8/8/K7 w - -")
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(state(match, bareKings)))

        val fiftyMoveBoard = TacticsBoard.fromFen("7k/8/8/8/8/8/8/KQ6 w - -")
        val fiftyMove = ChessState(
            match,
            fiftyMoveBoard,
            100,
            listOf(ChessEngine.positionKey(fiftyMoveBoard)),
        )
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(fiftyMove))

        var repetition = ChessEngine.initialState(match)
        val cycle = listOf(
            Move(Cell(62), Cell(45)), Move(Cell(6), Cell(21)),
            Move(Cell(45), Cell(62)), Move(Cell(21), Cell(6)),
        )
        repeat(2) { cycle.forEach { move -> repetition = ChessEngine.applyAction(repetition, move) } }
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(repetition))
    }

    @Test
    fun codecPreservesStateAndRejectsMalformedBytes() {
        var state = ChessEngine.initialState(ChessEngine.newMatch(-77L, Pack.EXPERT))
        val moves = listOf(
            Move(Cell(52), Cell(36)),
            Move(Cell(12), Cell(28)),
            Move(Cell(62), Cell(45)),
            Move(Cell(1), Cell(18)),
        )
        moves.forEach { move -> state = ChessEngine.applyAction(state, move) }
        val restored = ChessEngine.decodeState(ChessEngine.encodeState(state))

        assertEquals(state, restored)
        assertEquals(state.positionHistory, restored.positionHistory)
        assertThrows(IllegalArgumentException::class.java) { ChessEngine.decodeState(byteArrayOf()) }
    }

    @Test
    fun promotionIsQueenOnlyAndCastlingStateRoundTrips() {
        val match = ChessMatch(1L, Pack.MEDIUM)
        val pieces = MutableList<Piece?>(64) { null }
        pieces[Cell(60).index] = Piece(PieceColor.WHITE, PieceType.KING)
        pieces[Cell(4).index] = Piece(PieceColor.BLACK, PieceType.KING)
        pieces[Cell(8).index] = Piece(PieceColor.WHITE, PieceType.PAWN)
        val promotionBoard = TacticsBoard(pieces, PieceColor.WHITE, CastlingRights(), null)
        val promoted = ChessEngine.applyAction(state(match, promotionBoard), Move(Cell(8), Cell(0)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.QUEEN), promoted.board.pieceAt(Cell(0)))

        val start = ChessEngine.initialState(match)
        val restored = ChessEngine.decodeState(ChessEngine.encodeState(start))
        assertEquals(start.board.castling, restored.board.castling)
        assertFalse(start.board.legalMoves().any { it.from == Cell(60) && it.to == Cell(62) })

        val castlePieces = MutableList<Piece?>(64) { null }
        castlePieces[Cell(60).index] = Piece(PieceColor.WHITE, PieceType.KING)
        castlePieces[Cell(63).index] = Piece(PieceColor.WHITE, PieceType.ROOK)
        castlePieces[Cell(4).index] = Piece(PieceColor.BLACK, PieceType.KING)
        val castleBoard = TacticsBoard(castlePieces, PieceColor.WHITE, CastlingRights(whiteKingside = true), null)
        val castled = ChessEngine.applyAction(state(match, castleBoard), Move(Cell(60), Cell(62)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), castled.board.pieceAt(Cell(62)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), castled.board.pieceAt(Cell(61)))
    }

    private fun state(match: ChessMatch, board: TacticsBoard): ChessState =
        ChessState(match, board, 0, listOf(ChessEngine.positionKey(board)))
}
