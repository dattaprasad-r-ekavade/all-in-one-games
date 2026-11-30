package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Move
import java.util.ArrayList
import java.util.Collections

/** Immutable rectangle IDs entered by the player, tied to one puzzle. */
class ShikakuState(val puzzle: ShikakuPuzzle, rectangleIds: List<Int?>) {
    val rectangleIds: List<Int?> = Collections.unmodifiableList(ArrayList(rectangleIds))

    init {
        require(this.rectangleIds.size == puzzle.grid.cellCount) { "Shikaku state needs one entry per cell" }
        require(this.rectangleIds.all { it == null || it in 1..puzzle.rectangleCount }) {
            "Shikaku state contains an invalid rectangle ID"
        }
        puzzle.clueCellIndices.forEachIndexed { index, cell ->
            require(this.rectangleIds[cell] == index + 1) { "Shikaku state must retain every clue ID" }
        }
    }

    /** Applies an absolute rectangle assignment; zero clears a non-clue cell. */
    fun withMove(move: Move): ShikakuState {
        require(move.cell.index < puzzle.grid.cellCount) { "Move cell outside Shikaku puzzle" }
        require(move is Move.SetDigit) { "Shikaku supports rectangle ID moves only" }
        val cell = move.cell.index
        require(cell !in puzzle.clueCellIndices) { "Shikaku clues cannot be changed" }
        require(move.digit in 0..puzzle.rectangleCount) {
            "Shikaku rectangle ID must be between 0 and ${puzzle.rectangleCount}"
        }
        val updated = rectangleIds.toMutableList()
        updated[cell] = move.digit.takeIf { it != 0 }
        return ShikakuState(puzzle, updated)
    }

    override fun equals(other: Any?): Boolean =
        other is ShikakuState && puzzle == other.puzzle && rectangleIds == other.rectangleIds

    override fun hashCode(): Int = 31 * puzzle.hashCode() + rectangleIds.hashCode()

    companion object {
        fun initial(puzzle: ShikakuPuzzle): ShikakuState {
            val ids = MutableList<Int?>(puzzle.grid.cellCount) { null }
            puzzle.clueCellIndices.forEachIndexed { index, cell -> ids[cell] = index + 1 }
            return ShikakuState(puzzle, ids)
        }
    }
}
