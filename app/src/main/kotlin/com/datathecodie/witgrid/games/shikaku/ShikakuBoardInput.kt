package com.datathecodie.witgrid.games.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.shikaku.ShikakuState

internal enum class ShikakuCellSpeech {
    CLUE,
    ASSIGNED,
    EMPTY,
}

/** TalkBack facts for one cell. Empty cells carry no rectangle id, so they cannot match a clue or an assignment. */
internal data class ShikakuCellSpeechLabel(
    val kind: ShikakuCellSpeech,
    val row: Int,
    val column: Int,
    val value: Int?,
)

/** Maps taps and corner-to-corner rectangle drags to absolute Shikaku assignments. */
internal object ShikakuBoardInput {
    fun tapMoves(state: ShikakuState, cell: Cell, rectangleId: Int): List<Move> {
        require(cell.index in state.rectangleIds.indices) { "Cell outside Shikaku board" }
        require(rectangleId in 1..state.puzzle.rectangleCount) { "Invalid Shikaku rectangle ID" }
        if (cell.index in state.puzzle.clueCellIndices || state.rectangleIds[cell.index] == rectangleId) {
            return emptyList()
        }
        if (state.rectangleIds[cell.index] != null) return emptyList()
        return listOf(Move.SetDigit(cell, rectangleId))
    }

    /**
     * A drag whose box holds exactly one clue selects that clue.
     * Any other box keeps [selectedRectangleId].
     */
    fun dragRectangleId(state: ShikakuState, path: List<Cell>, selectedRectangleId: Int): Int {
        if (path.isEmpty() || path.any { it.index !in state.rectangleIds.indices }) {
            return selectedRectangleId
        }
        val size = state.puzzle.size
        val rows = path.map { it.index / size }
        val columns = path.map { it.index % size }
        val top = rows.min()
        val bottom = rows.max()
        val left = columns.min()
        val right = columns.max()
        var onlyClueId = 0
        for (clueIndex in state.puzzle.clueCellIndices.indices) {
            val clueCell = state.puzzle.clueCellIndices[clueIndex]
            val row = clueCell / size
            val column = clueCell % size
            if (row !in top..bottom || column !in left..right) continue
            if (onlyClueId != 0) return selectedRectangleId
            onlyClueId = clueIndex + 1
        }
        return if (onlyClueId != 0) onlyClueId else selectedRectangleId
    }

    fun cellSpeech(state: ShikakuState, cell: Cell): ShikakuCellSpeechLabel {
        val row = cell.index / state.puzzle.size + 1
        val column = cell.index % state.puzzle.size + 1
        val clue = state.puzzle.clues[cell.index]
        val assigned = state.rectangleIds[cell.index]
        return when {
            clue != null -> ShikakuCellSpeechLabel(ShikakuCellSpeech.CLUE, row, column, clue)
            assigned != null -> ShikakuCellSpeechLabel(ShikakuCellSpeech.ASSIGNED, row, column, assigned)
            else -> ShikakuCellSpeechLabel(ShikakuCellSpeech.EMPTY, row, column, null)
        }
    }

    fun dragMoves(state: ShikakuState, path: List<Cell>, selectedRectangleId: Int): List<Move> {
        if (path.isEmpty()) return emptyList()
        require(path.all { it.index in state.rectangleIds.indices }) { "Drag cell outside Shikaku board" }
        val rectangleId = dragRectangleId(state, path, selectedRectangleId)
        require(rectangleId in 1..state.puzzle.rectangleCount) {
            "Invalid Shikaku rectangle ID"
        }

        val size = state.puzzle.size
        val rows = path.map { it.index / size }
        val columns = path.map { it.index % size }
        val top = rows.minOrNull() ?: return emptyList()
        val bottom = rows.maxOrNull() ?: return emptyList()
        val left = columns.minOrNull() ?: return emptyList()
        val right = columns.maxOrNull() ?: return emptyList()
        val area = (bottom - top + 1) * (right - left + 1)
        val clueCell = state.puzzle.clueCellIndices[rectangleId - 1]
        if (state.puzzle.clues[clueCell] != area) return emptyList()
        if (clueCell / size !in top..bottom || clueCell % size !in left..right) return emptyList()

        val cells = (top..bottom).flatMap { row -> (left..right).map { column -> row * size + column } }
        if (cells.any { cell ->
                val clueId = state.puzzle.clueCellIndices.indexOf(cell).takeIf { it >= 0 }?.plus(1)
                (clueId != null && clueId != rectangleId) ||
                    (state.rectangleIds[cell] != null && state.rectangleIds[cell] != rectangleId)
            }
        ) {
            return emptyList()
        }
        return cells.filter { state.rectangleIds[it] == null }
            .map { cell -> Move.SetDigit(Cell(cell), rectangleId) }
    }

    fun clearMoves(state: ShikakuState, cell: Cell): List<Move> {
        require(cell.index in state.rectangleIds.indices) { "Cell outside Shikaku board" }
        if (cell.index in state.puzzle.clueCellIndices || state.rectangleIds[cell.index] == null) {
            return emptyList()
        }
        return listOf(Move.SetDigit(cell, 0))
    }
}
