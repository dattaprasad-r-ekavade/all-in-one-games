package com.datathecodie.witgrid.engine.minesweeper

private class PartitionedFrontier(
    val components: List<FrontierComponent>,
    val appearsInConstraint: BooleanArray,
    val seaCount: Int,
)

/**
 * Tier 3 deduction: partitions active constraints into connected frontier components, runs
 * exact enumeration or bounded refutation probes, and applies global mine-count coupling.
 */
internal fun runFrontierDeduction(
    workspace: DeductionWorkspace,
    constraints: List<MutableConstraint>,
    limits: FrontierSearchLimits,
): Boolean? {
    val partitioned = partitionFrontierComponents(
        cellCount = workspace.cellCount,
        constraints = constraints,
        unknownCount = workspace.unknownCount,
    )
    val components = partitioned.components
    val componentCount = components.size
    val remainingGlobalMines = workspace.remainingGlobalMines
    val solutions = ArrayList<ComponentSolveData>(componentCount)
    var allCompletedExact = true

    for (comp in components) {
        val data = solveFrontierComponent(
            comp = comp,
            remainingGlobalMines = remainingGlobalMines,
            componentCount = componentCount,
            seaCount = partitioned.seaCount,
            limits = limits,
        ) ?: return null
        if (data.exact == null) {
            allCompletedExact = false
        }
        solutions.add(data)
    }

    return if (allCompletedExact) {
        applyExactGlobalMineCountDeductions(
            workspace = workspace,
            components = components,
            solutions = solutions,
            appearsInConstraint = partitioned.appearsInConstraint,
            remainingGlobalMines = remainingGlobalMines,
            seaCount = partitioned.seaCount,
        )
    } else {
        applyPartialComponentDeductions(workspace, components, solutions)
    }
}

private fun partitionFrontierComponents(
    cellCount: Int,
    constraints: List<MutableConstraint>,
    unknownCount: Int,
): PartitionedFrontier {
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

    return PartitionedFrontier(components, appearsInConstraint, seaCount)
}

private fun solveFrontierComponent(
    comp: FrontierComponent,
    remainingGlobalMines: Int,
    componentCount: Int,
    seaCount: Int,
    limits: FrontierSearchLimits,
): ComponentSolveData? {
    val n = comp.boardCells.size
    val seenZero = BooleanArray(n)
    val seenOne = BooleanArray(n)

    var exactData: ExactComponentResult? = null
    if (n <= limits.maxExactComponentVars || seaCount <= limits.lowSeaExactThreshold) {
        val res = enumerateComponent(
            comp = comp,
            maxMines = remainingGlobalMines,
            maxNodes = limits.maxComponentEnumNodes,
            seenZero = seenZero,
            seenOne = seenOne,
        )
        if (!res.truncated) {
            if (res.validCounts.none { it }) return null
            exactData = res
        }
    }
    if (exactData != null) {
        return ComponentSolveData(exactData, emptyList(), emptyList())
    }

    val forcedSafe = ArrayList<Int>()
    val forcedMine = ArrayList<Int>()
    val exactSingleMines = componentCount == 1 && seaCount == 0

    if (seenZero.none { it } && seenOne.none { it }) {
        val witness0 = probeComponent(
            comp = comp,
            forceVar = -1,
            forceVal = 0,
            orderFrom = -1,
            maxMines = remainingGlobalMines,
            exactMines = exactSingleMines,
            preferZeroFirst = true,
            nodeBudget = limits.probeNodeBudget,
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
                maxMines = remainingGlobalMines,
                exactMines = exactSingleMines,
                preferZeroFirst = false,
                nodeBudget = limits.probeNodeBudget,
                seenZero = seenZero,
                seenOne = seenOne,
            )
        }
    }

    for (u in 0 until n) {
        if (!seenOne[u] &&
            isValueRefuted(
                comp = comp,
                varIndex = u,
                forceVal = 1,
                remainingGlobalMines = remainingGlobalMines,
                exactSingleMines = exactSingleMines,
                limits = limits,
                seenZero = seenZero,
                seenOne = seenOne,
            )
        ) {
            forcedSafe.add(comp.boardCells[u])
            continue
        }

        if (!seenZero[u] &&
            isValueRefuted(
                comp = comp,
                varIndex = u,
                forceVal = 0,
                remainingGlobalMines = remainingGlobalMines,
                exactSingleMines = exactSingleMines,
                limits = limits,
                seenZero = seenZero,
                seenOne = seenOne,
            )
        ) {
            forcedMine.add(comp.boardCells[u])
        }
    }

    return ComponentSolveData(null, forcedSafe, forcedMine)
}

private fun isValueRefuted(
    comp: FrontierComponent,
    varIndex: Int,
    forceVal: Int,
    remainingGlobalMines: Int,
    exactSingleMines: Boolean,
    limits: FrontierSearchLimits,
    seenZero: BooleanArray,
    seenOne: BooleanArray,
): Boolean {
    val outcome = probeComponent(
        comp = comp,
        forceVar = varIndex,
        forceVal = forceVal,
        orderFrom = varIndex,
        maxMines = remainingGlobalMines,
        exactMines = exactSingleMines,
        preferZeroFirst = forceVal == 1,
        nodeBudget = limits.probeNodeBudget,
        seenZero = seenZero,
        seenOne = seenOne,
    )
    return when (outcome) {
        ProbeOutcome.UNSAT -> true
        ProbeOutcome.TRUNCATED -> probeLocalCluster(
            comp = comp,
            startVar = varIndex,
            forceVal = forceVal,
            maxMines = remainingGlobalMines,
            localClusterMaxVars = limits.localClusterMaxVars,
            localClusterNodeBudget = limits.localClusterNodeBudget,
        ) == ProbeOutcome.UNSAT
        ProbeOutcome.FOUND -> false
    }
}

private fun applyPartialComponentDeductions(
    workspace: DeductionWorkspace,
    components: List<FrontierComponent>,
    solutions: List<ComponentSolveData>,
): Boolean? {
    var madeProgress = false
    for (t in components.indices) {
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
                    if (!workspace.markSafe(comp.boardCells[u], DeductionTier.CSP)) return null
                    madeProgress = true
                } else if (canMine && !canSafe) {
                    if (!workspace.markMine(comp.boardCells[u], DeductionTier.CSP)) return null
                    madeProgress = true
                }
            }
        } else {
            for (cellIdx in data.forcedSafe) {
                if (!workspace.markSafe(cellIdx, DeductionTier.CSP)) return null
                madeProgress = true
            }
            for (cellIdx in data.forcedMine) {
                if (!workspace.markMine(cellIdx, DeductionTier.CSP)) return null
                madeProgress = true
            }
        }
    }
    return madeProgress
}
