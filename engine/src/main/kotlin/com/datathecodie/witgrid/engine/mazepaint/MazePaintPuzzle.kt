package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.Pack

/** Immutable maze layout. Cell indices are row-major from the top-left corner. */
data class MazePaintPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val width: Int,
    val height: Int,
    val startCell: Int,
    val wallCells: Set<Int>,
) {
    init {
        require(width > 0 && height > 0) { "Maze dimensions must be positive" }
        require(width <= MAX_CELLS / height) { "Maze is too large" }
        require(startCell in 0 until width * height) { "Start cell is outside the maze" }
        require(wallCells.all { it in 0 until width * height }) { "Wall cell is outside the maze" }
        require(startCell !in wallCells) { "Start cell cannot be a wall" }
    }

    val openCells: Set<Int>
        get() = (0 until width * height).filterNot { it in wallCells }.toSet()

    companion object {
        const val MAX_CELLS = 1024
    }
}
