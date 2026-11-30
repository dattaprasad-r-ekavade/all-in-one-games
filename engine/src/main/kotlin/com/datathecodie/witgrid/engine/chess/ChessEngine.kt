package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.ChessMove
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType
import com.datathecodie.witgrid.engine.tactics.TacticsBoard

/** Offline two-player chess rules, reusing the Chess Puzzles lane's read-only move rules. */
object ChessEngine : MatchEngine<ChessMatch, ChessState, Move> {
    override val id: String = "chess"

    override fun newMatch(seed: Long, strength: Pack): ChessMatch = ChessMatch(seed, strength)

    override fun initialState(match: ChessMatch): ChessState {
        val board = TacticsBoard.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -")
        return ChessState(match, board, 0, listOf(positionKey(board)))
    }

    override fun matchOf(state: ChessState): ChessMatch = state.match

    override fun players(match: ChessMatch): List<MatchPlayer> = listOf(
        MatchPlayer(match.humanColor.ordinal, true),
        MatchPlayer(match.humanColor.opponent().ordinal, false),
    )

    override fun sideToMove(state: ChessState): MatchPlayer? {
        if (outcome(state) != MatchOutcome.ONGOING) return null
        val color = state.board.sideToMove
        return players(state.match).first { it.id == color.ordinal }
    }

    override fun legalActions(state: ChessState): List<Move> =
        if (outcome(state) != MatchOutcome.ONGOING) emptyList()
        else state.board.legalMoves().map { Move(it.from, it.to) }

    override fun applyAction(state: ChessState, action: Move): ChessState {
        require(outcome(state) == MatchOutcome.ONGOING) { "Match has ended" }
        val tacticsMove = ChessMove(action.from, action.to)
        require(state.board.legalMoves().contains(tacticsMove)) { "Illegal chess move: ${tacticsMove.toUci()}" }
        val movingPiece = requireNotNull(state.board.pieceAt(action.from))
        val capturedPiece = state.board.pieceAt(action.to)
        val enPassantCapture = movingPiece.type == PieceType.PAWN &&
            action.to == state.board.enPassant && action.from.index % 8 != action.to.index % 8
        val isPawnMove = movingPiece.type == PieceType.PAWN
        val nextBoard = state.board.applyMove(tacticsMove)
        val nextHalfmove = if (isPawnMove || capturedPiece != null || enPassantCapture) 0 else state.halfmoveClock + 1
        val key = positionKey(nextBoard)
        val history = (state.positionHistory + key).takeLast(MAX_REPETITION_HISTORY)
        return ChessState(state.match, nextBoard, nextHalfmove, history)
    }

    override fun outcome(state: ChessState): MatchOutcome {
        val hasLegalMove = state.board.legalMoves().isNotEmpty()
        if (!hasLegalMove) {
            if (state.board.isCheck()) {
                return if (state.board.sideToMove == state.match.humanColor) MatchOutcome.LOSS else MatchOutcome.WIN
            }
            return MatchOutcome.DRAW
        }
        if (state.halfmoveClock >= FIFTY_MOVE_HALF_MOVES ||
            state.positionHistory.count { it == positionKey(state.board) } >= THREEFOLD_REPETITION_COUNT ||
            hasInsufficientMaterial(state.board)
        ) return MatchOutcome.DRAW
        return MatchOutcome.ONGOING
    }

    /** A deterministic legal fallback until the lane's x2 card supplies the search opponent. */
    override fun computerAction(state: ChessState, strength: Pack): Move? = legalActions(state).firstOrNull()

    override fun encodeState(state: ChessState): ByteArray = ChessStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): ChessState = ChessStateCodec.decode(bytes)

    internal fun positionKey(board: TacticsBoard): String = board.toFen()

    private fun hasInsufficientMaterial(board: TacticsBoard): Boolean {
        val nonKings = board.pieces.filterNotNull().filter { it.type != PieceType.KING }
        if (nonKings.isEmpty()) return true
        if (nonKings.any { it.type == PieceType.PAWN || it.type == PieceType.ROOK || it.type == PieceType.QUEEN }) {
            return false
        }
        if (nonKings.size == 1) return true
        if (nonKings.all { it.type == PieceType.BISHOP }) {
            val squareColors = board.pieces.mapIndexedNotNull { index, piece ->
                if (piece?.type == PieceType.BISHOP) (index / 8 + index % 8) % 2 else null
            }
            return squareColors.distinct().size == 1
        }
        return false
    }

    private const val FIFTY_MOVE_HALF_MOVES = 100
    private const val THREEFOLD_REPETITION_COUNT = 3
    private const val MAX_REPETITION_HISTORY = FIFTY_MOVE_HALF_MOVES + 1
}
