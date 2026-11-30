package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** English draughts rules on the dark squares of an 8x8 board. */
object CheckersEngine : MatchEngine<CheckersMatch, CheckersPosition, CheckersMove> {
    override val id: String = "checkers"

    private val human = MatchPlayer(0, isHuman = true)
    private val computer = MatchPlayer(1, isHuman = false)
    private val seats = listOf(human, computer)

    override fun newMatch(seed: Long, strength: Pack): CheckersMatch = CheckersMatch(seed, strength)

    override fun initialState(match: CheckersMatch): CheckersPosition {
        val board = MutableList<CheckersPiece?>(BOARD_SIZE) { null }
        for (row in 0..2) {
            for (column in 0..7) {
                if (isDarkSquare(row, column)) board[index(row, column)] = CheckersPiece.COMPUTER_MAN
            }
        }
        for (row in 5..7) {
            for (column in 0..7) {
                if (isDarkSquare(row, column)) board[index(row, column)] = CheckersPiece.HUMAN_MAN
            }
        }
        return CheckersPosition(match, board, human)
    }

    override fun matchOf(state: CheckersPosition): CheckersMatch = state.match

    override fun players(match: CheckersMatch): List<MatchPlayer> = seats

    override fun sideToMove(state: CheckersPosition): MatchPlayer? =
        if (isDraw(state) || legalActions(state).isEmpty()) null else state.turn

    override fun legalActions(state: CheckersPosition): List<CheckersMove> {
        validatePosition(state)
        if (state.quietPlyCount >= DRAW_QUIET_PLIES) return emptyList()
        val captures = mutableListOf<CheckersMove>()
        for (start in state.board.indices) {
            val piece = state.board[start] ?: continue
            if (piece.playerId != state.turn.id) continue
            collectCaptures(state.board, start, piece, listOf(start), captures)
        }
        if (captures.isNotEmpty()) return captures

        val moves = mutableListOf<CheckersMove>()
        for (start in state.board.indices) {
            val piece = state.board[start] ?: continue
            if (piece.playerId != state.turn.id) continue
            for (direction in forwardDirections(piece)) {
                val row = start / BOARD_WIDTH + direction.first
                val column = start % BOARD_WIDTH + direction.second
                if (isInside(row, column) && state.board[index(row, column)] == null) {
                    moves += CheckersMove(listOf(start, index(row, column)))
                }
            }
        }
        return moves
    }

    override fun applyAction(state: CheckersPosition, action: CheckersMove): CheckersPosition {
        require(action in legalActions(state)) { "Move is not legal in this position" }
        val nextBoard = state.board.toMutableList()
        val start = action.path.first()
        val piece = requireNotNull(nextBoard[start])
        nextBoard[start] = null
        var captures = 0
        for (step in 1 until action.path.size) {
            val from = action.path[step - 1]
            val to = action.path[step]
            if (kotlin.math.abs(to / BOARD_WIDTH - from / BOARD_WIDTH) == 2) {
                val captured = index((from / BOARD_WIDTH + to / BOARD_WIDTH) / 2,
                    (from % BOARD_WIDTH + to % BOARD_WIDTH) / 2)
                nextBoard[captured] = null
                captures++
            }
        }
        val destination = action.path.last()
        val promotedPiece = promote(piece, destination)
        nextBoard[destination] = promotedPiece
        val quietPlyCount = if (captures > 0 || !piece.isKing) 0 else state.quietPlyCount + 1
        val nextSeat = seats[1 - state.turn.id]
        return CheckersPosition(state.match, nextBoard, nextSeat, quietPlyCount)
    }

    override fun outcome(state: CheckersPosition): MatchOutcome = when {
        isDraw(state) -> MatchOutcome.DRAW
        legalActions(state).isNotEmpty() -> MatchOutcome.ONGOING
        state.turn.isHuman -> MatchOutcome.LOSS
        else -> MatchOutcome.WIN
    }

    /** CK2 supplies the bounded search; x1 keeps the F2 hook legal and deterministic. */
    override fun computerAction(state: CheckersPosition, strength: Pack): CheckersMove? =
        legalActions(state).firstOrNull()

    override fun encodeState(state: CheckersPosition): ByteArray {
        validatePosition(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeUTF(state.match.strength.name)
            output.writeInt(state.turn.id)
            output.writeInt(state.quietPlyCount)
            state.board.forEach { output.writeByte(it?.ordinal ?: EMPTY_PIECE) }
        }
    }

