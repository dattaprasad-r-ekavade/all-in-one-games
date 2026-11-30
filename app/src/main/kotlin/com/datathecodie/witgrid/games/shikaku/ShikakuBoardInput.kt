package com.datathecodie.witgrid.games.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.shikaku.ShikakuState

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

    fun dragMoves(state: ShikakuState, path: List<Cell>, selectedRectangleId: Int): List<Move> {
        require(selectedRectangleId in 1..state.puzzle.rectangleCount) {
            "Invalid Shikaku rectangle ID"
        }
        if (path.isEmpty()) return emptyList()
        require(path.all { it.index in state.rectangleIds.indices }) { "Drag cell outside Shikaku board" }

        val size = state.puzzle.size
        val rows = path.map { it.index / size }
        val columns = path.map { it.index % size }
        val top = rows.minOrNull() ?: return emptyList()
        val bottom = rows.maxOrNull() ?: return emptyList()
        val left = columns.minOrNull() ?: return emptyList()
        val right = columns.maxOrNull() ?: return emptyList()
        val area = (bottom - top + 1) * (right - left + 1)
        val clueCell = state.puzzle.clueCellIndices[selectedRectangleId - 1]
        if (state.puzzle.clues[clueCell] != area) return emptyList()
        if (clueCell / size !in top..bottom || clueCell % size !in left..right) return emptyList()

        val cells = (top..bottom).flatMap { row -> (left..right).map { column -> row * size + column } }
        if (cells.any { cell ->
                val clueId = state.puzzle.clueCellIndices.indexOf(cell).takeIf { it >= 0 }?.plus(1)
                (clueId != null && clueId != selectedRectangleId) ||
                    (state.rectangleIds[cell] != null && state.rectangleIds[cell] != selectedRectangleId)
            }
        ) {
            return emptyList()
        }
        return cells.filter { state.rectangleIds[it] == null }
            .map { cell -> Move.SetDigit(Cell(cell), selectedRectangleId) }
    }

    fun clearMoves(state: ShikakuState, cell: Cell): List<Move> {
        require(cell.index in state.rectangleIds.indices) { "Cell outside Shikaku board" }
        if (cell.index in state.puzzle.clueCellIndices || state.rectangleIds[cell.index] == null) {
            return emptyList()
        }
        return listOf(Move.SetDigit(cell, 0))
    }
}
