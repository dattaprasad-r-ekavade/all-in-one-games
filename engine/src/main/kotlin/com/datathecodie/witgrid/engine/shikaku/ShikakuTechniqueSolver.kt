package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.RawEnglish
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Technique
import java.util.ArrayList
import java.util.Collections

/** Guess-free Shikaku deductions, deterministic hints, and technique grading. */
object ShikakuTechniqueSolver {
    /** Returns one deduction, or null for a solved, mistaken, or technique-stuck board. */
    fun nextStep(puzzle: ShikakuPuzzle, state: ShikakuState): HintStep? {
        require(state.puzzle == puzzle) { "Shikaku state belongs to a different puzzle" }
        if (ShikakuRules.mistakes(puzzle, state).isNotEmpty()) return null
        if (ShikakuRules.isSolved(puzzle, state)) return null

        val placements = fittingPlacements(puzzle, state)
        singleFittingRectangleStep(puzzle, state, placements)?.let { return it }
        cellReachabilityStep(puzzle, state, placements)?.let { return it }
        return placementOverlapStep(puzzle, state, placements)
    }

    /** Solves from the clues without guessing and returns the hardest technique and hint count. */
    fun grade(puzzle: ShikakuPuzzle): Grade {
        require(ShikakuRules.isValidSolution(puzzle)) {
            "Shikaku grading requires a valid stored solution"
        }
        require(ShikakuPackBands.sizeForPack(puzzle.pack) == puzzle.size) {
            "Shikaku pack must match its board size"
        }
        require(ShikakuRules.countSolutions(puzzle, limit = 2) == 1) {
            "Shikaku grading requires exactly one solution"
        }

        var state = ShikakuState.initial(puzzle)
        val visited = hashSetOf(state)
        var stepCount = 0
        var hardestTechnique: Technique? = null
        while (!ShikakuRules.isSolved(puzzle, state)) {
            val step = requireNotNull(nextStep(puzzle, state)) {
                "Shikaku puzzle is stuck with the supported techniques"
            }
            val nextState = step.moves.fold(state, ShikakuState::withMove)
            require(nextState != state && visited.add(nextState)) {
                "Shikaku hint sequence did not make unique progress"
            }
            state = nextState
            stepCount++
            if (hardestTechnique == null || step.technique.difficultyRank > hardestTechnique.difficultyRank) {
                hardestTechnique = step.technique
            }
        }
        return Grade(hardestTechnique, stepCount, puzzle.pack)
    }

    private fun singleFittingRectangleStep(
        puzzle: ShikakuPuzzle,
        state: ShikakuState,
        placementsByRectangle: List<List<Placement>>,
    ): HintStep? {
        for (rectangleIndex in placementsByRectangle.indices) {
            val candidates = placementsByRectangle[rectangleIndex]
            if (candidates.size != 1) continue
            val placement = candidates.single()
            val unfilledCells = placement.cells.filter { state.rectangleIds[it] == null }
            if (unfilledCells.isEmpty()) continue

            val rectangleId = rectangleIndex + 1
            val clueCell = puzzle.clueCellIndices[rectangleIndex]
            return HintStep(
                technique = ShikakuTechniques.SINGLE_FITTING_RECTANGLE,
                cells = immutableList((listOf(clueCell) + placement.cells).distinct().sorted().map(::Cell)),
                message = HintText(ShikakuHintKey.SINGLE, listOf(HintArg.Number(rectangleId))),
                moves = immutableList(unfilledCells.map { Move.SetDigit(Cell(it), rectangleId) }),
            )
        }
        return null
    }

    private fun cellReachabilityStep(
        puzzle: ShikakuPuzzle,
        state: ShikakuState,
        placementsByRectangle: List<List<Placement>>,
    ): HintStep? {
        for (cell in state.rectangleIds.indices) {
            if (state.rectangleIds[cell] != null) continue
            var onlyRectangleId = 0
            var hasMoreThanOneRectangle = false
            for ((rectangleIndex, placements) in placementsByRectangle.withIndex()) {
                for (placement in placements) {
                    if (cell !in placement.cells) continue
                    val rectangleId = rectangleIndex + 1
                    if (onlyRectangleId != 0 && onlyRectangleId != rectangleId) {
                        hasMoreThanOneRectangle = true
                        break
                    }
                    onlyRectangleId = rectangleId
                }
                if (hasMoreThanOneRectangle) break
            }
            if (onlyRectangleId == 0 || hasMoreThanOneRectangle) continue

            val clueCell = puzzle.clueCellIndices[onlyRectangleId - 1]
            return HintStep(
                technique = ShikakuTechniques.CELL_REACHABILITY,
                cells = immutableList(listOf(clueCell, cell).distinct().map(::Cell)),
                message = HintText(ShikakuHintKey.REACHABILITY, listOf(HintArg.Nested(HintText(RawEnglish(cellName(cell, puzzle.size)))), HintArg.Number(onlyRectangleId))),
                moves = immutableList(listOf(Move.SetDigit(Cell(cell), onlyRectangleId))),
            )
        }
        return null
    }

