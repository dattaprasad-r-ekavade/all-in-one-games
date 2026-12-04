package com.datathecodie.witgrid.engine.skyscrapers

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Technique
import java.util.ArrayList

/**
 * Deterministic, guess-free Skyscrapers deductions, hint selection and technique grading.
 */
object SkyscrapersTechniqueSolver {

    /**
     * Returns the easiest next deduction, or null when solved, mistaken or technique-stuck.
     */
    fun nextStep(puzzle: SkyscrapersPuzzle, state: SkyscrapersState): HintStep? {
        require(state.puzzle == puzzle) { "Skyscrapers state belongs to a different puzzle" }
        if (SkyscrapersRules.mistakes(puzzle, state).isNotEmpty()) return null
        if (SkyscrapersRules.isSolved(puzzle, state)) return null

        val size = puzzle.size

        // 1. Edge clues 1 and N direct placement
        findEdgeClueStep(puzzle, state)?.let { return it }

        // 2. Base candidate masks from Latin square exclusions
        val allDigitsMask = (1 shl size) - 1
        var candidates = IntArray(puzzle.grid.cellCount) { index ->
            if (state.digits[index] != null) {
                0
            } else {
                val row = index / size
                val col = index % size
                val used = usedInRow(state.digits, size, row) or usedInCol(state.digits, size, col)
                allDigitsMask and used.inv()
            }
        }
        if (candidates.indices.any { state.digits[it] == null && candidates[it] == 0 }) return null

        // 3. Direct singles from Latin square candidates
        forcedPlacement(puzzle, state.digits, candidates)?.let { forced ->
            return HintStep(
                technique = SkyscrapersTechniques.NAKED_SINGLE,
                cells = immutableList(listOf(Cell(forced.cell))),
                message = forced.directExplanation,
                moves = immutableList(listOf(Move.SetDigit(Cell(forced.cell), forced.digit))),
            )
        }
        hiddenPlacement(puzzle, state.digits, candidates)?.let { forced ->
            return HintStep(
                technique = SkyscrapersTechniques.HIDDEN_SINGLE,
                cells = immutableList(forced.evidenceCells.map(::Cell)),
                message = forced.directExplanation,
                moves = immutableList(listOf(Move.SetDigit(Cell(forced.cell), forced.digit))),
            )
        }

        // 4. Height bounds eliminations
        val deductions = ArrayList<CandidateReason>()
        val evidence = linkedSetOf<Int>()
        while (true) {
            val elimination = findHeightBoundsElimination(puzzle, state.digits, candidates)
                ?: return null
            val reduced = candidates.copyOf()
            elimination.removals.forEach { (index, mask) ->
                reduced[index] = reduced[index] and mask.inv()
            }
            if (reduced.contentEquals(candidates) ||
                reduced.indices.any { state.digits[it] == null && reduced[it] == 0 }
            ) {
                return null
            }
            candidates = reduced
            deductions += elimination.reason
            evidence += elimination.evidence

            val forced = forcedPlacement(puzzle, state.digits, candidates)
                ?: hiddenPlacement(puzzle, state.digits, candidates)
            if (forced != null) {
                val explanation = if (deductions.size == 1) {
                    HintText(
                        SkyscrapersHintKey.HEIGHT_FINAL_ONE,
                        listOf(
                            HintArg.Nested(deductions.first().capitalized),
                            HintArg.Nested(forced.conclusionFragment),
                        ),
                    )
                } else {
                    HintText(
                        SkyscrapersHintKey.HEIGHT_FINAL_MANY,
                        listOf(
                            HintArg.Nested(deductions.first().capitalized),
                            HintArg.Nested(joined(deductions.drop(1).map { it.reason }, SkyscrapersHintKey.LIST_SEMICOLON_AND)),
                            HintArg.Nested(forced.conclusionFragment),
                        ),
                    )
                }
                return HintStep(
                    technique = SkyscrapersTechniques.HEIGHT_BOUNDS,
                    cells = immutableList((evidence + forced.cell).distinct().map(::Cell)),
                    message = explanation,
                    moves = immutableList(listOf(Move.SetDigit(Cell(forced.cell), forced.digit))),
                )
            }
        }
    }

