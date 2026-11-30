package com.datathecodie.witgrid.engine.wordsearch

/** Eight straight-line directions in row/column coordinates. */
enum class WordSearchDirection(val rowStep: Int, val columnStep: Int) {
    NORTH(-1, 0),
    NORTH_EAST(-1, 1),
    EAST(0, 1),
    SOUTH_EAST(1, 1),
    SOUTH(1, 0),
    SOUTH_WEST(1, -1),
    WEST(0, -1),
    NORTH_WEST(-1, -1);

    internal fun step(start: Int, distance: Int, width: Int, height: Int): Int? {
        val row = start / width + rowStep * distance
        val column = start % width + columnStep * distance
        if (row !in 0 until height || column !in 0 until width) return null
        return row * width + column
    }
}
