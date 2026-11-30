package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Grid
import com.datathecodie.witgrid.engine.core.Pack
import java.util.ArrayList
import java.util.Collections

/** Immutable Shikaku clues and stored rectangle assignment. */
class ShikakuPuzzle(
    val id: String,
    val size: Int,
    clues: List<Int?>,
    solution: List<Int>,
    val pack: Pack,
    val storedGrade: String,
) {
    val grid: Grid = Grid(size)
    /** Clue areas in row-major order; null means the cell has no clue. */
    val clues: List<Int?> = immutableList(clues)
    /** Rectangle IDs in the same order as [clueCellIndices], one based. */
    val solution: List<Int> = immutableList(solution)
    /** Row-major locations of the clues; list position plus one is the rectangle ID. */
    val clueCellIndices: List<Int> = immutableList(this.clues.indices.filter { this.clues[it] != null })
    val rectangleCount: Int get() = clueCellIndices.size

    init {
        require(size in SHIKAKU_SUPPORTED_SIZES) { "Unsupported Shikaku board size: $size" }
        require(ShikakuPackBands.sizeForPack(pack) == size) { "Shikaku pack must match its board size" }
        require(this.clues.size == grid.cellCount) { "Shikaku needs one clue entry per cell" }
        require(this.solution.size == grid.cellCount) { "Shikaku solution needs one rectangle ID per cell" }
        require(this.clues.all { it == null || it in 1..grid.cellCount }) {
            "Shikaku clue areas must be between 1 and ${grid.cellCount}"
        }
        require(rectangleCount > 0) { "Shikaku puzzle needs at least one clue" }
        require(this.solution.all { it in 1..rectangleCount }) {
            "Shikaku solution IDs must be between 1 and $rectangleCount"
        }
        require(isSingleLineField(id)) { "Shikaku puzzle ID must be non-blank single-line text" }
        require(isSingleLineField(storedGrade)) { "Shikaku grade must be non-blank single-line text" }
    }

    override fun equals(other: Any?): Boolean = other is ShikakuPuzzle &&
        id == other.id && size == other.size && clues == other.clues && solution == other.solution &&
        pack == other.pack && storedGrade == other.storedGrade

    override fun hashCode(): Int = listOf(id, size, clues, solution, pack, storedGrade).hashCode()

    private fun isSingleLineField(value: String): Boolean =
        value.isNotBlank() && value.none { it == '|' || it == '\n' || it == '\r' }
}

internal val SHIKAKU_SUPPORTED_SIZES: Set<Int> = setOf(7, 10, 12, 15)

/** Standard Shikaku board sizes by difficulty pack. */
object ShikakuPackBands {
    fun sizeForPack(pack: Pack): Int = when (pack) {
        Pack.EASY -> 7
        Pack.MEDIUM -> 10
        Pack.HARD -> 12
        Pack.EXPERT -> 15
    }

    fun packForSize(size: Int): Pack = when (size) {
        7 -> Pack.EASY
        10 -> Pack.MEDIUM
        12 -> Pack.HARD
        15 -> Pack.EXPERT
        else -> throw IllegalArgumentException("Unsupported Shikaku board size: $size")
    }
}

private fun <T> immutableList(values: List<T>): List<T> =
    Collections.unmodifiableList(ArrayList(values))