    /** Solves from the givens and returns the hardest technique and number of hint steps. */
    fun grade(puzzle: SkyscrapersPuzzle): Grade {
        require(SkyscrapersRules.isValidSolution(puzzle)) {
            "Skyscrapers grading requires a valid stored solution"
        }
        require(SkyscrapersRules.countSolutions(puzzle, limit = 2) == 1) {
            "Skyscrapers grading requires exactly one solution"
        }
        return requireNotNull(gradeUniquePuzzleOrNull(puzzle)) {
            "Skyscrapers puzzle is stuck with the supported techniques"
        }
    }

    /** Solves using hints until the puzzle is solved, returning the solved state and ordered steps. */
    fun solveWithHints(puzzle: SkyscrapersPuzzle): Pair<SkyscrapersState, List<HintStep>> {
        var state = SkyscrapersState.initial(puzzle)
        val steps = ArrayList<HintStep>()
        val visited = hashSetOf(state)
        while (!SkyscrapersRules.isSolved(puzzle, state)) {
            val step = requireNotNull(nextStep(puzzle, state)) {
                "Skyscrapers puzzle is stuck before solving"
            }
            steps.add(step)
            val nextState = step.moves.fold(state, SkyscrapersState::withMove)
            require(nextState != state && visited.add(nextState)) {
                "Skyscrapers hint sequence did not make progress"
            }
            state = nextState
        }
        return state to steps
    }

    /** Grades a puzzle whose stored solution and uniqueness have already been verified. */
    internal fun gradeUniquePuzzleOrNull(puzzle: SkyscrapersPuzzle): Grade? {
        var state = SkyscrapersState.initial(puzzle)
        var stepCount = 0
        var hardestTechnique: Technique? = null
        val visited = hashSetOf(state)
        while (!SkyscrapersRules.isSolved(puzzle, state)) {
            val step = nextStep(puzzle, state) ?: return null
            val nextState = step.moves.fold(state, SkyscrapersState::withMove)
            require(nextState != state && visited.add(nextState)) {
                "Skyscrapers hint sequence did not make unique progress"
            }
            state = nextState
            stepCount++
            if (hardestTechnique == null || step.technique.difficultyRank > hardestTechnique.difficultyRank) {
                hardestTechnique = step.technique
            }
        }
        return Grade(hardestTechnique, stepCount, SkyscrapersPackBands.packForSize(puzzle.size))
    }

    private fun findEdgeClueStep(puzzle: SkyscrapersPuzzle, state: SkyscrapersState): HintStep? {
        val size = puzzle.size

        // Top edge
        for (col in 0 until size) {
            val clue = puzzle.topClues[col] ?: continue
            if (clue == 1) {
                val index = col
                if (state.digits[index] == null) {
                    return directHint(
                        Cell(index),
                        size,
                        SkyscrapersTechniques.CLUE_1_AND_N,
                        edgeHint(1, SkyscrapersHintKey.TOP_EDGE, line(false, col + 1), index, size, size, true),
                    )
                }
            } else if (clue == size) {
                for (row in 0 until size) {
                    val index = row * size + col
                    val digit = row + 1
                    if (state.digits[index] == null) {
                        return directHint(
                            Cell(index),
                            digit,
                            SkyscrapersTechniques.CLUE_1_AND_N,
                            edgeHint(size, SkyscrapersHintKey.TOP_EDGE, line(false, col + 1), index, digit, size),
                        )
                    }
                }
            }
        }

        // Bottom edge
        for (col in 0 until size) {
            val clue = puzzle.bottomClues[col] ?: continue
            if (clue == 1) {
                val index = (size - 1) * size + col
                if (state.digits[index] == null) {
                    return directHint(
                        Cell(index),
                        size,
                        SkyscrapersTechniques.CLUE_1_AND_N,
                        edgeHint(1, SkyscrapersHintKey.BOTTOM_EDGE, line(false, col + 1), index, size, size, true),
                    )
                }
            } else if (clue == size) {
                for (dist in 0 until size) {
                    val row = size - 1 - dist
                    val index = row * size + col
                    val digit = dist + 1
                    if (state.digits[index] == null) {
                        return directHint(
                            Cell(index),
                            digit,
                            SkyscrapersTechniques.CLUE_1_AND_N,
                            edgeHint(size, SkyscrapersHintKey.BOTTOM_EDGE, line(false, col + 1), index, digit, size),
                        )
                    }
                }
            }
        }

        // Left edge
        for (row in 0 until size) {
            val clue = puzzle.leftClues[row] ?: continue
            if (clue == 1) {
                val index = row * size
                if (state.digits[index] == null) {
                    return directHint(
                        Cell(index),
                        size,
                        SkyscrapersTechniques.CLUE_1_AND_N,
                        edgeHint(1, SkyscrapersHintKey.LEFT_EDGE, line(true, row + 1), index, size, size, true),
                    )
                }
            } else if (clue == size) {
                for (col in 0 until size) {
                    val index = row * size + col
                    val digit = col + 1
                    if (state.digits[index] == null) {
                        return directHint(
                            Cell(index),
                            digit,
                            SkyscrapersTechniques.CLUE_1_AND_N,
                            edgeHint(size, SkyscrapersHintKey.LEFT_EDGE, line(true, row + 1), index, digit, size),
                        )
                    }
                }
            }
        }

        // Right edge
        for (row in 0 until size) {
            val clue = puzzle.rightClues[row] ?: continue
            if (clue == 1) {
                val index = row * size + size - 1
                if (state.digits[index] == null) {
                    return directHint(
                        Cell(index),
                        size,
                        SkyscrapersTechniques.CLUE_1_AND_N,
                        edgeHint(1, SkyscrapersHintKey.RIGHT_EDGE, line(true, row + 1), index, size, size, true),
                    )
                }
            } else if (clue == size) {
                for (dist in 0 until size) {
                    val col = size - 1 - dist
                    val index = row * size + col
                    val digit = dist + 1
                    if (state.digits[index] == null) {
                        return directHint(
                            Cell(index),
                            digit,
                            SkyscrapersTechniques.CLUE_1_AND_N,
                            edgeHint(size, SkyscrapersHintKey.RIGHT_EDGE, line(true, row + 1), index, digit, size),
                        )
                    }
                }
            }
        }

        return null
    }

