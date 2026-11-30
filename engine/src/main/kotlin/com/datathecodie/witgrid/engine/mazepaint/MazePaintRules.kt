package com.datathecodie.witgrid.engine.mazepaint

object MazePaintRules {
    fun isOpen(puzzle: MazePaintPuzzle, cell: Int): Boolean =
        cell in 0 until puzzle.width * puzzle.height && cell !in puzzle.wallCells

    fun roll(puzzle: MazePaintPuzzle, fromCell: Int, direction: MazePaintDirection): Int {
        require(isOpen(puzzle, fromCell)) { "Ball must be on an open cell" }
        var cell = fromCell
        while (true) {
            val next = nextCell(puzzle, cell, direction) ?: return cell
            if (!isOpen(puzzle, next)) return cell
            cell = next
        }
    }

    fun cellsAlongRoll(
        puzzle: MazePaintPuzzle,
        fromCell: Int,
        direction: MazePaintDirection,
    ): List<Int> {
        val destination = roll(puzzle, fromCell, direction)
        if (destination == fromCell) return emptyList()
        val cells = ArrayList<Int>()
        var cell = fromCell
        while (cell != destination) {
            cell = requireNotNull(nextCell(puzzle, cell, direction))
            cells += cell
        }
        return cells
    }

    fun isWon(puzzle: MazePaintPuzzle, paintedCells: Set<Int>): Boolean =
        paintedCells.containsAll(puzzle.openCells)

    private fun nextCell(
        puzzle: MazePaintPuzzle,
        cell: Int,
        direction: MazePaintDirection,
    ): Int? {
        val row = cell / puzzle.width
        val column = cell % puzzle.width
        return when (direction) {
            MazePaintDirection.UP -> if (row > 0) cell - puzzle.width else null
            MazePaintDirection.RIGHT -> if (column + 1 < puzzle.width) cell + 1 else null
            MazePaintDirection.DOWN -> if (row + 1 < puzzle.height) cell + puzzle.width else null
            MazePaintDirection.LEFT -> if (column > 0) cell - 1 else null
        }
    }
}
