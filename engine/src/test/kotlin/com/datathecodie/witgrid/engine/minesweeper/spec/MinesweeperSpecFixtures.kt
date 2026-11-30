package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperPuzzle
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState

/**
 * Hand-made Easy 8x8 board with 10 mines (index = row * 8 + column).
 * Layout: a full 3x3 block at rows 5-7, columns 5-7 (9 mines), plus row 4, column 7.
 * Every other cell is safe, so 64 - 10 = 54 safe cells.
 */
val easyFixtureMineIndices: Set<Int> = setOf(39, 45, 46, 47, 53, 54, 55, 61, 62, 63)

/**
 * Hand-made Expert 16x24 board with 80 mines (index = row * 24 + column).
 * Layout: row 12 columns 16-23, then every cell of rows 13-15. That is 8 + 72 = 80 mines.
 */
val expertFixtureMineIndices: Set<Int> = (304 until 384).toSet()

/** Puzzle with a fixed bank id; mines come from the seed at deal time, so hand boards use [specState]. */
fun specPuzzle(pack: Pack, opening: Cell = Cell(0), seed: Long = 1L): MinesweeperPuzzle =
    MinesweeperPuzzle(
        bankId = "spec-${pack.name.lowercase()}",
        pack = pack,
        difficulty = pack.name.lowercase(),
        seed = seed,
        opening = opening,
    )

/** Builds a state from explicit mine, revealed and flagged index sets. */
fun specState(
    puzzle: MinesweeperPuzzle,
    mineIndices: Set<Int>,
    revealedIndices: Set<Int> = emptySet(),
    flaggedIndices: Set<Int> = emptySet(),
    hitMine: Cell? = null,
): MinesweeperState {
    val cellCount = puzzle.cellCount
    return MinesweeperState(
        puzzle = puzzle,
        mines = List(cellCount) { it in mineIndices },
        revealed = List(cellCount) { it in revealedIndices },
        flagged = List(cellCount) { it in flaggedIndices },
        hitMine = hitMine,
    )
}

/** Indices of revealed cells in a state. */
fun revealedIndicesOf(state: MinesweeperState): Set<Int> =
    state.revealed.indices.filter { state.revealed[it] }.toSet()

/** Row-major index of a cell on the puzzle board. */
fun specIndex(puzzle: MinesweeperPuzzle, row: Int, column: Int): Int =
    puzzle.board.cell(row, column).index
