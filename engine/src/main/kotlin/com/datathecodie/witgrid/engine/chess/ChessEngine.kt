package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.ai.AiStrength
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
        if (state.outcome != MatchOutcome.ONGOING) return null
        val color = state.board.sideToMove
        return players(state.match).first { it.id == color.ordinal }
    }

    override fun legalActions(state: ChessState): List<Move> =
        if (state.outcome != MatchOutcome.ONGOING) emptyList()
        else state.legalMoves.map { Move(it.from, it.to) }

    override fun applyAction(state: ChessState, action: Move): ChessState {
        require(state.outcome == MatchOutcome.ONGOING) { "Match has ended" }
        val tacticsMove = ChessMove(action.from, action.to)
        require(tacticsMove in state.legalMoves) { "Illegal chess move: ${tacticsMove.toUci()}" }
        val movingPiece = requireNotNull(state.board.pieceAt(action.from))
        val capturedPiece = state.board.pieceAt(action.to)
        val enPassantCapture = movingPiece.type == PieceType.PAWN &&
            action.to == state.board.enPassant && action.from.index % 8 != action.to.index % 8
        val isPawnMove = movingPiece.type == PieceType.PAWN
        val nextBoard = state.board.applyMoveInternal(tacticsMove)
        val nextHalfmove = if (isPawnMove || capturedPiece != null || enPassantCapture) 0 else state.halfmoveClock + 1
        val key = positionKey(nextBoard)
        val history = (state.positionHistory + key).takeLast(MAX_REPETITION_HISTORY)
        return ChessState(state.match, nextBoard, nextHalfmove, history, key)
    }

    override fun outcome(state: ChessState): MatchOutcome = state.outcome

    internal fun calculateOutcome(state: ChessState): MatchOutcome {
        val hasLegalMove = state.legalMoves.isNotEmpty()
        if (!hasLegalMove) {
            if (state.board.isCheck()) {
                return if (state.board.sideToMove == state.match.humanColor) MatchOutcome.LOSS else MatchOutcome.WIN
            }
            return MatchOutcome.DRAW
        }
        if (state.halfmoveClock >= FIFTY_MOVE_HALF_MOVES ||
            state.positionHistory.count { it == state.currentPositionKey } >= THREEFOLD_REPETITION_COUNT ||
            hasInsufficientMaterial(state.board)
        ) return MatchOutcome.DRAW
        return MatchOutcome.ONGOING
    }

    /** Chooses a move within the selected search budget, including when advising the human. */
    override fun computerAction(state: ChessState, strength: Pack): Move? =
        chessSearch.chooseAction(state, AiStrength.forPack(strength), aiSeed(state))

    override fun encodeState(state: ChessState): ByteArray = ChessStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): ChessState = ChessStateCodec.decode(bytes)

    internal fun positionKey(board: TacticsBoard): String {
        val fen = board.toFen()
        val enPassant = board.enPassant ?: return fen
        val hasLegalEnPassant = board.legalMoves().any { move ->
            move.to == enPassant && board.pieceAt(move.from)?.type == PieceType.PAWN
        }
        if (hasLegalEnPassant) return fen
        val lastSpace = fen.lastIndexOf(' ')
        return "${fen.substring(0, lastSpace)} -"
    }

    private fun aiSeed(state: ChessState): Long = state.match.seed xor
        state.positionHistory.hashCode().toLong() xor
        (state.halfmoveClock.toLong() shl 32)

    private val chessSearch = AlphaBeta(
        engine = this,
        evaluate = ::evaluatePosition,
        movePriority = ::movePriority,
    )

    private fun evaluatePosition(state: ChessState, player: MatchPlayer): Int {
        val perspective = if (player.id == PieceColor.WHITE.ordinal) PieceColor.WHITE else PieceColor.BLACK
        val board = state.board
        var score = 0
        for ((index, piece) in board.pieces.withIndex()) {
            if (piece == null) continue
            val sign = if (piece.color == perspective) 1 else -1
            val row = index / 8
            val column = index % 8
            val center = 6 - kotlin.math.abs(3 - row) - kotlin.math.abs(3 - column)
            val pieceScore = when (piece.type) {
                PieceType.PAWN -> {
                    val progress = if (piece.color == PieceColor.WHITE) 6 - row else row - 1
                    100 + progress * 6 + center * 2
                }
                PieceType.KNIGHT -> 320 + center * 8
                PieceType.BISHOP -> 330 + center * 5
                PieceType.ROOK -> 500 + center
                PieceType.QUEEN -> 900 + center * 2
                PieceType.KING -> 0
            }
            score += sign * pieceScore
        }

        val rights = board.castling
        if (perspective == PieceColor.WHITE) {
            if (rights.whiteKingside) score += 15
            if (rights.whiteQueenside) score += 15
            if (rights.blackKingside) score -= 15
            if (rights.blackQueenside) score -= 15
        } else {
            if (rights.blackKingside) score += 15
            if (rights.blackQueenside) score += 15
            if (rights.whiteKingside) score -= 15
            if (rights.whiteQueenside) score -= 15
        }

        if (board.isCheck(perspective)) score -= 35
        if (board.isCheck(perspective.opponent())) score += 35
        if (board.sideToMove == perspective) score += 8
        return score
    }

    private fun movePriority(state: ChessState, move: Move): Int {
        val board = state.board
        val movingPiece = requireNotNull(board.pieceAt(move.from))
        val capturedPiece = board.pieceAt(move.to)
        val enPassantCapture = movingPiece.type == PieceType.PAWN &&
            move.to == board.enPassant && move.from.index % 8 != move.to.index % 8
        val capturedValue = capturedPiece?.let { pieceValue(it.type) } ?: if (enPassantCapture) 100 else 0
        val capturePriority = if (capturedValue == 0) 0 else 10_000 + capturedValue * 10 - pieceValue(movingPiece.type)
        val promotionRow = move.to.index / 8
        val promotionPriority = if (
            movingPiece.type == PieceType.PAWN && (promotionRow == 0 || promotionRow == 7)
        ) 8_000 else 0
        return capturePriority + promotionPriority
    }

    private fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 320
        PieceType.BISHOP -> 330
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 20_000
    }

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
