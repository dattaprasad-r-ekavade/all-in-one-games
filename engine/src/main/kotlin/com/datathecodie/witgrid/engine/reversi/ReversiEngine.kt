package com.datathecodie.witgrid.engine.reversi

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** Standard 8 by 8 Reversi rules with black (human) moving first. */
object ReversiEngine : MatchEngine<ReversiMatch, ReversiState, ReversiAction> {
    override val id: String = "reversi"

    private val search by lazy {
        AlphaBeta(
            engine = this,
            evaluate = ::evaluatePosition,
            movePriority = ::movePriority,
        )
    }

    override fun newMatch(seed: Long, strength: Pack): ReversiMatch = ReversiMatch(seed, strength)

    override fun initialState(match: ReversiMatch): ReversiState {
        val board = MutableList(BOARD_CELL_COUNT) { ReversiDisc.EMPTY }
        board[indexOf(3, 3)] = ReversiDisc.WHITE
        board[indexOf(3, 4)] = ReversiDisc.BLACK
        board[indexOf(4, 3)] = ReversiDisc.BLACK
        board[indexOf(4, 4)] = ReversiDisc.WHITE
        return ReversiState(match, board.toList(), HUMAN.id)
    }

    override fun matchOf(state: ReversiState): ReversiMatch = state.match

    override fun players(match: ReversiMatch): List<MatchPlayer> = listOf(HUMAN, COMPUTER)

    override fun sideToMove(state: ReversiState): MatchPlayer? {
        if (isTerminal(state.board)) return null
        return player(state.currentPlayerId)
    }

    override fun legalActions(state: ReversiState): List<ReversiAction> {
        if (isTerminal(state.board)) return emptyList()
        val moves = legalPlacements(state.board, discFor(state.currentPlayerId))
        return if (moves.isEmpty()) listOf(ReversiAction.Pass) else moves
    }

    override fun applyAction(state: ReversiState, action: ReversiAction): ReversiState {
        val nextPlayerId = 1 - state.currentPlayerId
        return when (action) {
            is ReversiAction.Place -> {
                val playerDisc = discFor(state.currentPlayerId)
                require(action.cell in state.board.indices && state.board[action.cell] == ReversiDisc.EMPTY) {
                    "Action is not legal in this position"
                }
                val flips = flippedCells(state.board, action.cell, playerDisc)
                require(flips.isNotEmpty()) { "Action is not legal in this position" }
                val board = state.board.toMutableList()
                board[action.cell] = playerDisc
                flips.forEach { board[it] = playerDisc }
                ReversiState(state.match, board.toList(), nextPlayerId)
            }

            ReversiAction.Pass -> {
                val moves = legalPlacements(state.board, discFor(state.currentPlayerId))
                val opponentMoves = legalPlacements(state.board, opposite(discFor(state.currentPlayerId)))
                require(moves.isEmpty() && opponentMoves.isNotEmpty()) {
                    "Action is not legal in this position"
                }
                ReversiState(state.match, state.board.toList(), nextPlayerId)
            }
        }
    }