    private fun directHint(
        cell: Cell,
        digit: Int,
        technique: Technique,
        message: HintText,
    ): HintStep = HintStep(
        technique = technique,
        cells = immutableList(listOf(cell)),
        message = message,
        moves = immutableList(listOf(Move.SetDigit(cell, digit))),
    )

    private fun forcedPlacement(
        puzzle: SkyscrapersPuzzle,
        digits: List<Int?>,
        candidates: IntArray,
    ): ForcedPlacement? {
        val size = puzzle.size
        for (index in candidates.indices) {
            if (digits[index] != null || Integer.bitCount(candidates[index]) != 1) continue
            val digit = Integer.numberOfTrailingZeros(candidates[index]) + 1
            return ForcedPlacement(
                cell = index,
                digit = digit,
                directExplanation = HintText(
                    SkyscrapersHintKey.NAKED_SINGLE,
                    listOf(HintArg.Number(digit), cell(index, size)),
                ),
                conclusionFragment = HintText(
                    SkyscrapersHintKey.CONCLUSION_FRAGMENT,
                    listOf(cell(index, size), HintArg.Number(digit)),
                ),
                evidenceCells = listOf(index),
            )
        }
        return null
    }

    private fun hiddenPlacement(
        puzzle: SkyscrapersPuzzle,
        digits: List<Int?>,
        candidates: IntArray,
    ): ForcedPlacement? {
        val size = puzzle.size
        for (unit in units(size)) {
            for (digit in 1..size) {
                val bit = 1 shl (digit - 1)
                val possible = unit.cells.filter { digits[it] == null && candidates[it] and bit != 0 }
                if (possible.size != 1) continue
                val index = possible.single()
                return ForcedPlacement(
                    cell = index,
                    digit = digit,
                    directExplanation = HintText(
                        SkyscrapersHintKey.HIDDEN_SINGLE,
                        listOf(HintArg.Number(digit), HintArg.Nested(unit.label), cell(index, size)),
                    ),
                    conclusionFragment = HintText(
                        SkyscrapersHintKey.HIDDEN_CONCLUSION_FRAGMENT,
                        listOf(cell(index, size), HintArg.Number(digit), HintArg.Nested(unit.label)),
                    ),
                    evidenceCells = unit.cells,
                )
            }
        }
        return null
    }

