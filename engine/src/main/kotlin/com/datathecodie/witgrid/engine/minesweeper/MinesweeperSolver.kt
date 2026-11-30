package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import java.util.concurrent.ConcurrentHashMap

/** Deduction strength required to prove safe cells or mines on a Minesweeper board. */
enum class DeductionTier {
    SINGLE_CLUE,
    SUBSET,
    CSP,
}

/** One logical deduction produced from visible clues. */
data class DeductionStep(
    val cell: Cell,
    val isMine: Boolean,
    val tier: DeductionTier,
)

/** Visible-clue deductions reached without guessing. */
data class DeductionResult(
    val safeCells: List<Cell>,
    val mineCells: List<Cell>,
    val hardestTier: DeductionTier?,
    val steps: List<DeductionStep>,
)

/** Full no-guess solution trace from deal (or an arbitrary safe state) to win. */
data class MinesweeperSolveResult(
    val actions: List<MinesweeperAction>,
    val stepCount: Int,
    val hardestTier: DeductionTier?,
)

/**
 * Deterministic no-guess deduction solver and hint provider for Minesweeper.
 *
 * Uses three strictly sound deduction tiers from visible clues only:
 * 1. [DeductionTier.SINGLE_CLUE]: single clue saturation/clearing and global mine exhaustion.
 * 2. [DeductionTier.SUBSET]: pairwise overlap difference bounds and strict subset reduction.
 * 3. [DeductionTier.CSP]: connected-component backtracking, refutation probes, and global mine-count DP.
 */
object MinesweeperSolver {
    private const val STATUS_UNKNOWN = 0
    private const val STATUS_REVEALED = 1
    private const val STATUS_SAFE_DEDUCED = 2
    private const val STATUS_MINE_DEDUCED = 3

