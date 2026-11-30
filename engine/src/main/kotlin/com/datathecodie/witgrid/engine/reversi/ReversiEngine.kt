package com.datathecodie.witgrid.engine.reversi

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** Standard 8 by 8 Reversi rules with black (human) moving first. */
object ReversiEngine : MatchEngine<ReversiMatch, ReversiState, ReversiAction> {
    override val id: String = "reversi"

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
        require(action in legalActions(state)) { "Action is not legal in this position" }
        val nextPlayerId = 1 - state.currentPlayerId
        return when (action) {
            is ReversiAction.Place -> {
                val playerDisc = discFor(state.currentPlayerId)
                val flips = flippedCells(state.board, action.cell, playerDisc)
                val board = state.board.toMutableList()
                board[action.cell] = playerDisc
                flips.forEach { board[it] = playerDisc }
                ReversiState(state.match, board.toList(), nextPlayerId)
            }

            ReversiAction.Pass -> ReversiState(state.match, state.board.toList(), nextPlayerId)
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

    /** Baseline legal choice until the lane's x2 card supplies the F3 strength search. */
    override fun computerAction(state: ReversiState, strength: Pack): ReversiAction? =
        legalActions(state).firstOrNull()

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
                when (board[nextIndex]) {
                    opponent -> ray += nextIndex
                    disc -> {
                        if (ray.isNotEmpty()) result += ray
                        break
                    }

                    ReversiDisc.EMPTY -> break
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

    private const val MAGIC = 0x52565253
}
