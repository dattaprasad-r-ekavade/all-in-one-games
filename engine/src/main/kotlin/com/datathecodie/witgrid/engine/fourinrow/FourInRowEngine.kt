package com.datathecodie.witgrid.engine.fourinrow

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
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
) {
    internal var knownOutcome: MatchOutcome? = null
}

sealed interface FourInRowAction {
    val column: Int

    data class Drop(override val column: Int) : FourInRowAction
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
    private val lineDirections = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)

    private val search = AlphaBeta(
        engine = this,
        evaluate = ::evaluatePosition,
        movePriority = { _, action -> -kotlin.math.abs(action.column - COLUMNS / 2) },
    )

    override val id = "fourinrow"

    override fun newMatch(seed: Long, strength: Pack): FourInRowMatch = FourInRowMatch(seed, strength)

    override fun initialState(match: FourInRowMatch): FourInRowState =
        FourInRowState(match, List(CELL_COUNT) { EMPTY }, seats.first()).apply {
            knownOutcome = MatchOutcome.ONGOING
        }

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
        require(action.column in 0 until COLUMNS) { "Illegal action: $action" }
        require(state.cells[columnIndex(action.column, ROWS - 1)] == EMPTY) { "Illegal action: $action" }
        val row = (0 until ROWS).first { state.cells[columnIndex(action.column, it)] == EMPTY }
        val cells = state.cells.toMutableList()
        val index = columnIndex(action.column, row)
        cells[index] = state.turn.id
        val nextCells = cells.toList()
        val nextOutcome = when {
            hasFourThroughCell(nextCells, state.turn.id, action.column, row) ->
                if (state.turn.isHuman) MatchOutcome.WIN else MatchOutcome.LOSS
            nextCells.none { it == EMPTY } -> MatchOutcome.DRAW
            else -> MatchOutcome.ONGOING
        }
        return FourInRowState(state.match, nextCells, seats[1 - state.turn.id]).apply {
            knownOutcome = nextOutcome
        }
    }

    override fun outcome(state: FourInRowState): MatchOutcome =
        state.knownOutcome ?: calculateOutcome(state.cells)

    private fun calculateOutcome(cells: List<Int>): MatchOutcome {
        val humanWon = hasFour(cells, seats[0].id)
        val computerWon = hasFour(cells, seats[1].id)
        check(!(humanWon && computerWon)) { "Both players cannot win in one position" }
        return when {
            humanWon -> MatchOutcome.WIN
            computerWon -> MatchOutcome.LOSS
            cells.none { it == EMPTY } -> MatchOutcome.DRAW
            else -> MatchOutcome.ONGOING
        }
    }

    /** Chooses a deterministic, budget-limited move using the match seed and move count. */
    override fun computerAction(state: FourInRowState, strength: Pack): FourInRowAction? {
        val moveCount = state.cells.count { it != EMPTY }.toLong()
        return search.chooseAction(state, AiStrength.forPack(strength), state.match.seed xor moveCount)
    }

    override fun hintAction(state: FourInRowState): FourInRowAction? =
        if (sideToMove(state)?.isHuman == true) computerAction(state, Pack.EXPERT) else null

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

    private fun hasFourThroughCell(cells: List<Int>, player: Int, column: Int, row: Int): Boolean {
        return lineDirections.any { (columnStep, rowStep) ->
            1 + countInDirection(cells, player, column, row, columnStep, rowStep) +
                countInDirection(cells, player, column, row, -columnStep, -rowStep) >= 4
        }
    }

    private fun countInDirection(
        cells: List<Int>,
        player: Int,
        column: Int,
        row: Int,
        columnStep: Int,
        rowStep: Int,
    ): Int {
        var count = 0
        var nextColumn = column + columnStep
        var nextRow = row + rowStep
        while (nextColumn in 0 until COLUMNS && nextRow in 0 until ROWS &&
            cells[columnIndex(nextColumn, nextRow)] == player
        ) {
            count++
            nextColumn += columnStep
            nextRow += rowStep
        }
        return count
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

    private fun evaluatePosition(state: FourInRowState, player: MatchPlayer): Int {
        val opponentId = seats.single { it.id != player.id }.id
        var score = 0
        for (row in 0 until ROWS) {
            for (column in 0 until COLUMNS) {
                if (column == COLUMNS / 2) {
                    when (state.cells[columnIndex(column, row)]) {
                        player.id -> score += CENTER_WEIGHT
                        opponentId -> score -= CENTER_WEIGHT
                    }
                }
                score += windowScore(state.cells, player.id, opponentId, column, row, 1, 0)
                score += windowScore(state.cells, player.id, opponentId, column, row, 0, 1)
                score += windowScore(state.cells, player.id, opponentId, column, row, 1, 1)
                score += windowScore(state.cells, player.id, opponentId, column, row, 1, -1)
            }
        }
        return score
    }

    private fun windowScore(
        cells: List<Int>,
        playerId: Int,
        opponentId: Int,
        column: Int,
        row: Int,
        columnStep: Int,
        rowStep: Int,
    ): Int {
        var playerCount = 0
        var opponentCount = 0
        repeat(4) { offset ->
            val nextColumn = column + columnStep * offset
            val nextRow = row + rowStep * offset
            if (nextColumn !in 0 until COLUMNS || nextRow !in 0 until ROWS) return 0
            when (cells[columnIndex(nextColumn, nextRow)]) {
                playerId -> playerCount++
                opponentId -> opponentCount++
            }
        }
        if (playerCount > 0 && opponentCount > 0) return 0
        return when {
            playerCount == 3 -> THREE_IN_ROW_WEIGHT
            playerCount == 2 -> TWO_IN_ROW_WEIGHT
            playerCount == 1 -> ONE_IN_ROW_WEIGHT
            opponentCount == 3 -> -THREE_IN_ROW_WEIGHT
            opponentCount == 2 -> -TWO_IN_ROW_WEIGHT
            opponentCount == 1 -> -ONE_IN_ROW_WEIGHT
            else -> 0
        }
    }

    private fun columnIndex(column: Int, row: Int): Int = row * COLUMNS + column

    private const val CENTER_WEIGHT = 3
    private const val ONE_IN_ROW_WEIGHT = 1
    private const val TWO_IN_ROW_WEIGHT = 12
    private const val THREE_IN_ROW_WEIGHT = 120
}
