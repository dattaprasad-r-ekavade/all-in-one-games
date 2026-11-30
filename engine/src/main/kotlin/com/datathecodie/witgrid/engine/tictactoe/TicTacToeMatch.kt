package com.datathecodie.witgrid.engine.tictactoe

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

enum class TicTacToeMark(val code: Int) {
    X(1),
    O(2),
}

data class TicTacToePosition(val row: Int, val column: Int)

data class TicTacToeMatch(val seed: Long, val strength: Pack, val boardSize: Int, val winLength: Int) {
    init {
        val expected = when (strength) {
            Pack.EASY -> 3 to 3
            Pack.MEDIUM -> 5 to 4
            Pack.HARD, Pack.EXPERT -> 7 to 5
        }
        require((boardSize to winLength) == expected)
    }
}

data class TicTacToeState(
    val match: TicTacToeMatch,
    val board: List<TicTacToeMark?>,
    val turn: Int,
) {
    internal val cachedOutcome: MatchOutcome = TicTacToeRules.outcome(board, match.boardSize, match.winLength)

    init {
        require(board.size == match.boardSize * match.boardSize)
        require(turn in 0..1)
        val xCount = board.count { it == TicTacToeMark.X }
        val oCount = board.count { it == TicTacToeMark.O }
        require(xCount == oCount || xCount == oCount + 1)
        require(turn == if (xCount == oCount) 0 else 1)
        val xLine = TicTacToeRules.winningLine(board, match.boardSize, match.winLength, TicTacToeMark.X)
        val oLine = TicTacToeRules.winningLine(board, match.boardSize, match.winLength, TicTacToeMark.O)
        require(xLine == null || oLine == null) { "Both players cannot have a winning line" }
        if (xLine != null) {
            require(turn == 1) { "X cannot win when it is X's turn" }
            require(TicTacToeRules.hasSingleLastMoveWin(board, match.boardSize, match.winLength, TicTacToeMark.X, xLine)) {
                "Winning X board could not result from a legal last move"
            }
        }
        if (oLine != null) {
            require(turn == 0) { "O cannot win when it is O's turn" }
            require(TicTacToeRules.hasSingleLastMoveWin(board, match.boardSize, match.winLength, TicTacToeMark.O, oLine)) {
                "Winning O board could not result from a legal last move"
            }
        }
    }
}

object TicTacToeRules {
    internal fun outcome(board: List<TicTacToeMark?>, boardSize: Int, winLength: Int): MatchOutcome {
        val xWins = winningLine(board, boardSize, winLength, TicTacToeMark.X) != null
        val oWins = winningLine(board, boardSize, winLength, TicTacToeMark.O) != null
        require(!(xWins && oWins)) { "Both players cannot have a winning line" }
        return when {
            xWins -> MatchOutcome.WIN
            oWins -> MatchOutcome.LOSS
            board.all { it != null } -> MatchOutcome.DRAW
            else -> MatchOutcome.ONGOING
        }
    }

    fun hasWinningLine(board: List<TicTacToeMark?>, boardSize: Int, winLength: Int): Boolean =
        winningLine(board, boardSize, winLength, TicTacToeMark.X) != null ||
            winningLine(board, boardSize, winLength, TicTacToeMark.O) != null

    internal fun winningLine(
        board: List<TicTacToeMark?>,
        boardSize: Int,
        winLength: Int,
        mark: TicTacToeMark,
    ): List<Int>? {
        require(boardSize > 0 && winLength in 1..boardSize)
        require(board.size == boardSize * boardSize)
        for (row in 0 until boardSize) {
            for (column in 0 until boardSize) {
                if (board[row * boardSize + column] != mark) continue
                for ((rowStep, columnStep) in directions) {
                    if (hasRun(board, boardSize, row, column, rowStep, columnStep, winLength, mark)) {
                        return (0 until winLength).map { offset ->
                            (row + offset * rowStep) * boardSize + column + offset * columnStep
                        }
                    }
                }
            }
        }
        return null
    }

    internal fun hasSingleLastMoveWin(
        board: List<TicTacToeMark?>,
        boardSize: Int,
        winLength: Int,
        mark: TicTacToeMark,
        firstLine: List<Int>,
    ): Boolean = firstLine.any { cell ->
        val withoutLastMove = board.toMutableList()
        withoutLastMove[cell] = null
        winningLine(withoutLastMove, boardSize, winLength, mark) == null
    }

