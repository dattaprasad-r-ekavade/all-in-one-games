package com.datathecodie.witgrid.engine.minesweeper

/**
 * Enumerates all valid mine assignments for [comp] up to [maxNodes] nodes and [maxMines] mines,
 * recording reachable per-count safe/mine bitsets and component-wide witnesses.
 */
internal fun enumerateComponent(
    comp: FrontierComponent,
    maxMines: Int,
    maxNodes: Int,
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
        if (nodesExplored >= maxNodes) {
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

/**
 * Bounded search for one satisfying assignment in [comp], optionally forcing [forceVar] = [forceVal].
 * Witnesses discovered along a successful search are recorded in [seenZero] and [seenOne].
 */
internal fun probeComponent(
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

/**
 * Fallback refutation probe on a relaxed local sub-cluster around [startVar] when full-component
 * probing exceeds its node budget. Because constraints are only dropped, UNSAT remains sound.
 */
internal fun probeLocalCluster(
    comp: FrontierComponent,
    startVar: Int,
    forceVal: Int,
    maxMines: Int,
    localClusterMaxVars: Int,
    localClusterNodeBudget: Int,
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
            if (clusterVarCount + newVars <= localClusterMaxVars) {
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
        nodeBudget = localClusterNodeBudget,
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
