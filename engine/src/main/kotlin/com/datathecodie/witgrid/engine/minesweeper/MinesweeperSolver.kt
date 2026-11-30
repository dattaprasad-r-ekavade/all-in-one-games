package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import java.util.concurrent.ConcurrentHashMap

/**
 * Deterministic no-guess deduction solver and hint provider for Minesweeper.
 *
 * Uses three strictly sound deduction tiers from visible clues only:
 * 1. [DeductionTier.SINGLE_CLUE]: single clue saturation/clearing and global mine exhaustion.
 * 2. [DeductionTier.SUBSET]: pairwise overlap difference bounds and strict subset reduction.
 * 3. [DeductionTier.CSP]: connected-component backtracking, refutation probes, and global mine-count DP.
 */
object MinesweeperSolver {
    internal const val MAX_EXACT_COMPONENT_VARS = 24
    internal const val LOW_SEA_EXACT_THRESHOLD = 15
    internal const val MAX_COMPONENT_ENUM_NODES = 12_000
    internal const val PROBE_NODE_BUDGET = 2_500
    internal const val LOCAL_CLUSTER_MAX_VARS = 18
    internal const val LOCAL_CLUSTER_NODE_BUDGET = 4_000

    private val neighbourCache = ConcurrentHashMap<Long, Array<IntArray>>()

    /** Returns a guess-free winning action sequence from the initial deal, or null if stuck. */
    fun solve(puzzle: MinesweeperPuzzle): List<MinesweeperAction>? =
        solveDetailed(puzzle)?.actions

    /** Solves [puzzle] from its initial deal using deductions up to [maxTier]. */
    fun solveDetailed(
        puzzle: MinesweeperPuzzle,
        maxTier: DeductionTier = DeductionTier.CSP,
    ): MinesweeperSolveResult? =
        solveFromState(MinesweeperRules.deal(puzzle), maxTier)

    /** True when [puzzle] can be cleared from its initial deal without guessing. */
    fun isSolvable(puzzle: MinesweeperPuzzle): Boolean =
        solveDetailed(puzzle) != null

    /**
     * Returns one provably safe improving action from visible clues in [state], or null when won,
     * lost, or no guess-free safe move can be proved. Wrong player flags on provably safe cells
     * are cleared with [MinesweeperAction.Flag] before [MinesweeperAction.Reveal].
     */
    fun hintAction(puzzle: MinesweeperPuzzle, state: MinesweeperState): MinesweeperAction? {
        if (MinesweeperRules.isWon(state) || MinesweeperRules.isLost(state)) return null
        val board = state.puzzle.board
        val cellCount = board.cellCount
        val nbrs = neighboursArray(board)
        val revealed = BooleanArray(cellCount) { state.revealed[it] }
        val clues = IntArray(cellCount) { index ->
            if (revealed[index]) countAdjacentMines(nbrs[index], state.mines) else -1
        }
        val deduction = deduceVisible(
            board = board,
            mineCount = state.puzzle.mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
        ) ?: return null

        if (deduction.safeCells.isEmpty()) return null

        val safeLookup = BooleanArray(cellCount)
        for (cell in deduction.safeCells) {
            safeLookup[cell.index] = true
        }

        // Prefer unflagged safe cells that border the most other unrevealed deduced-safe cells so
        // zero-flood openings resolve early, breaking ties deterministically by cell index.
        var bestUnflagged: Cell? = null
        var bestScore = -1
        for (cell in deduction.safeCells) {
            if (state.flagged[cell.index]) continue
            var score = 0
            for (n in nbrs[cell.index]) {
                if (safeLookup[n]) score++
            }
            if (bestUnflagged == null ||
                score > bestScore ||
                (score == bestScore && cell.index < bestUnflagged.index)
            ) {
                bestUnflagged = cell
                bestScore = score
            }
        }
        if (bestUnflagged != null) {
            return MinesweeperAction.Reveal(bestUnflagged)
        }

        return deduction.safeCells
            .filter { state.flagged[it.index] }
            .minByOrNull { it.index }
            ?.let { MinesweeperAction.Flag(it) }
    }

