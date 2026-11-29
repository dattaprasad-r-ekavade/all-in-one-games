package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell

/**
 * Rectangular board geometry. Expert is 16x24, so this cannot use square [com.datathecodie.witgrid.engine.core.Grid].
 * Neighbour order matches [com.datathecodie.witgrid.engine.core.Grid.neighbours] on a square board.
 */
data class MinesweeperBoard(val rows: Int, val columns: Int) {
    init {
        require(rows in 1..256) { "Row count out of range" }
        require(columns in 1..256) { "Column count out of range" }
    }

    val cellCount: Int = rows * columns

    fun cell(row: Int, column: Int): Cell {
        require(row in 0 until rows && column in 0 until columns) { "Coordinates outside board" }
        return Cell(row * columns + column)
    }

    fun row(cell: Cell): Int {
        require(cell.index < cellCount) { "Cell outside board" }
        return cell.index / columns
    }

    fun column(cell: Cell): Int {
        require(cell.index < cellCount) { "Cell outside board" }
        return cell.index % columns
    }

    /** Returns up to eight touching cells, including diagonals, in row-major order, without wrap. */
    fun neighbours(cell: Cell): List<Cell> {
        val row = row(cell)
        val column = column(cell)
        val rowRange = maxOf(0, row - 1)..minOf(rows - 1, row + 1)
        val columnRange = maxOf(0, column - 1)..minOf(columns - 1, column + 1)
        return buildList {
            for (nextRow in rowRange) {
                for (nextColumn in columnRange) {
                    if (nextRow != row || nextColumn != column) {
                        add(cell(nextRow, nextColumn))
                    }
                }
            }
        }
    }
}
