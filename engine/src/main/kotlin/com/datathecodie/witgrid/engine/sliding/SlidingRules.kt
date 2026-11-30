package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack

object SlidingRules {
    fun expectedSize(pack: Pack): Int = when (pack) {
        Pack.EASY -> 3
        Pack.MEDIUM -> 4
        Pack.HARD -> 5
        Pack.EXPERT -> 6
    }

    fun validateTiles(size: Int, tiles: List<Int>) {
        require(size in 2..6) { "Board size must be from 2 to 6" }
        val cellCount = size * size
        require(tiles.size == cellCount) { "Expected $cellCount tiles, got ${tiles.size}" }
        require(tiles.sorted() == (0 until cellCount).toList()) {
            "Tiles must contain every value from 0 to ${cellCount - 1} exactly once"
        }
    }

    /** Checks parity against the canonical goal with the empty cell in the bottom-right. */
    fun isSolvable(size: Int, tiles: List<Int>): Boolean {
        validateTiles(size, tiles)
        var inversions = 0
        for (first in tiles.indices) {
            if (tiles[first] == 0) continue
            for (second in first + 1 until tiles.size) {
                if (tiles[second] != 0 && tiles[first] > tiles[second]) inversions++
            }
        }
        if (size % 2 == 1) return inversions % 2 == 0
        val blankRowFromBottom = size - (tiles.indexOf(0) / size)
        return (inversions + blankRowFromBottom) % 2 == 1
    }

    fun applySlide(tiles: List<Int>, size: Int, action: SlideTile): List<Int> {
        validateTiles(size, tiles)
        val blank = tiles.indexOf(0)
        require(action.cell in tiles.indices) { "Tile cell is outside the board" }
        val rowDistance = kotlin.math.abs(action.cell / size - blank / size)
        val columnDistance = kotlin.math.abs(action.cell % size - blank % size)
        require(rowDistance + columnDistance == 1) { "Tile must be adjacent to the empty cell" }
        val next = tiles.toMutableList()
        next[blank] = next[action.cell]
        next[action.cell] = 0
        return next.toList()
    }

    /** Sum of row and column distances of every numbered tile from its goal cell. The blank is ignored. */
    fun manhattanDistance(size: Int, tiles: List<Int>): Int {
        validateTiles(size, tiles)
        return manhattanDistance(size, tiles.toIntArray())
    }

    internal fun manhattanDistance(size: Int, tiles: IntArray): Int {
        var distance = 0
        for (cell in tiles.indices) {
            val tile = tiles[cell]
            if (tile == 0) continue
            val goal = tile - 1
            val rowDelta = cell / size - goal / size
            val columnDelta = cell % size - goal % size
            distance += if (rowDelta < 0) -rowDelta else rowDelta
            distance += if (columnDelta < 0) -columnDelta else columnDelta
        }
        return distance
    }

    fun isWon(size: Int, tiles: List<Int>): Boolean {
        validateTiles(size, tiles)
        val finalTile = size * size - 1
        return tiles.indices.all { cell ->
            val expectedTile = if (cell == finalTile) 0 else cell + 1
            tiles[cell] == expectedTile
        }
    }
}