    private fun findHeightBoundsElimination(
        puzzle: SkyscrapersPuzzle,
        digits: List<Int?>,
        candidates: IntArray,
    ): CandidateElimination? {
        val size = puzzle.size
        val allDigitsMask = (1 shl size) - 1

        // 1. Static height bounds from outside clues: cell at distance i cannot exceed size - clue + i + 1
        for (col in 0 until size) {
            val clue = puzzle.topClues[col] ?: continue
            for (row in 0 until size) {
                val maxHeight = size - clue + row + 1
                if (maxHeight < size) {
                    val cell = row * size + col
                    if (digits[cell] == null) {
                        val maskAbove = allDigitsMask and ((1 shl maxHeight) - 1).inv()
                        val toRemove = candidates[cell] and maskAbove
                        if (toRemove != 0) {
                            return CandidateElimination(
                                removals = mapOf(cell to toRemove),
                                evidence = (0..row).map { it * size + col },
                                reason = heightReason(clue, SkyscrapersHintKey.TOP_EDGE, line(false, col + 1), cell, maxHeight, size),
                            )
                        }
                    }
                }
            }
        }

        for (col in 0 until size) {
            val clue = puzzle.bottomClues[col] ?: continue
            for (dist in 0 until size) {
                val row = size - 1 - dist
                val maxHeight = size - clue + dist + 1
                if (maxHeight < size) {
                    val cell = row * size + col
                    if (digits[cell] == null) {
                        val maskAbove = allDigitsMask and ((1 shl maxHeight) - 1).inv()
                        val toRemove = candidates[cell] and maskAbove
                        if (toRemove != 0) {
                            return CandidateElimination(
                                removals = mapOf(cell to toRemove),
                                evidence = (row until size).map { it * size + col },
                                reason = heightReason(clue, SkyscrapersHintKey.BOTTOM_EDGE, line(false, col + 1), cell, maxHeight, size),
                            )
                        }
                    }
                }
            }
        }

        for (row in 0 until size) {
            val clue = puzzle.leftClues[row] ?: continue
            for (col in 0 until size) {
                val maxHeight = size - clue + col + 1
                if (maxHeight < size) {
                    val cell = row * size + col
                    if (digits[cell] == null) {
                        val maskAbove = allDigitsMask and ((1 shl maxHeight) - 1).inv()
                        val toRemove = candidates[cell] and maskAbove
                        if (toRemove != 0) {
                            return CandidateElimination(
                                removals = mapOf(cell to toRemove),
                                evidence = (0..col).map { row * size + it },
                                reason = heightReason(clue, SkyscrapersHintKey.LEFT_EDGE, line(true, row + 1), cell, maxHeight, size),
                            )
                        }
                    }
                }
            }
        }

        for (row in 0 until size) {
            val clue = puzzle.rightClues[row] ?: continue
            for (dist in 0 until size) {
                val col = size - 1 - dist
                val maxHeight = size - clue + dist + 1
                if (maxHeight < size) {
                    val cell = row * size + col
                    if (digits[cell] == null) {
                        val maskAbove = allDigitsMask and ((1 shl maxHeight) - 1).inv()
                        val toRemove = candidates[cell] and maskAbove
                        if (toRemove != 0) {
                            return CandidateElimination(
                                removals = mapOf(cell to toRemove),
                                evidence = (col until size).map { row * size + it },
                                reason = heightReason(clue, SkyscrapersHintKey.RIGHT_EDGE, line(true, row + 1), cell, maxHeight, size),
                            )
                        }
                    }
                }
            }
        }

        // 2. Line visibility consistency across permutations
        val perms = PERMUTATIONS_BY_SIZE.getValue(size)

        // Rows
        for (r in 0 until size) {
            val leftClue = puzzle.leftClues[r]
            val rightClue = puzzle.rightClues[r]
            if (leftClue == null && rightClue == null) continue

            val combCell = IntArray(size)
            var anyMatch = false
            for (perm in perms) {
                var ok = true
                for (c in 0 until size) {
                    val cell = r * size + c
                    val d = perm[c]
                    val existing = digits[cell]
                    if (existing != null) {
                        if (existing != d) { ok = false; break }
                    } else {
                        if (candidates[cell] and (1 shl (d - 1)) == 0) { ok = false; break }
                    }
                }
                if (!ok) continue
                if (leftClue != null && countVisible(perm) != leftClue) continue
                if (rightClue != null && countVisibleReversed(perm) != rightClue) continue

                anyMatch = true
                for (c in 0 until size) {
                    combCell[c] = combCell[c] or (1 shl (perm[c] - 1))
                }
            }
            if (!anyMatch) return null

            val removals = mutableMapOf<Int, Int>()
            for (c in 0 until size) {
                val cell = r * size + c
                if (digits[cell] == null) {
                    val rem = candidates[cell] and combCell[c].inv()
                    if (rem != 0) {
                        removals[cell] = rem
                    }
                }
            }
            if (removals.isNotEmpty()) {
                return CandidateElimination(
                    removals = removals,
                    evidence = (0 until size).map { r * size + it },
                    reason = permutationReason(
                        removals, size, line(true, r + 1),
                        SkyscrapersHintKey.LEFT_EDGE, leftClue,
                        SkyscrapersHintKey.RIGHT_EDGE, rightClue,
                    ),
                )
            }
        }

        // Columns
        for (c in 0 until size) {
            val topClue = puzzle.topClues[c]
            val bottomClue = puzzle.bottomClues[c]
            if (topClue == null && bottomClue == null) continue

            val combCell = IntArray(size)
            var anyMatch = false
            for (perm in perms) {
                var ok = true
                for (r in 0 until size) {
                    val cell = r * size + c
                    val d = perm[r]
                    val existing = digits[cell]
                    if (existing != null) {
                        if (existing != d) { ok = false; break }
                    } else {
                        if (candidates[cell] and (1 shl (d - 1)) == 0) { ok = false; break }
                    }
                }
                if (!ok) continue
                if (topClue != null && countVisible(perm) != topClue) continue
                if (bottomClue != null && countVisibleReversed(perm) != bottomClue) continue

                anyMatch = true
                for (r in 0 until size) {
                    combCell[r] = combCell[r] or (1 shl (perm[r] - 1))
                }
            }
            if (!anyMatch) return null

            val removals = mutableMapOf<Int, Int>()
            for (r in 0 until size) {
                val cell = r * size + c
                if (digits[cell] == null) {
                    val rem = candidates[cell] and combCell[r].inv()
                    if (rem != 0) {
                        removals[cell] = rem
                    }
                }
            }
            if (removals.isNotEmpty()) {
                return CandidateElimination(
                    removals = removals,
                    evidence = (0 until size).map { it * size + c },
                    reason = permutationReason(
                        removals, size, line(false, c + 1),
                        SkyscrapersHintKey.TOP_EDGE, topClue,
                        SkyscrapersHintKey.BOTTOM_EDGE, bottomClue,
                    ),
                )
            }
        }

        return null
    }