    internal fun solveFromState(
        initialState: MinesweeperState,
        maxTier: DeductionTier = DeductionTier.CSP,
    ): MinesweeperSolveResult? {
        if (MinesweeperRules.isLost(initialState)) return null
        val puzzle = initialState.puzzle
        val board = puzzle.board
        val cellCount = board.cellCount
        val nbrs = neighboursArray(board)

        val mines = BooleanArray(cellCount) { initialState.mines[it] }
        val revealed = BooleanArray(cellCount) { initialState.revealed[it] }
        val flagged = BooleanArray(cellCount) { initialState.flagged[it] }
        val clues = IntArray(cellCount) { index ->
            if (revealed[index]) countAdjacentMines(nbrs[index], mines) else -1
        }

        var remainingSafe = 0
        for (i in 0 until cellCount) {
            if (!mines[i] && !revealed[i]) remainingSafe++
        }
        if (remainingSafe == 0) {
            return MinesweeperSolveResult(emptyList(), 0, null)
        }

        val actions = ArrayList<MinesweeperAction>()
        var hardestTier: DeductionTier? = null
        val queue = ArrayDeque<Int>()

        while (remainingSafe > 0) {
            val deduction = deduceVisible(
                board = board,
                mineCount = puzzle.mineCount,
                revealed = revealed,
                revealedClues = clues,
                maxTier = maxTier,
            ) ?: return null

            if (deduction.safeCells.isEmpty()) return null

            val stepTier = deduction.hardestTier
            if (stepTier != null && (hardestTier == null || stepTier.ordinal > hardestTier.ordinal)) {
                hardestTier = stepTier
            }

            for (cell in deduction.safeCells) {
                val startIndex = cell.index
                check(!mines[startIndex]) {
                    "Solver deduced mine cell $startIndex as safe"
                }
                if (revealed[startIndex]) continue
                if (flagged[startIndex]) {
                    flagged[startIndex] = false
                    actions.add(MinesweeperAction.Flag(cell))
                }
                actions.add(MinesweeperAction.Reveal(cell))
                revealed[startIndex] = true
                val startClue = countAdjacentMines(nbrs[startIndex], mines)
                clues[startIndex] = startClue
                remainingSafe--

                if (startClue == 0) {
                    queue.addLast(startIndex)
                    while (queue.isNotEmpty()) {
                        val current = queue.removeFirst()
                        if (clues[current] != 0) continue
                        for (n in nbrs[current]) {
                            if (revealed[n] || flagged[n] || mines[n]) continue
                            revealed[n] = true
                            val neighbourClue = countAdjacentMines(nbrs[n], mines)
                            clues[n] = neighbourClue
                            remainingSafe--
                            if (neighbourClue == 0) {
                                queue.addLast(n)
                            }
                        }
                    }
                }
            }
        }

        return MinesweeperSolveResult(
            actions = actions.toList(),
            stepCount = actions.size,
            hardestTier = hardestTier,
        )
    }

    /**
     * Runs deterministic sound deductions using ONLY [board], [mineCount], [revealed], and
     * [revealedClues] (which must be `-1` for unrevealed cells). Never inspects mines or flags.
     */
    internal fun deduceVisible(
        board: MinesweeperBoard,
        mineCount: Int,
        revealed: BooleanArray,
        revealedClues: IntArray,
        maxTier: DeductionTier = DeductionTier.CSP,
        maxExactComponentVars: Int = MAX_EXACT_COMPONENT_VARS,
        lowSeaExactThreshold: Int = LOW_SEA_EXACT_THRESHOLD,
        maxComponentEnumNodes: Int = MAX_COMPONENT_ENUM_NODES,
        probeNodeBudget: Int = PROBE_NODE_BUDGET,
        localClusterMaxVars: Int = LOCAL_CLUSTER_MAX_VARS,
        localClusterNodeBudget: Int = LOCAL_CLUSTER_NODE_BUDGET,
    ): DeductionResult? {
        val cellCount = board.cellCount
        require(revealed.size == cellCount) { "Revealed length mismatch" }
        require(revealedClues.size == cellCount) { "Clues length mismatch" }
        require(mineCount in 0..cellCount) { "Mine count out of range: $mineCount" }

        val nbrs = neighboursArray(board)
        val workspace = DeductionWorkspace(cellCount, mineCount, revealed)
        val constraints = buildInitialConstraints(
            cellCount = cellCount,
            revealed = revealed,
            revealedClues = revealedClues,
            neighbours = nbrs,
            status = workspace.status,
        ) ?: return null

        val limits = FrontierSearchLimits(
            maxExactComponentVars = maxExactComponentVars,
            lowSeaExactThreshold = lowSeaExactThreshold,
            maxComponentEnumNodes = maxComponentEnumNodes,
            probeNodeBudget = probeNodeBudget,
            localClusterMaxVars = localClusterMaxVars,
            localClusterNodeBudget = localClusterNodeBudget,
        )

        while (workspace.unknownCount > 0) {
            if (!applySingleClueTier(workspace, constraints)) return null
            if (workspace.safeCells.isNotEmpty() || workspace.unknownCount == 0) break

            if (maxTier.ordinal >= DeductionTier.SUBSET.ordinal && constraints.size >= 2) {
                when (applySubsetTier(workspace, constraints)) {
                    SubsetTierOutcome.CONTRADICTION -> return null
                    SubsetTierOutcome.CHANGED -> continue
                    SubsetTierOutcome.UNCHANGED -> Unit
                }
            }

            if (workspace.safeCells.isNotEmpty() || workspace.unknownCount == 0) break
            if (maxTier.ordinal < DeductionTier.CSP.ordinal || constraints.isEmpty()) break

            val cspProgress = runFrontierDeduction(workspace, constraints, limits) ?: return null
            if (!cspProgress) break
        }

        return workspace.toResult()
    }

    private fun neighboursArray(board: MinesweeperBoard): Array<IntArray> {
        val key = (board.rows.toLong() shl 32) or (board.columns.toLong() and 0xFFFF_FFFFL)
        return neighbourCache.computeIfAbsent(key) {
            Array(board.cellCount) { index ->
                board.neighbours(Cell(index)).map { it.index }.toIntArray()
            }
        }
    }

    private fun countAdjacentMines(neighbourIndices: IntArray, mines: List<Boolean>): Int {
        var count = 0
        for (index in neighbourIndices) {
            if (mines[index]) count++
        }
        return count
    }

    private fun countAdjacentMines(neighbourIndices: IntArray, mines: BooleanArray): Int {
        var count = 0
        for (index in neighbourIndices) {
            if (mines[index]) count++
        }
        return count
    }
}
