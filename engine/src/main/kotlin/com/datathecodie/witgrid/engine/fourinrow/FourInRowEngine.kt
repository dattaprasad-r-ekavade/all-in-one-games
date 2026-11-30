package com.datathecodie.witgrid.engine.fourinrow

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

data class FourInRowMatch(val seed: Long, val strength: Pack)

data class FourInRowState(
    val match: FourInRowMatch,
    val cells: List<Int>,
    val turn: MatchPlayer,
)

sealed interface FourInRowAction {
    data class Drop(val column: Int) : FourInRowAction
}

/** Rules for a standard seven-column, six-row Four in a Row match. */
object FourInRowEngine : MatchEngine<FourInRowMatch, FourInRowState, FourInRowAction> {
    const val COLUMNS = 7
    const val ROWS = 6
    private const val CELL_COUNT = COLUMNS * ROWS
    private const val EMPTY = -1
    private const val MAGIC = 0x46524952

    private val seats = listOf(
        MatchPlayer(id = 0, isHuman = true),
        MatchPlayer(id = 1, isHuman = false),
    )

    override val id = "fourinrow"

    override fun newMatch(seed: Long, strength: Pack): FourInRowMatch = FourInRowMatch(seed, strength)

    override fun initialState(match: FourInRowMatch): FourInRowState =
        FourInRowState(match, List(CELL_COUNT) { EMPTY }, seats.first())

    override fun matchOf(state: FourInRowState): FourInRowMatch = state.match

    override fun players(match: FourInRowMatch): List<MatchPlayer> = seats

    override fun sideToMove(state: FourInRowState): MatchPlayer? =
        state.turn.takeIf { outcome(state) == MatchOutcome.ONGOING }

    override fun legalActions(state: FourInRowState): List<FourInRowAction> {
        if (outcome(state) != MatchOutcome.ONGOING) return emptyList()
        return (0 until COLUMNS)
            .filter { state.cells[columnIndex(it, ROWS - 1)] == EMPTY }
            .map { FourInRowAction.Drop(it) }
    }

    override fun applyAction(state: FourInRowState, action: FourInRowAction): FourInRowState {
        require(outcome(state) == MatchOutcome.ONGOING) { "The match has ended" }
        require(action in legalActions(state)) { "Illegal action: $action" }
        val row = (0 until ROWS).first { state.cells[columnIndex(action.column, it)] == EMPTY }
        val cells = state.cells.toMutableList()
        cells[columnIndex(action.column, row)] = state.turn.id
        return FourInRowState(state.match, cells.toList(), seats[1 - state.turn.id])
    }

    override fun outcome(state: FourInRowState): MatchOutcome {
        val humanWon = hasFour(state.cells, seats[0].id)
        val computerWon = hasFour(state.cells, seats[1].id)
        check(!(humanWon && computerWon)) { "Both players cannot win in one position" }
        return when {
            humanWon -> MatchOutcome.WIN
            computerWon -> MatchOutcome.LOSS
            state.cells.none { it == EMPTY } -> MatchOutcome.DRAW
            else -> MatchOutcome.ONGOING
        }
    }

    /** Until the lane's AI card lands, the fallback makes the first legal move. */
    override fun computerAction(state: FourInRowState, strength: Pack): FourInRowAction? =
        legalActions(state).firstOrNull()

    override fun encodeState(state: FourInRowState): ByteArray {
        validateState(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeUTF(state.match.strength.name)
            output.writeInt(state.turn.id)
            state.cells.forEach(output::writeByte)
        }
    }

    override fun decodeState(bytes: ByteArray): FourInRowState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val match = FourInRowMatch(input.readLong(), Pack.valueOf(input.readUTF()))
            val turnId = input.readInt()
            val cells = List(CELL_COUNT) { input.readByte().toInt() }
            val turn = seats.singleOrNull { it.id == turnId }
            val state = FourInRowState(match, cells, requireNotNull(turn) { "Invalid turn" })
            validateState(state)
            state
        }

    private fun validateState(state: FourInRowState) {
        require(state.cells.size == CELL_COUNT) { "Board must have $CELL_COUNT cells" }
        require(state.cells.all { it == EMPTY || it in seats.indices }) { "Invalid board cell" }
        require(seats.any { it == state.turn }) { "Invalid turn" }
        val humanWon = hasFour(state.cells, seats[0].id)
        val computerWon = hasFour(state.cells, seats[1].id)
        require(!(humanWon && computerWon)) { "Both players cannot win in one position" }
    }

    private fun hasFour(cells: List<Int>, player: Int): Boolean {
        for (row in 0 until ROWS) {
            for (column in 0 until COLUMNS) {
                if (cells[columnIndex(column, row)] != player) continue
                if (hasLine(cells, player, column, row, 1, 0) ||
                    hasLine(cells, player, column, row, 0, 1) ||
                    hasLine(cells, player, column, row, 1, 1) ||
                    hasLine(cells, player, column, row, 1, -1)
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun hasLine(
        cells: List<Int>,
        player: Int,
        column: Int,
        row: Int,
        columnStep: Int,
        rowStep: Int,
    ): Boolean {
        repeat(4) { offset ->
            val nextColumn = column + columnStep * offset
            val nextRow = row + rowStep * offset
            if (nextColumn !in 0 until COLUMNS || nextRow !in 0 until ROWS) return false
            if (cells[columnIndex(nextColumn, nextRow)] != player) return false
        }
        return true
    }

    private fun columnIndex(column: Int, row: Int): Int = row * COLUMNS + column
}
