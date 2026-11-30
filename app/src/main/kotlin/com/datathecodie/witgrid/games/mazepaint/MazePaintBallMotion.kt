package com.datathecodie.witgrid.games.mazepaint

/**
 * Draw progress for the ball. A new destination starts at 0 so the first frame stays on the
 * previous cell instead of flashing at the end of the move. Reduced motion starts at the destination.
 */
internal object MazePaintBallMotion {
    fun openingProgress(fromCell: Int, toCell: Int, reduceMotion: Boolean): Float =
        if (fromCell != toCell && !reduceMotion) 0f else 1f

    /** Column and row, in cell units, of the ball center between [fromCell] and [toCell]. */
    fun center(fromCell: Int, toCell: Int, width: Int, progress: Float): Pair<Float, Float> {
        require(width > 0) { "Maze width must be positive" }
        val fromColumn = fromCell % width
        val fromRow = fromCell / width
        val toColumn = toCell % width
        val toRow = toCell / width
        val column = fromColumn + (toColumn - fromColumn) * progress
        val row = fromRow + (toRow - fromRow) * progress
        return column to row
    }
}