    private val directions = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)

    private fun hasRun(
        board: List<TicTacToeMark?>,
        size: Int,
        row: Int,
        column: Int,
        rowStep: Int,
        columnStep: Int,
        length: Int,
        mark: TicTacToeMark,
    ): Boolean {
        val endRow = row + (length - 1) * rowStep
        val endColumn = column + (length - 1) * columnStep
        if (endRow !in 0 until size || endColumn !in 0 until size) return false
        return (0 until length).all { offset ->
            board[(row + offset * rowStep) * size + column + offset * columnStep] == mark
        }
    }
}

object TicTacToeEngine : MatchEngine<TicTacToeMatch, TicTacToeState, TicTacToePosition> {
    private val search = AlphaBeta(
        engine = this,
        evaluate = TicTacToeAi::evaluate,
        movePriority = TicTacToeAi::movePriority,
    )
    override val id: String = "tictactoe"

    override fun newMatch(seed: Long, strength: Pack): TicTacToeMatch = when (strength) {
        Pack.EASY -> TicTacToeMatch(seed, strength, 3, 3)
        Pack.MEDIUM -> TicTacToeMatch(seed, strength, 5, 4)
        Pack.HARD, Pack.EXPERT -> TicTacToeMatch(seed, strength, 7, 5)
    }

    override fun initialState(match: TicTacToeMatch): TicTacToeState =
        TicTacToeState(match, List(match.boardSize * match.boardSize) { null }, 0)

    override fun matchOf(state: TicTacToeState): TicTacToeMatch = state.match

    override fun players(match: TicTacToeMatch): List<MatchPlayer> = listOf(
        MatchPlayer(id = 0, isHuman = true),
        MatchPlayer(id = 1, isHuman = false),
    )

    override fun sideToMove(state: TicTacToeState): MatchPlayer? =
        if (state.cachedOutcome == MatchOutcome.ONGOING) players(state.match)[state.turn] else null

    override fun legalActions(state: TicTacToeState): List<TicTacToePosition> {
        if (state.cachedOutcome != MatchOutcome.ONGOING) return emptyList()
        return state.board.indices.filter { state.board[it] == null }.map { index ->
            TicTacToePosition(index / state.match.boardSize, index % state.match.boardSize)
        }
    }

    override fun applyAction(state: TicTacToeState, action: TicTacToePosition): TicTacToeState {
        require(state.cachedOutcome == MatchOutcome.ONGOING) { "Match has ended" }
        require(action.row in 0 until state.match.boardSize && action.column in 0 until state.match.boardSize) {
            "Position is outside the board"
        }
        val index = action.row * state.match.boardSize + action.column
        require(state.board[index] == null) { "Position is occupied" }
        val nextBoard = state.board.toMutableList()
        nextBoard[index] = if (state.turn == 0) TicTacToeMark.X else TicTacToeMark.O
        return TicTacToeState(state.match, nextBoard, 1 - state.turn)
    }

    override fun outcome(state: TicTacToeState): MatchOutcome {
        return state.cachedOutcome
    }

    override fun computerAction(state: TicTacToeState, strength: Pack): TicTacToePosition? {
        if (sideToMove(state) == null) return null
        return search.chooseAction(state, AiStrength.forPack(strength), TicTacToeAi.seed(state))
    }

    override fun encodeState(state: TicTacToeState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        output.writeByte(state.match.boardSize)
        output.writeByte(state.match.winLength)
        output.writeByte(state.turn)
        state.board.forEach { output.writeByte(it?.code ?: 0) }
    }

    override fun decodeState(bytes: ByteArray): TicTacToeState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val seed = input.readLong()
        val strength = Pack.values().getOrNull(input.readUnsignedByte())
            ?: throw IllegalArgumentException("Invalid strength")
        val size = input.readUnsignedByte()
        val winLength = input.readUnsignedByte()
        val turn = input.readUnsignedByte()
        require(size in setOf(3, 5, 7)) { "Invalid board size" }
        val board = List(size * size) {
            when (val code = input.readUnsignedByte()) {
                0 -> null
                1 -> TicTacToeMark.X
                2 -> TicTacToeMark.O
                else -> throw IllegalArgumentException("Invalid mark: $code")
            }
        }
        TicTacToeState(TicTacToeMatch(seed, strength, size, winLength), board, turn)
    }

    private const val MAGIC = 0x54545431
}
