package com.datathecodie.witgrid.engine.minesweeper

/**
 * Combines exact per-component mine-count summaries with [remainingGlobalMines] and [seaCount]
 * to clear/mine unconstrained sea cells and narrow feasible component mine counts.
 */
internal fun applyExactGlobalMineCountDeductions(
    workspace: DeductionWorkspace,
    components: List<FrontierComponent>,
    solutions: List<ComponentSolveData>,
    appearsInConstraint: BooleanArray,
    remainingGlobalMines: Int,
    seaCount: Int,
): Boolean? {
    val componentCount = components.size
    val prefix = Array(componentCount + 1) { BooleanArray(remainingGlobalMines + 1) }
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
        for (s in 0..remainingGlobalMines) {
            if (!prefix[t][s]) continue
            for (m in counts) {
                if (s + m <= remainingGlobalMines) {
                    prefix[t + 1][s + m] = true
                }
            }
        }
    }

    val suffixAfter = Array(componentCount + 1) { BooleanArray(remainingGlobalMines + 1) }
    suffixAfter[componentCount][0] = true
    for (t in componentCount - 1 downTo 0) {
        val counts = validCountsLists[t]
        for (s in 0..remainingGlobalMines) {
            if (!suffixAfter[t + 1][s]) continue
            for (m in counts) {
                if (s + m <= remainingGlobalMines) {
                    suffixAfter[t][s + m] = true
                }
            }
        }
    }

    var anyGlobalValid = false
    var seaCanBeZero = false
    var seaCanBeFull = false
    var seaCanBePartial = false
    for (sum in 0..remainingGlobalMines) {
        if (!prefix[componentCount][sum]) continue
        val seaMines = remainingGlobalMines - sum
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

    var madeProgress = false
    if (seaCount > 0) {
        if (seaCanBeZero && !seaCanBeFull && !seaCanBePartial) {
            for (i in 0 until workspace.cellCount) {
                if (workspace.status[i] == STATUS_UNKNOWN && !appearsInConstraint[i]) {
                    if (!workspace.markSafe(i, DeductionTier.CSP)) return null
                    madeProgress = true
                }
            }
        } else if (seaCanBeFull && !seaCanBeZero && !seaCanBePartial) {
            for (i in 0 until workspace.cellCount) {
                if (workspace.status[i] == STATUS_UNKNOWN && !appearsInConstraint[i]) {
                    if (!workspace.markMine(i, DeductionTier.CSP)) return null
                    madeProgress = true
                }
            }
        }
    }

    for (t in 0 until componentCount) {
        val comp = components[t]
        val exact = solutions[t].exact!!
        val counts = validCountsLists[t]
        val suffixPrefixCount = IntArray(remainingGlobalMines + 1)
        var acc = 0
        for (s in 0..remainingGlobalMines) {
            if (suffixAfter[t + 1][s]) acc++
            suffixPrefixCount[s] = acc
        }

        val feasibleCounts = IntArray(counts.size)
        var feasibleCount = 0
        for (m in counts) {
            var feasible = false
            val limitS1 = remainingGlobalMines - m
            for (s1 in 0..limitS1) {
                if (!prefix[t][s1]) continue
                val hi = remainingGlobalMines - m - s1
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
                if (!workspace.markSafe(comp.boardCells[u], DeductionTier.CSP)) return null
                madeProgress = true
            } else if (canMine && !canSafe) {
                if (!workspace.markMine(comp.boardCells[u], DeductionTier.CSP)) return null
                madeProgress = true
            }
        }
    }

    return madeProgress
}
