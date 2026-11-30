package com.datathecodie.witgrid.engine.sliding.spec

import kotlin.math.abs

// Independent parity rule for the sliding puzzle, written from the usual 15-puzzle
// argument rather than from the engine. Odd widths: solvable when the tile inversion
// count is even. Even widths: solvable when inversions plus the blank's row counted
// from the bottom (1-based) is odd. Goal boards (blank last) give 0 inversions and
// pass both rules.
internal fun inversionCount(tiles: List<Int>): Int {
    var count = 0
    for (first in tiles.indices) {
        for (second in first + 1 until tiles.size) {
            if (tiles[first] != 0 && tiles[second] != 0 && tiles[first] > tiles[second]) {
                count++
            }
        }
    }
    return count
}

internal fun isWinnableByParity(size: Int, tiles: List<Int>): Boolean {
    val inversions = inversionCount(tiles)
    if (size % 2 == 1) {
        return inversions % 2 == 0
    }
    val blankRowFromTop = tiles.indexOf(0) / size
    val blankRowFromBottom = size - blankRowFromTop
    return (inversions + blankRowFromBottom) % 2 == 1
}

internal fun isPermutationOfBoard(size: Int, tiles: List<Int>): Boolean =
    tiles.sorted() == (0 until size * size).toList()

// Two cells are neighbours when they share an edge (no diagonals).
internal fun shareEdge(size: Int, first: Int, second: Int): Boolean {
    val rowDistance = abs(first / size - second / size)
    val columnDistance = abs(first % size - second % size)
    return rowDistance + columnDistance == 1
}

// The solved board for a size: 1..n*n-1 in order, blank in the last cell.
internal fun goalBoard(size: Int): List<Int> = (1 until size * size).toList() + 0