    override fun decodeState(bytes: ByteArray): CheckersPosition = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = CheckersMatch(input.readLong(), Pack.valueOf(input.readUTF()))
        val turnId = input.readInt()
        val turn = seats.singleOrNull { it.id == turnId }
        val quietPlyCount = input.readInt()
        require(quietPlyCount in 0..DRAW_QUIET_PLIES)
        val board = List(BOARD_SIZE) {
            val pieceId = input.readByte().toInt()
            when {
                pieceId == EMPTY_PIECE -> null
                pieceId in CheckersPiece.entries.indices -> CheckersPiece.entries[pieceId]
                else -> throw IllegalArgumentException("Invalid piece id: $pieceId")
            }
        }
        val position = CheckersPosition(match, board, requireNotNull(turn), quietPlyCount)
        validatePosition(position)
        position
    }

    private fun collectCaptures(
        board: List<CheckersPiece?>,
        current: Int,
        piece: CheckersPiece,
        path: List<Int>,
        results: MutableList<CheckersMove>,
    ) {
        var foundCapture = false
        for (direction in captureDirections(piece)) {
            val middleRow = current / BOARD_WIDTH + direction.first
            val middleColumn = current % BOARD_WIDTH + direction.second
            val landingRow = middleRow + direction.first
            val landingColumn = middleColumn + direction.second
            if (!isInside(landingRow, landingColumn) || !isInside(middleRow, middleColumn)) continue
            val middleIndex = index(middleRow, middleColumn)
            val landingIndex = index(landingRow, landingColumn)
            val middlePiece = board[middleIndex]
            if (middlePiece == null || middlePiece.playerId == piece.playerId || board[landingIndex] != null) continue

            foundCapture = true
            val nextBoard = board.toMutableList()
            nextBoard[current] = null
            nextBoard[middleIndex] = null
            val nextPiece = promote(piece, landingIndex)
            nextBoard[landingIndex] = nextPiece
            val nextPath = path + landingIndex
            if (nextPiece.isKing && !piece.isKing) {
                results += CheckersMove(nextPath)
            } else {
                val continuation = mutableListOf<CheckersMove>()
                collectCaptures(nextBoard, landingIndex, nextPiece, nextPath, continuation)
                if (continuation.isEmpty()) results += CheckersMove(nextPath) else results += continuation
            }
        }
        if (!foundCapture && path.size > 1 && results.none { it.path == path }) {
            results += CheckersMove(path)
        }
    }

    private fun forwardDirections(piece: CheckersPiece): List<Pair<Int, Int>> = when {
        piece.isKing -> DIAGONALS
        piece.playerId == 0 -> HUMAN_DIRECTIONS
        else -> COMPUTER_DIRECTIONS
    }

    private fun captureDirections(piece: CheckersPiece): List<Pair<Int, Int>> = forwardDirections(piece)

    private fun promote(piece: CheckersPiece, square: Int): CheckersPiece = when {
        piece == CheckersPiece.HUMAN_MAN && square / BOARD_WIDTH == 0 -> CheckersPiece.HUMAN_KING
        piece == CheckersPiece.COMPUTER_MAN && square / BOARD_WIDTH == 7 -> CheckersPiece.COMPUTER_KING
        else -> piece
    }

    private fun validatePosition(state: CheckersPosition) {
        require(state.board.size == BOARD_SIZE) { "Checkers board must have 64 squares" }
        require(seats.singleOrNull { it.id == state.turn.id } == state.turn)
        require(state.quietPlyCount in 0..DRAW_QUIET_PLIES)
        for (square in state.board.indices) {
            val piece = state.board[square] ?: continue
            val row = square / BOARD_WIDTH
            val column = square % BOARD_WIDTH
            require(isDarkSquare(row, column)) { "Pieces must stay on dark squares" }
            require(!(piece == CheckersPiece.HUMAN_MAN && row == 0)) { "Unpromoted human man on crown row" }
            require(!(piece == CheckersPiece.COMPUTER_MAN && row == 7)) { "Unpromoted computer man on crown row" }
        }
    }

    private fun isDraw(state: CheckersPosition): Boolean = state.quietPlyCount >= DRAW_QUIET_PLIES

    private fun index(row: Int, column: Int): Int = row * BOARD_WIDTH + column

    private fun isInside(row: Int, column: Int): Boolean = row in 0 until BOARD_WIDTH && column in 0 until BOARD_WIDTH

    private fun isDarkSquare(row: Int, column: Int): Boolean = (row + column) % 2 == 1

    private const val BOARD_WIDTH = 8
    private const val BOARD_SIZE = BOARD_WIDTH * BOARD_WIDTH
    private const val EMPTY_PIECE = -1
    private const val DRAW_QUIET_PLIES = 80
    private const val MAGIC = 0x43484543
    private val DIAGONALS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val HUMAN_DIRECTIONS = listOf(-1 to -1, -1 to 1)
    private val COMPUTER_DIRECTIONS = listOf(1 to -1, 1 to 1)
}
