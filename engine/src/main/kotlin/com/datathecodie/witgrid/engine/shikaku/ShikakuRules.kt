package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell

/** Shikaku partition validation, player feedback, and capped independent solution counting. */
object ShikakuRules {
    /** A valid solution assigns each cell to one clue's contiguous clue-containing rectangle. */
    fun isValidSolution(puzzle: ShikakuPuzzle, rectangleIds: List<Int> = puzzle.solution): Boolean {
        val cellCount = puzzle.grid.cellCount
        if (rectangleIds.size != cellCount || rectangleIds.any { it !in 1..puzzle.rectangleCount }) return false
        if (puzzle.clueCellIndices.indices.any { clueIndex ->
                rectangleIds[puzzle.clueCellIndices[clueIndex]] != clueIndex + 1
            }
        ) return false
        val size = puzzle.size
        for (rectangleId in 1..puzzle.rectangleCount) {
            val clueCell = puzzle.clueCellIndices[rectangleId - 1]
            val area = puzzle.clues[clueCell] ?: return false
            var minRow = size
            var maxRow = -1
            var minColumn = size
            var maxColumn = -1
            var count = 0
            for (cell in rectangleIds.indices) {
                if (rectangleIds[cell] != rectangleId) continue
                count++
                val row = cell / size
                val column = cell % size
                minRow = minOf(minRow, row)
                maxRow = maxOf(maxRow, row)
                minColumn = minOf(minColumn, column)
                maxColumn = maxOf(maxColumn, column)
            }
            if (count != area || clueCell / size !in minRow..maxRow || clueCell % size !in minColumn..maxColumn) {
                return false
            }
            if ((maxRow - minRow + 1) * (maxColumn - minColumn + 1) != count) return false
            for (row in minRow..maxRow) {
                for (column in minColumn..maxColumn) {
                    if (rectangleIds[row * size + column] != rectangleId) return false
                }
            }
        }
        return true
    }

    /** Counts valid partitions up to [limit], independently of the stored solution. */
    fun countSolutions(puzzle: ShikakuPuzzle, limit: Int = 2): Int {
        require(limit > 0) { "Solution limit must be positive" }
        val size = puzzle.size
        val cellCount = puzzle.grid.cellCount
        val placementsByCell = Array(cellCount) { ArrayList<Placement>() }
        val clueIdByCell = IntArray(cellCount)
        puzzle.clueCellIndices.forEachIndexed { index, cell -> clueIdByCell[cell] = index + 1 }
        for (rectangleId in 1..puzzle.rectangleCount) {
            val clueCell = puzzle.clueCellIndices[rectangleId - 1]
            val area = puzzle.clues[clueCell] ?: return 0
            val clueRow = clueCell / size
            val clueColumn = clueCell % size
            for (height in 1..size) {
                if (area % height != 0) continue
                val width = area / height
                if (width > size) continue
                val firstRow = maxOf(0, clueRow - height + 1)
                val lastRow = minOf(clueRow, size - height)
                val firstColumn = maxOf(0, clueColumn - width + 1)
                val lastColumn = minOf(clueColumn, size - width)
                for (top in firstRow..lastRow) {
                    for (left in firstColumn..lastColumn) {
                        val cells = IntArray(area) { offset ->
                            (top + offset / width) * size + left + offset % width
                        }
                        if (cells.any { cell ->
                                clueIdByCell[cell] != 0 && clueIdByCell[cell] != rectangleId
                            }
                        ) continue
                        val placement = Placement(rectangleId, cells)
                        for (cell in cells) placementsByCell[cell].add(placement)
                    }
                }
            }
        }

        val covered = BooleanArray(cellCount)
        val usedClues = BooleanArray(puzzle.rectangleCount + 1)
        var count = 0

        fun search(coveredCount: Int) {
            if (count >= limit) return
            if (coveredCount == cellCount) {
                count++
                return
            }
            var bestCandidates: List<Placement>? = null
            for (cell in 0 until cellCount) {
                if (covered[cell]) continue
                val candidates = placementsByCell[cell].filter { placement ->
                    !usedClues[placement.rectangleId] && placement.cells.all { !covered[it] }
                }
                if (candidates.isEmpty()) return
                if (bestCandidates == null || candidates.size < bestCandidates.size) {
                    bestCandidates = candidates
                    if (candidates.size == 1) break
                }
            }
            for (placement in bestCandidates.orEmpty()) {
                usedClues[placement.rectangleId] = true
                placement.cells.forEach { covered[it] = true }
                search(coveredCount + placement.cells.size)
                placement.cells.forEach { covered[it] = false }
                usedClues[placement.rectangleId] = false
                if (count >= limit) return
            }
        }

        if (puzzle.clues.filterNotNull().sum() != cellCount) return 0
        search(0)
        return count
    }

    fun isSolved(puzzle: ShikakuPuzzle, state: ShikakuState): Boolean {
        require(state.puzzle == puzzle) { "Shikaku state belongs to a different puzzle" }
        if (state.rectangleIds.any { it == null }) return false
        return isValidSolution(puzzle, state.rectangleIds.filterNotNull())
    }

    /** Returns incorrect entered cells in row-major order; empty cells and clues are ignored. */
    fun mistakes(puzzle: ShikakuPuzzle, state: ShikakuState): List<Cell> {
        require(state.puzzle == puzzle) { "Shikaku state belongs to a different puzzle" }
        return state.rectangleIds.indices.filter { cell ->
            cell !in puzzle.clueCellIndices && state.rectangleIds[cell] != null &&
                state.rectangleIds[cell] != puzzle.solution[cell]
        }.map(::Cell)
    }

    private data class Placement(val rectangleId: Int, val cells: IntArray)
}