    private const val MAX_EXACT_COMPONENT_VARS = 24
    private const val LOW_SEA_EXACT_THRESHOLD = 15
    private const val MAX_COMPONENT_ENUM_NODES = 12_000
    private const val PROBE_NODE_BUDGET = 2_500
    private const val LOCAL_CLUSTER_MAX_VARS = 18
    private const val LOCAL_CLUSTER_NODE_BUDGET = 4_000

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
    ): DeductionResult? {
        val cellCount = board.cellCount
        require(revealed.size == cellCount) { "Revealed length mismatch" }
        require(revealedClues.size == cellCount) { "Clues length mismatch" }
        require(mineCount in 0..cellCount) { "Mine count out of range: $mineCount" }

        val nbrs = neighboursArray(board)
        val status = IntArray(cellCount)
        var unknownCount = 0
        for (i in 0 until cellCount) {
            if (revealed[i]) {
                status[i] = STATUS_REVEALED
            } else {
                status[i] = STATUS_UNKNOWN
                unknownCount++
            }
        }

        val safeCells = ArrayList<Cell>()
        val mineCells = ArrayList<Cell>()
        val steps = ArrayList<DeductionStep>()
        var hardestTier: DeductionTier? = null
        var deducedMineCount = 0

        fun recordHardest(tier: DeductionTier) {
            if (hardestTier == null || tier.ordinal > hardestTier!!.ordinal) {
                hardestTier = tier
            }
        }

        fun markSafe(cellIndex: Int, tier: DeductionTier): Boolean = when (status[cellIndex]) {
            STATUS_UNKNOWN -> {
                status[cellIndex] = STATUS_SAFE_DEDUCED
                unknownCount--
                val cell = Cell(cellIndex)
                safeCells.add(cell)
                steps.add(DeductionStep(cell, isMine = false, tier = tier))
                recordHardest(tier)
                true
            }
            STATUS_SAFE_DEDUCED, STATUS_REVEALED -> true
            else -> false
        }

        fun markMine(cellIndex: Int, tier: DeductionTier): Boolean = when (status[cellIndex]) {
            STATUS_UNKNOWN -> {
                status[cellIndex] = STATUS_MINE_DEDUCED
                unknownCount--
                deducedMineCount++
                val cell = Cell(cellIndex)
                mineCells.add(cell)
                steps.add(DeductionStep(cell, isMine = true, tier = tier))
                recordHardest(tier)
                true
            }
            STATUS_MINE_DEDUCED -> true
            else -> false
        }

        val constraints = ArrayList<MutableConstraint>()
        for (i in 0 until cellCount) {
            if (!revealed[i]) continue
            val clue = revealedClues[i]
            val hiddenNeighbours = IntArray(nbrs[i].size)
            var count = 0
            for (n in nbrs[i]) {
                if (status[n] == STATUS_UNKNOWN) {
                    hiddenNeighbours[count++] = n
                }
            }
            if (clue < 0 || clue > count) return null
            if (count > 0) {
                constraints.add(MutableConstraint(hiddenNeighbours.copyOf(count), clue))
            }
        }

        while (unknownCount > 0) {
            // Tier 1: Single-clue rules and global remaining-mine exhaustion.
            while (true) {
                var tier1Changed = false
                var writeIndex = 0
                for (readIndex in 0 until constraints.size) {
                    val c = constraints[readIndex]
                    val kept = IntArray(c.vars.size)
                    var keptCount = 0
                    var rem = c.rem
                    for (v in c.vars) {
                        when (status[v]) {
                            STATUS_UNKNOWN -> kept[keptCount++] = v
                            STATUS_MINE_DEDUCED -> rem--
                            STATUS_SAFE_DEDUCED, STATUS_REVEALED -> Unit
                        }
                    }
                    if (rem < 0 || rem > keptCount) return null
                    if (keptCount == 0) continue
                    if (rem == 0) {
                        for (k in 0 until keptCount) {
                            if (!markSafe(kept[k], DeductionTier.SINGLE_CLUE)) return null
                        }
                        tier1Changed = true
                        continue
                    }
                    if (rem == keptCount) {
                        for (k in 0 until keptCount) {
                            if (!markMine(kept[k], DeductionTier.SINGLE_CLUE)) return null
                        }
                        tier1Changed = true
                        continue
                    }
                    c.vars = if (keptCount == kept.size) kept else kept.copyOf(keptCount)
                    c.rem = rem
                    constraints[writeIndex++] = c
                }
                while (constraints.size > writeIndex) {
                    constraints.removeAt(constraints.lastIndex)
                }

                val remGlobal = mineCount - deducedMineCount
                if (remGlobal < 0 || remGlobal > unknownCount) return null
                if (unknownCount > 0) {
                    if (remGlobal == 0) {
                        for (i in 0 until cellCount) {
                            if (status[i] == STATUS_UNKNOWN) {
                                if (!markSafe(i, DeductionTier.SINGLE_CLUE)) return null
                                tier1Changed = true
                            }
                        }
                    } else if (remGlobal == unknownCount) {
                        for (i in 0 until cellCount) {
                            if (status[i] == STATUS_UNKNOWN) {
                                if (!markMine(i, DeductionTier.SINGLE_CLUE)) return null
                                tier1Changed = true
                            }
                        }
                    }
                }
                if (!tier1Changed) break
            }

            if (safeCells.isNotEmpty() || unknownCount == 0) break

            // Tier 2: Pairwise overlap bounds and strict subset subtraction.
            if (maxTier.ordinal >= DeductionTier.SUBSET.ordinal && constraints.size >= 2) {
                var tier2Changed = false
                val count = constraints.size
                val retired = BooleanArray(count)
                val mutated = BooleanArray(count)
                val byVar = Array<ArrayList<Int>?>(cellCount) { null }
                for (ci in 0 until count) {
                    for (v in constraints[ci].vars) {
                        var list = byVar[v]
                        if (list == null) {
                            list = ArrayList(4)
                            byVar[v] = list
                        }
                        list.add(ci)
                    }
                }
                val seenInPass = IntArray(count) { -1 }

                for (i in 0 until count) {
                    if (retired[i] || mutated[i]) continue
                    val a = constraints[i]
                    for (v in a.vars) {
                        val list = byVar[v] ?: continue
                        for (j in list) {
                            if (j <= i || retired[j] || mutated[j] || seenInPass[j] == i) continue
                            seenInPass[j] = i
                            if (retired[i] || mutated[i]) break
                            val b = constraints[j]

                            val aVars = a.vars
                            val bVars = b.vars
                            var pa = 0
                            var pb = 0
                            var onlyA = 0
                            var onlyB = 0
                            while (pa < aVars.size && pb < bVars.size) {
                                val va = aVars[pa]
                                val vb = bVars[pb]
                                when {
                                    va == vb -> { pa++; pb++ }
                                    va < vb -> { onlyA++; pa++ }
                                    else -> { onlyB++; pb++ }
                                }
                            }
                            onlyA += aVars.size - pa
                            onlyB += bVars.size - pb

                            if (onlyA == 0 && onlyB == 0) {
                                if (a.rem != b.rem) return null
                                retired[j] = true
                                continue
                            }

                            if (b.rem - a.rem == onlyB) {
                                val diffB = differenceSorted(bVars, aVars, onlyB)
                                val diffA = differenceSorted(aVars, bVars, onlyA)
                                for (cellIdx in diffB) {
                                    if (!markMine(cellIdx, DeductionTier.SUBSET)) return null
                                }
                                for (cellIdx in diffA) {
                                    if (!markSafe(cellIdx, DeductionTier.SUBSET)) return null
                                }
                                tier2Changed = true
                            } else if (a.rem - b.rem == onlyA) {
                                val diffA = differenceSorted(aVars, bVars, onlyA)
                                val diffB = differenceSorted(bVars, aVars, onlyB)
                                for (cellIdx in diffA) {
                                    if (!markMine(cellIdx, DeductionTier.SUBSET)) return null
                                }
                                for (cellIdx in diffB) {
                                    if (!markSafe(cellIdx, DeductionTier.SUBSET)) return null
                                }
                                tier2Changed = true
                            } else if (onlyA == 0) {
                                val newRem = b.rem - a.rem
                                if (newRem < 0 || newRem > onlyB) return null
                                b.vars = differenceSorted(bVars, aVars, onlyB)
                                b.rem = newRem
                                mutated[j] = true
                                tier2Changed = true
                            } else if (onlyB == 0) {
                                val newRem = a.rem - b.rem
                                if (newRem < 0 || newRem > onlyA) return null
                                a.vars = differenceSorted(aVars, bVars, onlyA)
                                a.rem = newRem
                                mutated[i] = true
                                tier2Changed = true
                            }
                        }
                        if (retired[i] || mutated[i]) break
                    }
                }

                var writeIndex = 0
                for (ci in 0 until count) {
                    if (!retired[ci]) {
                        constraints[writeIndex++] = constraints[ci]
                    }
                }
                while (constraints.size > writeIndex) {
                    constraints.removeAt(constraints.lastIndex)
                }

                if (tier2Changed) continue
            }

            if (safeCells.isNotEmpty() || unknownCount == 0) break

            // Tier 3: Connected-component CSP + global mine-count coupling.
            if (maxTier.ordinal < DeductionTier.CSP.ordinal || constraints.isEmpty()) break

            val remGlobal = mineCount - deducedMineCount
            val cspProgress = runCspTier(
                cellCount = cellCount,
                status = status,
                constraints = constraints,
                remGlobal = remGlobal,
                unknownCount = unknownCount,
                markSafe = { idx -> markSafe(idx, DeductionTier.CSP) },
                markMine = { idx -> markMine(idx, DeductionTier.CSP) },
            ) ?: return null

            if (!cspProgress) break
        }

        return DeductionResult(
            safeCells = safeCells.toList(),
            mineCells = mineCells.toList(),
            hardestTier = hardestTier,
            steps = steps.toList(),
        )
    }

    private fun runCspTier(
        cellCount: Int,
        status: IntArray,
        constraints: List<MutableConstraint>,
        remGlobal: Int,
        unknownCount: Int,
        markSafe: (Int) -> Boolean,
        markMine: (Int) -> Boolean,
    ): Boolean? {
        val boardToFrontier = IntArray(cellCount) { -1 }
        var numFrontier = 0
        val appearsInConstraint = BooleanArray(cellCount)
        for (c in constraints) {
            for (v in c.vars) {
                appearsInConstraint[v] = true
            }
        }
        for (i in 0 until cellCount) {
            if (appearsInConstraint[i]) {
                boardToFrontier[i] = numFrontier++
            }
        }
        val frontierToBoard = IntArray(numFrontier)
        for (i in 0 until cellCount) {
            val f = boardToFrontier[i]
            if (f >= 0) frontierToBoard[f] = i
        }
        val seaCount = unknownCount - numFrontier

        val fConstraints = Array(constraints.size) { ci ->
            val orig = constraints[ci]
            LocalConstraint(
                vars = IntArray(orig.vars.size) { k -> boardToFrontier[orig.vars[k]] },
                rem = orig.rem,
            )
        }
        val fVarConstraints = Array(numFrontier) { ArrayList<Int>(4) }
        for (ci in fConstraints.indices) {
            for (v in fConstraints[ci].vars) {
                fVarConstraints[v].add(ci)
            }
        }

        // Partition frontier variables into connected components deterministically.
        val visitedVar = BooleanArray(numFrontier)
        val visitedConstraint = BooleanArray(fConstraints.size)
        val components = ArrayList<FrontierComponent>()
        val bfsQueue = ArrayDeque<Int>()

        for (startVar in 0 until numFrontier) {
            if (visitedVar[startVar]) continue
            val compFrontierVars = ArrayList<Int>()
            val compConstraintIds = ArrayList<Int>()
            visitedVar[startVar] = true
            bfsQueue.addLast(startVar)
            while (bfsQueue.isNotEmpty()) {
                val fv = bfsQueue.removeFirst()
                compFrontierVars.add(fv)
                for (ci in fVarConstraints[fv]) {
                    if (visitedConstraint[ci]) continue
                    visitedConstraint[ci] = true
                    compConstraintIds.add(ci)
                    for (other in fConstraints[ci].vars) {
                        if (!visitedVar[other]) {
                            visitedVar[other] = true
                            bfsQueue.addLast(other)
                        }
                    }
                }
            }
            compFrontierVars.sort()
            compConstraintIds.sort()

            val n = compFrontierVars.size
            val localMap = IntArray(numFrontier) { -1 }
            val compBoardCells = IntArray(n) { idx ->
                val fv = compFrontierVars[idx]
                localMap[fv] = idx
                frontierToBoard[fv]
            }
            val compConstraints = Array(compConstraintIds.size) { k ->
                val fc = fConstraints[compConstraintIds[k]]
                LocalConstraint(
                    vars = IntArray(fc.vars.size) { idx -> localMap[fc.vars[idx]] },
                    rem = fc.rem,
                )
            }
            val compVarConstraints = Array(n) { ArrayList<Int>(4) }
            for (ci in compConstraints.indices) {
                for (u in compConstraints[ci].vars) {
                    compVarConstraints[u].add(ci)
                }
            }
            components.add(
                FrontierComponent(
                    boardCells = compBoardCells,
                    constraints = compConstraints,
                    varConstraints = Array(n) { u -> compVarConstraints[u].toIntArray() },
                ),
            )
        }

        val componentCount = components.size
        val solutions = ArrayList<ComponentSolveData>(componentCount)
        var allCompletedExact = true

        for (comp in components) {
            val n = comp.boardCells.size
            val seenZero = BooleanArray(n)
            val seenOne = BooleanArray(n)

            var exactData: ExactComponentResult? = null
            if (n <= MAX_EXACT_COMPONENT_VARS || seaCount <= LOW_SEA_EXACT_THRESHOLD) {
                val res = enumerateComponent(comp, remGlobal, seenZero, seenOne)
                if (!res.truncated) {
                    if (res.validCounts.none { it }) return null
                    exactData = res
                }
            }

            if (exactData == null) {
                allCompletedExact = false
                val forcedSafe = ArrayList<Int>()
                val forcedMine = ArrayList<Int>()
                val exactSingleMines = componentCount == 1 && seaCount == 0

                if (seenZero.none { it } && seenOne.none { it }) {
                    val witness0 = probeComponent(
                        comp = comp,
                        forceVar = -1,
                        forceVal = 0,
                        orderFrom = -1,
                        maxMines = remGlobal,
                        exactMines = exactSingleMines,
                        preferZeroFirst = true,
                        nodeBudget = PROBE_NODE_BUDGET,
                        seenZero = seenZero,
                        seenOne = seenOne,
                    )
                    if (witness0 == ProbeOutcome.UNSAT) return null
                    if (witness0 == ProbeOutcome.FOUND) {
                        probeComponent(
                            comp = comp,
                            forceVar = -1,
                            forceVal = 0,
                            orderFrom = -1,
                            maxMines = remGlobal,
                            exactMines = exactSingleMines,
                            preferZeroFirst = false,
                            nodeBudget = PROBE_NODE_BUDGET,
                            seenZero = seenZero,
                            seenOne = seenOne,
                        )
                    }
                }

                for (u in 0 until n) {
                    if (!seenOne[u]) {
                        val outcome = probeComponent(
                            comp = comp,
                            forceVar = u,
                            forceVal = 1,
                            orderFrom = u,
                            maxMines = remGlobal,
                            exactMines = exactSingleMines,
                            preferZeroFirst = true,
                            nodeBudget = PROBE_NODE_BUDGET,
                            seenZero = seenZero,
                            seenOne = seenOne,
                        )
                        when (outcome) {
                            ProbeOutcome.UNSAT -> {
                                forcedSafe.add(comp.boardCells[u])
                                continue
                            }
                            ProbeOutcome.TRUNCATED -> {
                                val localOutcome = probeLocalCluster(
                                    comp = comp,
                                    startVar = u,
                                    forceVal = 1,
                                    maxMines = remGlobal,
                                )
                                if (localOutcome == ProbeOutcome.UNSAT) {
                                    forcedSafe.add(comp.boardCells[u])
                                    continue
                                }
                            }
                            ProbeOutcome.FOUND -> Unit
                        }
                    }

                    if (!seenZero[u]) {
                        val outcome = probeComponent(
                            comp = comp,
                            forceVar = u,
                            forceVal = 0,
                            orderFrom = u,
                            maxMines = remGlobal,
                            exactMines = exactSingleMines,
                            preferZeroFirst = false,
                            nodeBudget = PROBE_NODE_BUDGET,
                            seenZero = seenZero,
                            seenOne = seenOne,
                        )
                        when (outcome) {
                            ProbeOutcome.UNSAT -> forcedMine.add(comp.boardCells[u])
                            ProbeOutcome.TRUNCATED -> {
                                val localOutcome = probeLocalCluster(
                                    comp = comp,
                                    startVar = u,
                                    forceVal = 0,
                                    maxMines = remGlobal,
                                )
                                if (localOutcome == ProbeOutcome.UNSAT) {
                                    forcedMine.add(comp.boardCells[u])
                                }
                            }
                            ProbeOutcome.FOUND -> Unit
                        }
                    }
                }

                solutions.add(ComponentSolveData(null, forcedSafe, forcedMine))
            } else {
                solutions.add(ComponentSolveData(exactData, emptyList(), emptyList()))
            }
        }

        var madeProgress = false

        if (allCompletedExact) {
            val prefix = Array(componentCount + 1) { BooleanArray(remGlobal + 1) }
            prefix[0][0] = true
            val validCountsLists = Array(componentCount) { t ->
                val vc = solutions[t].exact!!.validCounts
                val list = ArrayList<Int>()
                for (m in vc.indices) {
                    if (vc[m]) list.add(m)
                }
                list.toIntArray()
            }
            for (t in 0 until componentCount) {
                val counts = validCountsLists[t]
                for (s in 0..remGlobal) {
                    if (!prefix[t][s]) continue
                    for (m in counts) {
                        if (s + m <= remGlobal) {
                            prefix[t + 1][s + m] = true
                        }
                    }
                }
            }

            val suffixAfter = Array(componentCount + 1) { BooleanArray(remGlobal + 1) }
            suffixAfter[componentCount][0] = true
            for (t in componentCount - 1 downTo 0) {
                val counts = validCountsLists[t]
                for (s in 0..remGlobal) {
                    if (!suffixAfter[t + 1][s]) continue
                    for (m in counts) {
                        if (s + m <= remGlobal) {
                            suffixAfter[t][s + m] = true
                        }
                    }
                }
            }

            var anyGlobalValid = false
            var seaCanBeZero = false
            var seaCanBeFull = false
            var seaCanBePartial = false
            for (sum in 0..remGlobal) {
                if (!prefix[componentCount][sum]) continue
                val seaMines = remGlobal - sum
                if (seaMines in 0..seaCount) {
                    anyGlobalValid = true
                    when {
                        seaMines == 0 -> seaCanBeZero = true
                        seaMines == seaCount -> seaCanBeFull = true
                        else -> seaCanBePartial = true
                    }
                }
            }
            if (!anyGlobalValid) return null

            if (seaCount > 0) {
                if (seaCanBeZero && !seaCanBeFull && !seaCanBePartial) {
                    for (i in 0 until cellCount) {
                        if (status[i] == STATUS_UNKNOWN && !appearsInConstraint[i]) {
                            if (!markSafe(i)) return null
                            madeProgress = true
                        }
                    }
                } else if (seaCanBeFull && !seaCanBeZero && !seaCanBePartial) {
                    for (i in 0 until cellCount) {
                        if (status[i] == STATUS_UNKNOWN && !appearsInConstraint[i]) {
                            if (!markMine(i)) return null
                            madeProgress = true
                        }
                    }
                }
            }

            for (t in 0 until componentCount) {
                val comp = components[t]
                val exact = solutions[t].exact!!
                val counts = validCountsLists[t]
                val suffixPrefixCount = IntArray(remGlobal + 1)
                var acc = 0
                for (s in 0..remGlobal) {
                    if (suffixAfter[t + 1][s]) acc++
                    suffixPrefixCount[s] = acc
                }

                val feasibleCounts = IntArray(counts.size)
                var feasibleCount = 0
                for (m in counts) {
                    var feasible = false
                    val limitS1 = remGlobal - m
                    for (s1 in 0..limitS1) {
                        if (!prefix[t][s1]) continue
                        val hi = remGlobal - m - s1
                        val lo = maxOf(0, hi - seaCount)
                        val countInRange = suffixPrefixCount[hi] - if (lo > 0) suffixPrefixCount[lo - 1] else 0
                        if (countInRange > 0) {
                            feasible = true
                            break
                        }
                    }
                    if (feasible) {
                        feasibleCounts[feasibleCount++] = m
                    }
                }
                if (feasibleCount == 0) return null

                for (u in comp.boardCells.indices) {
                    var canSafe = false
                    var canMine = false
                    for (idx in 0 until feasibleCount) {
                        val m = feasibleCounts[idx]
                        if (exact.anySafeForCount[m][u]) canSafe = true
                        if (exact.anyMineForCount[m][u]) canMine = true
                    }
                    if (!canSafe && !canMine) return null
                    if (canSafe && !canMine) {
                        if (!markSafe(comp.boardCells[u])) return null
                        madeProgress = true
                    } else if (canMine && !canSafe) {
                        if (!markMine(comp.boardCells[u])) return null
                        madeProgress = true
                    }
                }
            }
        } else {
            for (t in 0 until componentCount) {
                val comp = components[t]
                val data = solutions[t]
                val exact = data.exact
                if (exact != null) {
                    for (u in comp.boardCells.indices) {
                        var canSafe = false
                        var canMine = false
                        for (m in exact.validCounts.indices) {
                            if (!exact.validCounts[m]) continue
                            if (exact.anySafeForCount[m][u]) canSafe = true
                            if (exact.anyMineForCount[m][u]) canMine = true
                        }
                        if (!canSafe && !canMine) return null
                        if (canSafe && !canMine) {
                            if (!markSafe(comp.boardCells[u])) return null
                            madeProgress = true
                        } else if (canMine && !canSafe) {
                            if (!markMine(comp.boardCells[u])) return null
                            madeProgress = true
                        }
                    }
                } else {
                    for (cellIdx in data.forcedSafe) {
                        if (!markSafe(cellIdx)) return null
                        madeProgress = true
                    }
                    for (cellIdx in data.forcedMine) {
                        if (!markMine(cellIdx)) return null
                        madeProgress = true
                    }
                }
            }
        }

        return madeProgress
    }

    private fun enumerateComponent(
        comp: FrontierComponent,
        maxMines: Int,
        seenZero: BooleanArray,
        seenOne: BooleanArray,
    ): ExactComponentResult {
        val n = comp.boardCells.size
        val maxPossible = minOf(n, maxMines)
        val validCounts = BooleanArray(maxPossible + 1)
        val anySafeForCount = Array(maxPossible + 1) { BooleanArray(n) }
        val anyMineForCount = Array(maxPossible + 1) { BooleanArray(n) }

        val solver = ComponentBacktracker(comp, maxMines, exactMines = false)
        var nodesExplored = 0
        var truncated = false

        fun dfs() {
            if (truncated) return
            if (nodesExplored >= MAX_COMPONENT_ENUM_NODES) {
                truncated = true
                return
            }
            nodesExplored++

            if (solver.trailTop == n) {
                val m = solver.assignedMines
                validCounts[m] = true
                for (u in 0 until n) {
                    if (solver.assign[u] == 0) {
                        anySafeForCount[m][u] = true
                        seenZero[u] = true
                    } else {
                        anyMineForCount[m][u] = true
                        seenOne[u] = true
                    }
                }
                return
            }

            val bestVar = solver.pickMrvVar()
            val saved0 = solver.trailTop
            if (solver.tryAssign(bestVar, 0)) {
                dfs()
            }
            solver.undoTo(saved0)
            if (truncated) return

            val saved1 = solver.trailTop
            if (solver.tryAssign(bestVar, 1)) {
                dfs()
            }
            solver.undoTo(saved1)
        }

        dfs()
        return ExactComponentResult(validCounts, anySafeForCount, anyMineForCount, truncated)
    }

    private fun probeComponent(
        comp: FrontierComponent,
        forceVar: Int,
        forceVal: Int,
        orderFrom: Int,
        maxMines: Int,
        exactMines: Boolean,
        preferZeroFirst: Boolean,
        nodeBudget: Int,
        seenZero: BooleanArray,
        seenOne: BooleanArray,
    ): ProbeOutcome {
        val n = comp.boardCells.size
        val solver = ComponentBacktracker(comp, maxMines, exactMines)
        if (forceVar >= 0 && !solver.tryAssign(forceVar, forceVal)) {
            return ProbeOutcome.UNSAT
        }

        val distFromRoot = if (orderFrom >= 0) {
            bfsDistances(comp, orderFrom)
        } else {
            IntArray(n)
        }

        var nodes = 0
        var found = false
        var truncated = false
        val firstVal = if (preferZeroFirst) 0 else 1
        val secondVal = 1 - firstVal

        fun search() {
            if (found || truncated) return
            if (nodes >= nodeBudget) {
                truncated = true
                return
            }
            nodes++

            if (solver.trailTop == n) {
                if (!exactMines || solver.assignedMines == maxMines) {
                    found = true
                    for (u in 0 until n) {
                        if (solver.assign[u] == 0) seenZero[u] = true else seenOne[u] = true
                    }
                }
                return
            }

            if (exactMines && solver.assignedMines + (n - solver.trailTop) < maxMines) {
                return
            }

            val bestVar = solver.pickOrderedVar(distFromRoot)
            val savedFirst = solver.trailTop
            if (solver.tryAssign(bestVar, firstVal)) {
                search()
            }
            solver.undoTo(savedFirst)
            if (found || truncated) return

            val savedSecond = solver.trailTop
            if (solver.tryAssign(bestVar, secondVal)) {
                search()
            }
            solver.undoTo(savedSecond)
        }

        search()
        return when {
            found -> ProbeOutcome.FOUND
            truncated -> ProbeOutcome.TRUNCATED
            else -> ProbeOutcome.UNSAT
        }
    }

    private fun probeLocalCluster(
        comp: FrontierComponent,
        startVar: Int,
        forceVal: Int,
        maxMines: Int,
    ): ProbeOutcome {
        val n = comp.boardCells.size
        val inClusterVar = BooleanArray(n)
        val inClusterConstraint = BooleanArray(comp.constraints.size)
        inClusterVar[startVar] = true
        var clusterVarCount = 1
        val queue = ArrayDeque<Int>()
        queue.addLast(startVar)

        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (ci in comp.varConstraints[u]) {
                if (inClusterConstraint[ci]) continue
                var newVars = 0
                for (w in comp.constraints[ci].vars) {
                    if (!inClusterVar[w]) newVars++
                }
                if (clusterVarCount + newVars <= LOCAL_CLUSTER_MAX_VARS) {
                    inClusterConstraint[ci] = true
                    for (w in comp.constraints[ci].vars) {
                        if (!inClusterVar[w]) {
                            inClusterVar[w] = true
                            clusterVarCount++
                            queue.addLast(w)
                        }
                    }
                }
            }
        }

        val localMap = IntArray(n) { -1 }
        val clusterBoardCells = IntArray(clusterVarCount)
        var nextIdx = 0
        for (u in 0 until n) {
            if (inClusterVar[u]) {
                localMap[u] = nextIdx
                clusterBoardCells[nextIdx] = comp.boardCells[u]
                nextIdx++
            }
        }

        val clusterConstraintsList = ArrayList<LocalConstraint>()
        for (ci in comp.constraints.indices) {
            if (!inClusterConstraint[ci]) continue
            val orig = comp.constraints[ci]
            clusterConstraintsList.add(
                LocalConstraint(
                    vars = IntArray(orig.vars.size) { k -> localMap[orig.vars[k]] },
                    rem = orig.rem,
                ),
            )
        }
        if (clusterConstraintsList.isEmpty()) return ProbeOutcome.TRUNCATED

        val clusterVarConstraints = Array(clusterVarCount) { ArrayList<Int>(4) }
        for (ci in clusterConstraintsList.indices) {
            for (u in clusterConstraintsList[ci].vars) {
                clusterVarConstraints[u].add(ci)
            }
        }
        val subComp = FrontierComponent(
            boardCells = clusterBoardCells,
            constraints = clusterConstraintsList.toTypedArray(),
            varConstraints = Array(clusterVarCount) { u -> clusterVarConstraints[u].toIntArray() },
        )

        // Never leak relaxed sub-cluster assignments into the full component's seenZero/seenOne arrays.
        val scratchZero = BooleanArray(clusterVarCount)
        val scratchOne = BooleanArray(clusterVarCount)
        return probeComponent(
            comp = subComp,
            forceVar = localMap[startVar],
            forceVal = forceVal,
            orderFrom = localMap[startVar],
            maxMines = maxMines,
            exactMines = false,
            preferZeroFirst = forceVal == 0,
            nodeBudget = LOCAL_CLUSTER_NODE_BUDGET,
            seenZero = scratchZero,
            seenOne = scratchOne,
        )
    }

    private fun bfsDistances(comp: FrontierComponent, startVar: Int): IntArray {
        val n = comp.boardCells.size
        val dist = IntArray(n) { Int.MAX_VALUE }
        dist[startVar] = 0
        val queue = ArrayDeque<Int>()
        queue.addLast(startVar)
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val nextDist = dist[u] + 1
            for (ci in comp.varConstraints[u]) {
                for (w in comp.constraints[ci].vars) {
                    if (dist[w] > nextDist) {
                        dist[w] = nextDist
                        queue.addLast(w)
                    }
                }
            }
        }
        return dist
    }

    private fun differenceSorted(a: IntArray, b: IntArray, expectedSize: Int): IntArray {
        val out = IntArray(expectedSize)
        var pa = 0
        var pb = 0
        var outIdx = 0
        while (pa < a.size && pb < b.size) {
            val va = a[pa]
            val vb = b[pb]
            when {
                va == vb -> { pa++; pb++ }
                va < vb -> { out[outIdx++] = va; pa++ }
                else -> pb++
            }
        }
        while (pa < a.size) {
            out[outIdx++] = a[pa++]
        }
        return out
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

    private class MutableConstraint(
        var vars: IntArray,
        var rem: Int,
    )

    private class LocalConstraint(
        val vars: IntArray,
        val rem: Int,
    )

    private class FrontierComponent(
        val boardCells: IntArray,
        val constraints: Array<LocalConstraint>,
        val varConstraints: Array<IntArray>,
    )

    private class ExactComponentResult(
        val validCounts: BooleanArray,
        val anySafeForCount: Array<BooleanArray>,
        val anyMineForCount: Array<BooleanArray>,
        val truncated: Boolean,
    )

    private class ComponentSolveData(
        val exact: ExactComponentResult?,
        val forcedSafe: List<Int>,
        val forcedMine: List<Int>,
    )

    private enum class ProbeOutcome {
        FOUND,
        UNSAT,
        TRUNCATED,
    }

    private class ComponentBacktracker(
        private val comp: FrontierComponent,
        private val maxMines: Int,
        private val exactMines: Boolean,
    ) {
        private val n = comp.boardCells.size
        private val cCount = comp.constraints.size
        val assign = IntArray(n) { -1 }
        val remMines = IntArray(cCount) { ci -> comp.constraints[ci].rem }
        val remVars = IntArray(cCount) { ci -> comp.constraints[ci].vars.size }
        val trail = IntArray(n)
        var trailTop = 0
        var assignedMines = 0

        fun tryAssign(startVar: Int, startVal: Int): Boolean {
            val savedTop = trailTop
            if (!pushAssign(startVar, startVal)) {
                undoTo(savedTop)
                return false
            }
            var scan = savedTop
            while (scan < trailTop) {
                val v = trail[scan++]
                for (ci in comp.varConstraints[v]) {
                    val rM = remMines[ci]
                    val rV = remVars[ci]
                    if (rM < 0 || rM > rV) {
                        undoTo(savedTop)
                        return false
                    }
                    if (rV > 0 && (rM == 0 || rM == rV)) {
                        val forcedVal = if (rM == 0) 0 else 1
                        for (w in comp.constraints[ci].vars) {
                            if (assign[w] == -1) {
                                if (!pushAssign(w, forcedVal)) {
                                    undoTo(savedTop)
                                    return false
                                }
                            }
                        }
                    }
                }
            }
            if (exactMines && assignedMines + (n - trailTop) < maxMines) {
                undoTo(savedTop)
                return false
            }
            return true
        }

        private fun pushAssign(v: Int, value: Int): Boolean {
            val cur = assign[v]
            if (cur != -1) return cur == value
            if (value == 1 && assignedMines + 1 > maxMines) return false
            assign[v] = value
            trail[trailTop++] = v
            if (value == 1) assignedMines++
            var ok = true
            for (ci in comp.varConstraints[v]) {
                remVars[ci]--
                if (value == 1) remMines[ci]--
                if (remMines[ci] < 0 || remMines[ci] > remVars[ci]) {
                    ok = false
                }
            }
            return ok
        }

        fun undoTo(savedTop: Int) {
            while (trailTop > savedTop) {
                val v = trail[--trailTop]
                val value = assign[v]
                assign[v] = -1
                if (value == 1) assignedMines--
                for (ci in comp.varConstraints[v]) {
                    remVars[ci]++
                    if (value == 1) remMines[ci]++
                }
            }
        }

        fun pickMrvVar(): Int {
            var bestVar = -1
            var bestMinRem = Int.MAX_VALUE
            var bestDegree = -1
            for (u in 0 until n) {
                if (assign[u] != -1) continue
                var minRem = Int.MAX_VALUE
                for (ci in comp.varConstraints[u]) {
                    val rv = remVars[ci]
                    if (rv < minRem) minRem = rv
                }
                val degree = comp.varConstraints[u].size
                if (minRem < bestMinRem || (minRem == bestMinRem && degree > bestDegree)) {
                    bestMinRem = minRem
                    bestDegree = degree
                    bestVar = u
                }
            }
            return bestVar
        }

        fun pickOrderedVar(distFromRoot: IntArray): Int {
            var bestVar = -1
            var bestDist = Int.MAX_VALUE
            var bestMinRem = Int.MAX_VALUE
            var bestDegree = -1
            for (u in 0 until n) {
                if (assign[u] != -1) continue
                var minRem = Int.MAX_VALUE
                for (ci in comp.varConstraints[u]) {
                    val rv = remVars[ci]
                    if (rv < minRem) minRem = rv
                }
                val dist = distFromRoot[u]
                val degree = comp.varConstraints[u].size
                if (dist < bestDist ||
                    (dist == bestDist && (minRem < bestMinRem || (minRem == bestMinRem && degree > bestDegree)))
                ) {
                    bestDist = dist
                    bestMinRem = minRem
                    bestDegree = degree
                    bestVar = u
                }
            }
            return bestVar
        }
    }
}
