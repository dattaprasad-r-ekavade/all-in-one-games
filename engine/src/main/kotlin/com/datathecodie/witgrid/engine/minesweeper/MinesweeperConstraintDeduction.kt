package com.datathecodie.witgrid.engine.minesweeper

internal enum class SubsetTierOutcome {
    CONTRADICTION,
    CHANGED,
    UNCHANGED,
}

internal fun buildInitialConstraints(
    cellCount: Int,
    revealed: BooleanArray,
    revealedClues: IntArray,
    neighbours: Array<IntArray>,
    status: IntArray,
): ArrayList<MutableConstraint>? {
    val constraints = ArrayList<MutableConstraint>()
    for (i in 0 until cellCount) {
        if (!revealed[i]) continue
        val clue = revealedClues[i]
        val hiddenNeighbours = IntArray(neighbours[i].size)
        var count = 0
        for (n in neighbours[i]) {
            if (status[n] == STATUS_UNKNOWN) {
                hiddenNeighbours[count++] = n
            }
        }
        if (clue < 0 || clue > count) return null
        if (count > 0) {
            constraints.add(MutableConstraint(hiddenNeighbours.copyOf(count), clue))
        }
    }
    return constraints
}

/**
 * Tier 1: applies single-clue saturation/clearing and global remaining-mine exhaustion until
 * fixed point. Returns false when a contradiction is detected.
 */
internal fun applySingleClueTier(
    workspace: DeductionWorkspace,
    constraints: ArrayList<MutableConstraint>,
): Boolean {
    while (true) {
        var tier1Changed = false
        var writeIndex = 0
        for (readIndex in 0 until constraints.size) {
            val c = constraints[readIndex]
            val kept = IntArray(c.vars.size)
            var keptCount = 0
            var rem = c.rem
            for (v in c.vars) {
                when (workspace.status[v]) {
                    STATUS_UNKNOWN -> kept[keptCount++] = v
                    STATUS_MINE_DEDUCED -> rem--
                    STATUS_SAFE_DEDUCED, STATUS_REVEALED -> Unit
                }
            }
            if (rem < 0 || rem > keptCount) return false
            if (keptCount == 0) continue
            if (rem == 0) {
                for (k in 0 until keptCount) {
                    if (!workspace.markSafe(kept[k], DeductionTier.SINGLE_CLUE)) return false
                }
                tier1Changed = true
                continue
            }
            if (rem == keptCount) {
                for (k in 0 until keptCount) {
                    if (!workspace.markMine(kept[k], DeductionTier.SINGLE_CLUE)) return false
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

        val remGlobal = workspace.remainingGlobalMines
        if (remGlobal < 0 || remGlobal > workspace.unknownCount) return false
        if (workspace.unknownCount > 0) {
            if (remGlobal == 0) {
                for (i in 0 until workspace.cellCount) {
                    if (workspace.status[i] == STATUS_UNKNOWN) {
                        if (!workspace.markSafe(i, DeductionTier.SINGLE_CLUE)) return false
                        tier1Changed = true
                    }
                }
            } else if (remGlobal == workspace.unknownCount) {
                for (i in 0 until workspace.cellCount) {
                    if (workspace.status[i] == STATUS_UNKNOWN) {
                        if (!workspace.markMine(i, DeductionTier.SINGLE_CLUE)) return false
                        tier1Changed = true
                    }
                }
            }
        }
        if (!tier1Changed) break
    }
    return true
}

/**
 * Tier 2: applies pairwise overlap difference bounds and strict subset reduction across
 * active constraints.
 */
internal fun applySubsetTier(
    workspace: DeductionWorkspace,
    constraints: ArrayList<MutableConstraint>,
): SubsetTierOutcome {
    var tier2Changed = false
    val count = constraints.size
    val retired = BooleanArray(count)
    val mutated = BooleanArray(count)
    val byVar = Array<ArrayList<Int>?>(workspace.cellCount) { null }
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
                    if (a.rem != b.rem) return SubsetTierOutcome.CONTRADICTION
                    retired[j] = true
                    continue
                }

                if (b.rem - a.rem == onlyB) {
                    val diffB = differenceSorted(bVars, aVars, onlyB)
                    val diffA = differenceSorted(aVars, bVars, onlyA)
                    if (!markSubsetForced(workspace, mineVars = diffB, safeVars = diffA)) {
                        return SubsetTierOutcome.CONTRADICTION
                    }
                    tier2Changed = true
                } else if (a.rem - b.rem == onlyA) {
                    val diffA = differenceSorted(aVars, bVars, onlyA)
                    val diffB = differenceSorted(bVars, aVars, onlyB)
                    if (!markSubsetForced(workspace, mineVars = diffA, safeVars = diffB)) {
                        return SubsetTierOutcome.CONTRADICTION
                    }
                    tier2Changed = true
                } else if (onlyA == 0) {
                    val newRem = b.rem - a.rem
                    if (newRem < 0 || newRem > onlyB) return SubsetTierOutcome.CONTRADICTION
                    b.vars = differenceSorted(bVars, aVars, onlyB)
                    b.rem = newRem
                    mutated[j] = true
                    tier2Changed = true
                } else if (onlyB == 0) {
                    val newRem = a.rem - b.rem
                    if (newRem < 0 || newRem > onlyA) return SubsetTierOutcome.CONTRADICTION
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

    return if (tier2Changed) SubsetTierOutcome.CHANGED else SubsetTierOutcome.UNCHANGED
}

private fun markSubsetForced(
    workspace: DeductionWorkspace,
    mineVars: IntArray,
    safeVars: IntArray,
): Boolean {
    for (cellIdx in mineVars) {
        if (!workspace.markMine(cellIdx, DeductionTier.SUBSET)) return false
    }
    for (cellIdx in safeVars) {
        if (!workspace.markSafe(cellIdx, DeductionTier.SUBSET)) return false
    }
    return true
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