    private fun permutationReason(
        removals: Map<Int, Int>,
        size: Int,
        line: HintText,
        firstEdge: SkyscrapersHintKey,
        firstClue: Int?,
        secondEdge: SkyscrapersHintKey,
        secondClue: Int?,
    ): CandidateReason {
        val clues = listOfNotNull(
            firstClue?.let { clueLabel(firstEdge, it) },
            secondClue?.let { clueLabel(secondEdge, it) },
        )
        val ruledOut = removals.entries.map { (cellIndex, mask) ->
            val heights = (1..size).filter { mask and (1 shl (it - 1)) != 0 }
            HintText(
                SkyscrapersHintKey.RULED_OUT_HEIGHT,
                listOf(
                    HintArg.Nested(joined(heights.map(::numberText), SkyscrapersHintKey.HEIGHT_OR)),
                    cell(cellIndex, size),
                ),
            )
        }
        val arguments = listOf(
            HintArg.Nested(joined(clues, SkyscrapersHintKey.LIST_AND)),
            HintArg.Nested(line),
            HintArg.Nested(joined(ruledOut, SkyscrapersHintKey.LIST_COMMA)),
        )
        return CandidateReason(
            HintText(SkyscrapersHintKey.PERMUTATION_REASON, arguments),
            HintText(SkyscrapersHintKey.PERMUTATION_REASON_CAPITALIZED, arguments),
        )
    }

    private fun heightReason(
        clue: Int,
        edge: SkyscrapersHintKey,
        line: HintText,
        cellIndex: Int,
        maximumHeight: Int,
        size: Int,
    ): CandidateReason {
        val arguments = listOf(
            HintArg.Number(clue),
            HintArg.Nested(HintText(edge)),
            HintArg.Nested(line),
            cell(cellIndex, size),
            HintArg.Number(maximumHeight),
        )
        return CandidateReason(
            HintText(SkyscrapersHintKey.HEIGHT_CLUE_REASON, arguments),
            HintText(SkyscrapersHintKey.HEIGHT_CLUE_REASON_CAPITALIZED, arguments),
        )
    }

    private fun line(isRow: Boolean, number: Int): HintText = HintText(
        if (isRow) SkyscrapersHintKey.ROW_LABEL else SkyscrapersHintKey.COLUMN_LABEL,
        listOf(HintArg.Number(number)),
    )