    private fun placementOverlapStep(
        puzzle: ShikakuPuzzle,
        state: ShikakuState,
        placementsByRectangle: List<List<Placement>>,
    ): HintStep? {
        for (rectangleIndex in placementsByRectangle.indices) {
            val candidates = placementsByRectangle[rectangleIndex]
            if (candidates.size < 2) continue
            val commonCells = candidates.first().cells.filter { cell ->
                state.rectangleIds[cell] == null &&
                    candidates.drop(1).all { cell in it.cells }
            }
            if (commonCells.isEmpty()) continue

            val rectangleId = rectangleIndex + 1
            val clueCell = puzzle.clueCellIndices[rectangleIndex]
            val evidenceCells = candidates.flatMap { it.cells }.distinct().sorted()
            val cell = commonCells.first()
            return HintStep(
                technique = ShikakuTechniques.PLACEMENT_OVERLAP,
                cells = immutableList((listOf(clueCell) + evidenceCells).distinct().sorted().map(::Cell)),
                message = HintText(
                    ShikakuHintKey.OVERLAP,
                    listOf(HintArg.Number(rectangleId), HintArg.Nested(HintText(RawEnglish(cellName(cell, puzzle.size))))),
                ),
                moves = immutableList(listOf(Move.SetDigit(Cell(cell), rectangleId))),
            )
        }
        return null
    }

    private fun fittingPlacements(puzzle: ShikakuPuzzle, state: ShikakuState): List<List<Placement>> {
        val size = puzzle.size
        val clueRectangleByCell = IntArray(puzzle.grid.cellCount)
        puzzle.clueCellIndices.forEachIndexed { index, cell -> clueRectangleByCell[cell] = index + 1 }
        return puzzle.clueCellIndices.mapIndexed { rectangleIndex, clueCell ->
            val rectangleId = rectangleIndex + 1
            val area = puzzle.clues[clueCell] ?: return@mapIndexed emptyList()
            val clueRow = clueCell / size
            val clueColumn = clueCell % size
            val placements = ArrayList<Placement>()

            for (height in 1..size) {
                if (area % height != 0) continue
                val width = area / height
                if (width > size) continue
                val firstRow = maxOf(0, clueRow - height + 1)
                val lastRow = minOf(clueRow, size - height)
                val firstColumn = maxOf(0, clueColumn - width + 1)
                val lastColumn = minOf(clueColumn, size - width)
                for (top in firstRow..lastRow) {
                    for (left in firstColumn..lastColumn) {
                        val cells = List(area) { offset ->
                            (top + offset / width) * size + left + offset % width
                        }
                        if (cells.any { cell ->
                                val otherClue = clueRectangleByCell[cell]
                                (otherClue != 0 && otherClue != rectangleId) ||
                                    (state.rectangleIds[cell] != null && state.rectangleIds[cell] != rectangleId)
                            }
                        ) {
                            continue
                        }
                        // A partial assignment already claims cells for this rectangle. A candidate
                        // that leaves any of them out is not a placement of that rectangle.
                        val coversAssigned = state.rectangleIds.indices.all { cell ->
                            state.rectangleIds[cell] != rectangleId || cell in cells
                        }
                        if (!coversAssigned) continue
                        placements.add(Placement(rectangleId, cells))
                    }
                }
            }
            immutableList(placements)
        }
    }

    private fun cellName(index: Int, size: Int): String = "r${index / size + 1}c${index % size + 1}"

    private fun <T> immutableList(values: List<T>): List<T> =
        Collections.unmodifiableList(ArrayList(values))

    private data class Placement(val rectangleId: Int, val cells: List<Int>)
}
