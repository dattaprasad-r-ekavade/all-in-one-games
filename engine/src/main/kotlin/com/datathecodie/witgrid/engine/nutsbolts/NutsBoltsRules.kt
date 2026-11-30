package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack

object NutsBoltsRules {
    /**
     * Plan 17.3: capacity 4 on Easy, 5 on Expert. Medium stays at 4; Hard steps up to 5.
     */
    fun capacityFor(pack: Pack): Int = when (pack) {
        Pack.EASY, Pack.MEDIUM -> 4
        Pack.HARD, Pack.EXPERT -> 5
    }

    fun topColour(bolt: List<Int>): Int? = bolt.lastOrNull()

    fun topRunLength(bolt: List<Int>): Int {
        if (bolt.isEmpty()) return 0
        val top = bolt.last()
        var run = 0
        for (index in bolt.indices.reversed()) {
            if (bolt[index] != top) break
            run++
        }
        return run
    }

    fun freeSpace(bolt: List<Int>, capacity: Int): Int = capacity - bolt.size

    fun isMoveLegal(bolts: List<List<Int>>, from: Int, to: Int, capacity: Int): Boolean {
        if (from !in bolts.indices || to !in bolts.indices) return false
        if (from == to) return false
        val source = bolts[from]
        val dest = bolts[to]
        if (source.isEmpty()) return false
        val space = freeSpace(dest, capacity)
        if (space == 0) return false
        val sourceTop = topColour(source) ?: return false
        val destTop = topColour(dest)
        if (destTop != null && destTop != sourceTop) return false
        return true
    }

    fun moveUnits(bolts: List<List<Int>>, from: Int, to: Int, capacity: Int): Int {
        val space = freeSpace(bolts[to], capacity)
        val run = topRunLength(bolts[from])
        return minOf(run, space)
    }

    fun applyMove(bolts: List<List<Int>>, from: Int, to: Int, capacity: Int): List<List<Int>> {
        require(isMoveLegal(bolts, from, to, capacity)) { "Illegal move from $from to $to" }
        val units = moveUnits(bolts, from, to, capacity)
        require(units > 0) { "Nothing to move from $from to $to" }
        val sourceTop = topColour(bolts[from])!!
        val next = bolts.map { it.toMutableList() }
        repeat(units) {
            next[from].removeAt(next[from].lastIndex)
            next[to].add(sourceTop)
        }
        return next.map { it.toList() }
    }

    fun legalMoves(bolts: List<List<Int>>, capacity: Int): List<NutsBoltsAction> {
        val actions = ArrayList<NutsBoltsAction>()
        for (from in bolts.indices) {
            for (to in bolts.indices) {
                if (isMoveLegal(bolts, from, to, capacity)) {
                    actions += NutsBoltsAction(from, to)
                }
            }
        }
        return actions
    }

    fun isBoltSorted(bolt: List<Int>, capacity: Int): Boolean {
        if (bolt.isEmpty()) return true
        if (bolt.size > capacity) return false
        val colour = bolt.first()
        return bolt.all { it == colour }
    }

    fun isWon(bolts: List<List<Int>>, capacity: Int): Boolean =
        bolts.all { isBoltSorted(it, capacity) }

    /**
     * PlayEngine requires loss to stay false on a fresh deal, even if that deal has no legal move.
     * Loss starts only after the player has made at least one legal move.
     */
    fun isStuckAfterPlay(bolts: List<List<Int>>, moveCount: Int, capacity: Int): Boolean =
        moveCount > 0 && !isWon(bolts, capacity) && legalMoves(bolts, capacity).isEmpty()

    /**
     * A position is lost when play has started and the board is stuck, or when a bounded search
     * proves it can never win. Reaching [NutsBoltsSolver.LOSS_SEARCH_NODE_LIMIT] stays in play:
     * an unfinished search is not proof.
     */
    fun isLostPosition(
        bolts: List<List<Int>>,
        moveCount: Int,
        capacity: Int,
        maxExploredStates: Int = NutsBoltsSolver.LOSS_SEARCH_NODE_LIMIT,
    ): Boolean {
        if (moveCount <= 0 || isWon(bolts, capacity)) return false
        if (legalMoves(bolts, capacity).isEmpty()) return true
        return when (NutsBoltsSolver.solveShortest(bolts, capacity, maxExploredStates)) {
            is NutsBoltsSolver.SolveResult.Unsolvable -> true
            is NutsBoltsSolver.SolveResult.Solved -> false
            is NutsBoltsSolver.SolveResult.LimitReached -> false
        }
    }
}