    override fun outcome(state: ReversiState): MatchOutcome {
        if (!isTerminal(state.board)) return MatchOutcome.ONGOING
        val blackCount = state.board.count { it == ReversiDisc.BLACK }
        val whiteCount = state.board.count { it == ReversiDisc.WHITE }
        return when {
            blackCount > whiteCount -> MatchOutcome.WIN
            blackCount < whiteCount -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    /** Searches the position with F3 alpha-beta and a Reversi square-weight table. */
    override fun computerAction(state: ReversiState, strength: Pack): ReversiAction? =
        search.chooseAction(state, AiStrength.forPack(strength), aiSeed(state))

    override fun encodeState(state: ReversiState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeUTF(state.match.strength.name)
        output.writeInt(state.currentPlayerId)
        state.board.forEach { output.writeByte(it.ordinal) }
    }

    override fun decodeState(bytes: ByteArray): ReversiState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = ReversiMatch(input.readLong(), Pack.valueOf(input.readUTF()))
        val currentPlayerId = input.readInt()
        require(currentPlayerId in 0..1) { "Unknown player ID" }
        val board = List(BOARD_CELL_COUNT) {
            val discIndex = input.readUnsignedByte()
            require(discIndex in ReversiDisc.entries.indices) { "Unknown disc value" }
            ReversiDisc.entries[discIndex]
        }
        ReversiState(match, board, currentPlayerId)
    }

    private fun legalPlacements(board: List<ReversiDisc>, disc: ReversiDisc): List<ReversiAction.Place> =
        board.indices.asSequence()
            .filter { board[it] == ReversiDisc.EMPTY && flippedCells(board, it, disc).isNotEmpty() }
            .map { ReversiAction.Place(it) }
            .toList()

    private fun flippedCells(board: List<ReversiDisc>, index: Int, disc: ReversiDisc): List<Int> {
        if (board[index] != ReversiDisc.EMPTY) return emptyList()
        val row = index / BOARD_SIZE
        val column = index % BOARD_SIZE
        val opponent = opposite(disc)
        val result = mutableListOf<Int>()
        for ((rowStep, columnStep) in DIRECTIONS) {
            var nextRow = row + rowStep
            var nextColumn = column + columnStep
            val ray = mutableListOf<Int>()
            while (nextRow in 0 until BOARD_SIZE && nextColumn in 0 until BOARD_SIZE) {
                val nextIndex = indexOf(nextRow, nextColumn)
                val cellDisc = board[nextIndex]
                if (cellDisc == opponent) {
                    ray += nextIndex
                } else {
                    if (cellDisc == disc && ray.isNotEmpty()) result += ray
                    break
                }
                nextRow += rowStep
                nextColumn += columnStep
            }
        }
        return result
    }

    private fun isTerminal(board: List<ReversiDisc>): Boolean =
        board.none { it == ReversiDisc.EMPTY } ||
            (legalPlacements(board, ReversiDisc.BLACK).isEmpty() &&
                legalPlacements(board, ReversiDisc.WHITE).isEmpty())

    private fun evaluatePosition(state: ReversiState, player: MatchPlayer): Int {
        val playerDisc = discFor(player.id)
        val opponentDisc = opposite(playerDisc)
        var positionScore = 0
        state.board.forEachIndexed { index, disc ->
            if (disc == playerDisc) positionScore += POSITION_TABLE[index]
            else if (disc == opponentDisc) positionScore -= POSITION_TABLE[index]
        }

        val playerMoves = legalPlacements(state.board, playerDisc).size
        val opponentMoves = legalPlacements(state.board, opponentDisc).size
        val playerDiscs = state.board.count { it == playerDisc }
        val opponentDiscs = state.board.count { it == opponentDisc }
        val emptySquares = state.board.count { it == ReversiDisc.EMPTY }
        val discWeight = when {
            emptySquares <= 12 -> 16
            emptySquares <= 24 -> 5
            else -> 1
        }
        val cornerDifference = CORNER_CELLS.sumOf { cell ->
            val cellDisc = state.board[cell]
            when {
                cellDisc == playerDisc -> 1
                cellDisc == opponentDisc -> -1
                else -> 0
            }
        }

        return positionScore +
            (playerMoves - opponentMoves) * MOBILITY_WEIGHT +
            cornerDifference * CORNER_WEIGHT +
            (playerDiscs - opponentDiscs) * discWeight
    }

    private fun movePriority(state: ReversiState, action: ReversiAction): Int = when (action) {
        is ReversiAction.Place -> POSITION_TABLE[action.cell]
        ReversiAction.Pass -> 0
    }

    private fun aiSeed(state: ReversiState): Long {
        var value = state.match.seed xor
            (state.currentPlayerId.toLong() shl 56) xor
            (state.match.strength.ordinal.toLong() shl 48)
        state.board.forEachIndexed { index, disc ->
            val discCode = (disc.ordinal + 1).toLong()
            value = (value xor (discCode shl ((index and 7) * 8))) * SEED_MIX_MULTIPLIER
        }
        return value xor state.board.count { it != ReversiDisc.EMPTY }.toLong()
    }

    private fun discFor(playerId: Int): ReversiDisc =
        if (playerId == HUMAN.id) ReversiDisc.BLACK else ReversiDisc.WHITE

    private fun player(playerId: Int): MatchPlayer = if (playerId == HUMAN.id) HUMAN else COMPUTER

    private fun opposite(disc: ReversiDisc): ReversiDisc =
        if (disc == ReversiDisc.BLACK) ReversiDisc.WHITE else ReversiDisc.BLACK

    private fun indexOf(row: Int, column: Int): Int = row * BOARD_SIZE + column

    private val DIRECTIONS = listOf(
        -1 to -1,
        -1 to 0,
        -1 to 1,
        0 to -1,
        0 to 1,
        1 to -1,
        1 to 0,
        1 to 1,
    )

    private val HUMAN = MatchPlayer(0, isHuman = true)
    private val COMPUTER = MatchPlayer(1, isHuman = false)

    private val CORNER_CELLS = listOf(0, 7, 56, 63)

    /** Standard Reversi square values: corners anchor discs; corner-adjacent squares are risky. */
    private val POSITION_TABLE = intArrayOf(
        120, -20, 20, 5, 5, 20, -20, 120,
        -20, -40, -5, -5, -5, -5, -40, -20,
        20, -5, 15, 3, 3, 15, -5, 20,
        5, -5, 3, 3, 3, 3, -5, 5,
        5, -5, 3, 3, 3, 3, -5, 5,
        20, -5, 15, 3, 3, 15, -5, 20,
        -20, -40, -5, -5, -5, -5, -40, -20,
        120, -20, 20, 5, 5, 20, -20, 120,
    )

    private const val MOBILITY_WEIGHT = 8
    private const val CORNER_WEIGHT = 24
    private const val SEED_MIX_MULTIPLIER = -7046029254386353131L

    private const val MAGIC = 0x52565253
}
