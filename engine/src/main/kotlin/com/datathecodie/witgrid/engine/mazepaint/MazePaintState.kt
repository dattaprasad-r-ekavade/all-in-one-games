package com.datathecodie.witgrid.engine.mazepaint

/** In-progress play; each successful roll paints every open cell the ball crosses. */
data class MazePaintState(
    val puzzle: MazePaintPuzzle,
    val ballCell: Int,
    val paintedCells: Set<Int>,
    val rollCount: Int,
)