    private fun numberText(number: Int): HintText = HintText(
        SkyscrapersHintKey.NUMBER,
        listOf(HintArg.Number(number)),
    )

    private fun joined(parts: List<HintText>, key: SkyscrapersHintKey): HintText {
        require(parts.isNotEmpty())
        return parts.reduce { left, right ->
            HintText(key, listOf(HintArg.Nested(left), HintArg.Nested(right)))
        }
    }

    private fun clueLabel(edge: SkyscrapersHintKey, clue: Int): HintText = HintText(
        SkyscrapersHintKey.CLUE_LABEL,
        listOf(HintArg.Nested(HintText(edge)), HintArg.Number(clue)),
    )

    private fun edgeHint(
        clue: Int,
        edge: SkyscrapersHintKey,
        line: HintText,
        cellIndex: Int,
        digit: Int,
        size: Int,
        buildingWord: Boolean = false,
    ): HintText = if (buildingWord) {
        HintText(
            SkyscrapersHintKey.EDGE_ONE,
            listOf(
                HintArg.Number(clue),
                HintArg.Nested(HintText(edge)),
                HintArg.Nested(line),
                cell(cellIndex, size),
                HintArg.Number(digit),
            ),
        )
    } else {
        HintText(
            SkyscrapersHintKey.EDGE_MAX,
            listOf(
                HintArg.Number(clue),
                HintArg.Nested(HintText(edge)),
                HintArg.Nested(line),
                cell(cellIndex, size),
                HintArg.Number(digit),
            ),
        )
    }

    private fun units(size: Int): List<SkyscrapersUnit> = buildList(2 * size) {
        for (row in 0 until size) {
            add(SkyscrapersUnit(line(true, row + 1), (0 until size).map { row * size + it }))
        }
        for (col in 0 until size) {
            add(SkyscrapersUnit(line(false, col + 1), (0 until size).map { it * size + col }))
        }
    }

    private fun usedInRow(digits: List<Int?>, size: Int, row: Int): Int =
        (0 until size).fold(0) { mask, col ->
            val digit = digits[row * size + col]
            if (digit == null) mask else mask or (1 shl (digit - 1))
        }

    private fun usedInCol(digits: List<Int?>, size: Int, col: Int): Int =
        (0 until size).fold(0) { mask, row ->
            val digit = digits[row * size + col]
            if (digit == null) mask else mask or (1 shl (digit - 1))
        }

    private fun countVisible(heights: IntArray): Int {
        var visibleCount = 0
        var maxHeight = 0
        for (height in heights) {
            if (height > maxHeight) {
                visibleCount++
                maxHeight = height
            }
        }
        return visibleCount
    }

    private fun countVisibleReversed(heights: IntArray): Int {
        var visibleCount = 0
        var maxHeight = 0
        for (i in heights.indices.reversed()) {
            val height = heights[i]
            if (height > maxHeight) {
                visibleCount++
                maxHeight = height
            }
        }
        return visibleCount
    }

    private fun cell(index: Int, size: Int): HintArg = HintArg.Nested(
        HintText(
            SkyscrapersHintKey.CELL_LABEL,
            listOf(HintArg.Number(index / size + 1), HintArg.Number(index % size + 1)),
        ),
    )

    private val PERMUTATIONS_BY_SIZE: Map<Int, List<IntArray>> =
        (4..7).associateWith { buildPermutations(it) }

    private fun buildPermutations(n: Int): List<IntArray> {
        val results = ArrayList<IntArray>()
        val current = IntArray(n)
        val used = BooleanArray(n + 1)
        fun backtrack(index: Int) {
            if (index == n) {
                results.add(current.clone())
                return
            }
            for (v in 1..n) {
                if (!used[v]) {
                    used[v] = true
                    current[index] = v
                    backtrack(index + 1)
                    used[v] = false
                }
            }
        }
        backtrack(0)
        return results
    }

    private data class ForcedPlacement(
        val cell: Int,
        val digit: Int,
        val directExplanation: HintText,
        val conclusionFragment: HintText,
        val evidenceCells: List<Int>,
    )

    private data class CandidateElimination(
        val removals: Map<Int, Int>,
        val evidence: List<Int>,
        val reason: CandidateReason,
    )

    private data class SkyscrapersUnit(val label: HintText, val cells: List<Int>)

    private data class CandidateReason(
        val reason: HintText,
        val capitalized: HintText = reason,
    )
}
