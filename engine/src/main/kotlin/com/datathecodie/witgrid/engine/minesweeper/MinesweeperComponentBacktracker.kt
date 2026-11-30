package com.datathecodie.witgrid.engine.minesweeper

/** Trail-based constraint-satisfaction backtracker for one frontier component. */
internal class ComponentBacktracker(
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
