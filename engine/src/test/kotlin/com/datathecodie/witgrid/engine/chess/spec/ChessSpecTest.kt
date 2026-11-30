package com.datathecodie.witgrid.engine.chess.spec

import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.chess.ChessMatch
import com.datathecodie.witgrid.engine.chess.ChessState
import com.datathecodie.witgrid.engine.chess.Move
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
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

/**
 * Spec tests for Family C chess (plan 17.4). Every expected value comes from the rules of chess
 * or the plan's match contract, checked by hand on small FEN fixtures. Squares use algebraic names
 * (a8 is index 0, h1 is index 63); FEN fields are board, side to move, castling, en passant.
 */
class ChessSpecTest {
    // The human plays White (the default colour) against the computer.
    private val humanWhite = ChessMatch(seed = 2026L, strength = Pack.MEDIUM)

    @Test
    fun startPositionHasTwentyLegalMovesForWhite() {
        val start = ChessEngine.initialState(humanWhite)

        // 16 pawn moves (each of 8 pawns steps once or twice) plus 4 knight moves (two per knight).
        assertEquals(20, ChessEngine.legalActions(start).size)
        assertEquals(PieceColor.WHITE, start.board.sideToMove)
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(start))
    }

    @Test
    fun exactlyOneSeatIsHumanAndItIsWhiteToStart() {
        val start = ChessEngine.initialState(humanWhite)
        val seats = ChessEngine.players(humanWhite)

        assertEquals(2, seats.size)
        assertEquals(1, seats.count { it.isHuman })
        assertTrue(requireNotNull(ChessEngine.sideToMove(start)).isHuman)
    }

    @Test
    fun moveLeavingOwnKingInCheckIsIllegal() {
        // The white rook on e2 is pinned to the white king on e1 by the black rook on e8.
        val pinned = stateOf(humanWhite, "k3r3/8/8/8/8/8/4R3/4K3 w - -")
        val actions = ChessEngine.legalActions(pinned)

        assertTrue(actions.contains(move("e2", "e8")))  // capturing the pinning rook keeps the file
        assertFalse(actions.contains(move("e2", "a2")))  // stepping off the file exposes the king
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(pinned, move("e2", "a2"))
        }
    }

    @Test
    fun kingCannotStepOntoAnAttackedSquare() {
        // The black rook on e8 attacks the whole e-file, so the king on e1 may not move to e2.
        val king = stateOf(humanWhite, "k3r3/8/8/8/8/8/8/4K3 w - -")
        val actions = ChessEngine.legalActions(king)

        assertFalse(actions.contains(move("e1", "e2")))
        assertTrue(actions.contains(move("e1", "d1")))
        assertTrue(actions.contains(move("e1", "d2")))
    }

    @Test
    fun castlingBothSidesWhenPathIsClearAndSafe() {
        // White may castle on both wings: f1 and g1 empty, b1 to d1 empty, no attacked squares.
        val board = stateOf(humanWhite, "r3k2r/8/8/8/8/8/8/R3K2R w KQ -")
        val actions = ChessEngine.legalActions(board)

        assertTrue(actions.contains(move("e1", "g1")))
        assertTrue(actions.contains(move("e1", "c1")))

        val kingside = ChessEngine.applyAction(board, move("e1", "g1"))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), kingside.board.pieceAt(sq("g1")))
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), kingside.board.pieceAt(sq("f1")))
        assertNull(kingside.board.pieceAt(sq("h1")))
        assertFalse(kingside.board.castling.whiteKingside)
        assertFalse(kingside.board.castling.whiteQueenside)

        val queenside = ChessEngine.applyAction(board, move("e1", "c1"))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), queenside.board.pieceAt(sq("c1")))
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), queenside.board.pieceAt(sq("d1")))
        assertNull(queenside.board.pieceAt(sq("a1")))
    }

    @Test
    fun castlingNotAllowedThroughAnAttackedSquare() {
        // The black rook on f8 attacks f1, which the king would cross on the short castle.
        val board = stateOf(humanWhite, "4kr2/8/8/8/8/8/8/R3K2R w KQ -")
        val actions = ChessEngine.legalActions(board)

        assertFalse(actions.contains(move("e1", "g1")))
        assertTrue(actions.contains(move("e1", "c1")))
    }

    @Test
    fun castlingNotAllowedIntoAnAttackedSquare() {
        // The black rook on g8 attacks g1, the king's destination on the short castle.
        val board = stateOf(humanWhite, "4k1r1/8/8/8/8/8/8/R3K2R w KQ -")
        val actions = ChessEngine.legalActions(board)

        assertFalse(actions.contains(move("e1", "g1")))
        assertTrue(actions.contains(move("e1", "c1")))
    }

    @Test
    fun castlingNotAllowedOutOfCheck() {
        // The black rook on e8 gives check down the open e-file, so neither castle is legal.
        val board = stateOf(humanWhite, "4r1k1/8/8/8/8/8/8/R3K2R w KQ -")
        val actions = ChessEngine.legalActions(board)

        assertFalse(actions.contains(move("e1", "g1")))
        assertFalse(actions.contains(move("e1", "c1")))
    }

    @Test
    fun enPassantIsAvailableRightAfterADoubleStep() {
        // Black pawn d7 steps two squares to d5, passing d6, so White's e5 pawn may capture on d6.
        val start = stateOf(humanWhite, "4k3/3p4/8/4P3/8/8/8/4K3 b - -")
        val afterDoubleStep = ChessEngine.applyAction(start, move("d7", "d5"))

        assertEquals(sq("d6"), afterDoubleStep.board.enPassant)
        assertTrue(ChessEngine.legalActions(afterDoubleStep).contains(move("e5", "d6")))

        val captured = ChessEngine.applyAction(afterDoubleStep, move("e5", "d6"))
        assertNull(captured.board.pieceAt(sq("d5")))  // the passed pawn is removed
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), captured.board.pieceAt(sq("d6")))
        assertNull(captured.board.pieceAt(sq("e5")))
    }

    @Test
    fun enPassantExpiresAfterAnyOtherMove() {
        // The right to capture en passant lasts only for the reply directly after the double step.
        val start = stateOf(humanWhite, "4k3/3p4/8/4P3/8/8/8/4K3 b - -")
        val afterDoubleStep = ChessEngine.applyAction(start, move("d7", "d5"))
        val afterWhiteKingMove = ChessEngine.applyAction(afterDoubleStep, move("e1", "e2"))
        val afterBlackKingMove = ChessEngine.applyAction(afterWhiteKingMove, move("e8", "e7"))

        assertNull(afterWhiteKingMove.board.enPassant)  // the capture square lasts one reply only
        assertFalse(ChessEngine.legalActions(afterBlackKingMove).contains(move("e5", "d6")))
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(afterBlackKingMove, move("e5", "d6"))
        }
    }

    @Test
    fun singleStepDoesNotCreateEnPassantSquare() {
        // A single step to d6 passes no square, so nothing can be captured en passant.
        val start = stateOf(humanWhite, "4k3/3p4/8/4P3/8/8/8/4K3 b - -")
        val singleStep = ChessEngine.applyAction(start, move("d7", "d6"))

        assertNull(singleStep.board.enPassant)
    }

    @Test
    fun pawnPromotesToQueen() {
        // White pawn a7 pushes to a8 and must become a queen (the only piece the API offers).
        val promotion = stateOf(humanWhite, "7k/P7/8/8/8/8/8/4K3 w - -")
        val pawnMoves = ChessEngine.legalActions(promotion).filter { it.from == sq("a7") }

        assertEquals(listOf(move("a7", "a8")), pawnMoves)
        val promoted = ChessEngine.applyAction(promotion, move("a7", "a8"))
        assertEquals(Piece(PieceColor.WHITE, PieceType.QUEEN), promoted.board.pieceAt(sq("a8")))
        assertNull(promoted.board.pieceAt(sq("a7")))
    }

    @Test
    fun checkmateAgainstTheComputerIsAWinForTheHuman() {
        // Black to move: queen g7 is protected by the king f6, and the king h8 has no escape.
        val mate = stateOf(humanWhite, "7k/6Q1/5K2/8/8/8/8/8 b - -")

        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(mate))
        assertNull(ChessEngine.sideToMove(mate))
        assertTrue(ChessEngine.legalActions(mate).isEmpty())
    }

    @Test
    fun checkmateAgainstTheHumanIsALoss() {
        // White to move and mated: queen g2 is protected by the king f3, and the king h1 is stuck.
        val mate = stateOf(humanWhite, "8/8/8/8/8/5k2/6q1/7K w - -")

        assertEquals(MatchOutcome.LOSS, ChessEngine.outcome(mate))
        assertTrue(ChessEngine.legalActions(mate).isEmpty())
    }

    @Test
    fun sameMateReadsAsLossWhenTheHumanPlaysBlack() {
        // The same black mate position, seen from a human who plays Black, is a loss for the human.
        val blackHuman = ChessMatch(seed = 2026L, strength = Pack.EASY, humanColor = PieceColor.BLACK)
        val mate = stateOf(blackHuman, "7k/6Q1/5K2/8/8/8/8/8 b - -")

        assertEquals(MatchOutcome.LOSS, ChessEngine.outcome(mate))
    }

    @Test
    fun stalemateIsADraw() {
        // Black king h8 is not in check, but g8, h7 and g7 are all covered by the queen or the king.
        val stalemate = stateOf(humanWhite, "7k/5Q2/5K2/8/8/8/8/8 b - -")

        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(stalemate))
        assertNull(ChessEngine.sideToMove(stalemate))
        assertTrue(ChessEngine.legalActions(stalemate).isEmpty())
    }

    @Test
    fun endedMatchRejectsEveryAction() {
        val mate = stateOf(humanWhite, "7k/6Q1/5K2/8/8/8/8/8 b - -")

        assertNull(ChessEngine.computerAction(mate, Pack.EXPERT))
        assertNull(ChessEngine.hintAction(mate))
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(mate, move("h8", "h7"))
        }
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val start = ChessEngine.initialState(humanWhite)

        // A pawn moves diagonally only to capture, and d3 is empty, so this is not a move.
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(start, move("e2", "d3"))
        }
        // Moving a black piece on White's turn is not legal for the side to move.
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(start, move("e7", "e5"))
        }
    }

    @Test
    fun expertFindsMateInOneWhenItExists() {
        // Back-rank mate: Ra8 checks the king on g8, and the pawns on f7, g7 and h7 block every escape.
        val backRank = stateOf(humanWhite, "6k1/5ppp/8/8/8/8/8/R5K1 w - -")

        val expertMove = requireNotNull(ChessEngine.computerAction(backRank, Pack.EXPERT))
        assertTrue(ChessEngine.legalActions(backRank).contains(expertMove))
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(ChessEngine.applyAction(backRank, expertMove)))

        val hint = requireNotNull(ChessEngine.hintAction(backRank))
        assertTrue(ChessEngine.legalActions(backRank).contains(hint))
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(ChessEngine.applyAction(backRank, hint)))
    }

    @Test
    fun hintOnHumanTurnIsLegalAndHintOnComputerTurnIsNull() {
        val start = ChessEngine.initialState(humanWhite)
        val hint = requireNotNull(ChessEngine.hintAction(start))
        assertTrue(ChessEngine.legalActions(start).contains(hint))

        // With the human on Black, White opens as the computer, so no hint is offered.
        val computerOpens = ChessEngine.initialState(
            ChessMatch(seed = 2026L, strength = Pack.MEDIUM, humanColor = PieceColor.BLACK),
        )
        assertNull(ChessEngine.hintAction(computerOpens))
    }

    @Test
    fun computerReplyIsLegalAtEveryStrength() {
        val afterE4 = ChessEngine.applyAction(ChessEngine.initialState(humanWhite), move("e2", "e4"))

        for (strength in Pack.values()) {
            val reply = requireNotNull(ChessEngine.computerAction(afterE4, strength))
            assertTrue(ChessEngine.legalActions(afterE4).contains(reply))
        }
    }

    @Test
    fun sameSeedAndSameStateGiveSameComputerMove() {
        val first = stateOf(ChessMatch(seed = 9L, strength = Pack.HARD), "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -")
        val second = stateOf(ChessMatch(seed = 9L, strength = Pack.HARD), "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -")

        assertEquals(
            ChessEngine.computerAction(first, Pack.HARD),
            ChessEngine.computerAction(second, Pack.HARD),
        )
    }

    @Test
    fun codecRoundTripKeepsCastlingRightsAndEnPassantSquare() {
        // Both sides keep castling rights, and the last move was a black double step, so d6 is the en passant square.
        val state = stateOf(humanWhite, "r3k2r/8/8/3pP3/8/8/8/R3K2R w KQkq d6")
        val restored = ChessEngine.decodeState(ChessEngine.encodeState(state))

        assertEquals(state, restored)
        assertTrue(restored.board.castling.whiteKingside)
        assertTrue(restored.board.castling.whiteQueenside)
        assertTrue(restored.board.castling.blackKingside)
        assertTrue(restored.board.castling.blackQueenside)
        assertEquals(sq("d6"), restored.board.enPassant)
        assertTrue(ChessEngine.legalActions(restored).contains(move("e5", "d6")))
        assertTrue(ChessEngine.legalActions(restored).contains(move("e1", "g1")))
    }

    @Test
    fun codecRejectsMalformedBytes() {
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(byteArrayOf(0, 1, 2, 3, 4))
        }
    }

    /** Maps an algebraic square such as "e2" to the engine cell (a8 = 0, h1 = 63). */
    private fun sq(name: String): Cell {
        val file = name[0] - 'a'
        val rank = name[1] - '1'
        return Cell((7 - rank) * 8 + file)
    }

    private fun move(from: String, to: String): Move = Move(sq(from), sq(to))

    private fun stateOf(match: ChessMatch, fen: String): ChessState {
        val board: TacticsBoard = TacticsBoard.fromFen(fen)
        return ChessState(match, board, 0, listOf(ChessEngine.positionKey(board)))
    }
}
