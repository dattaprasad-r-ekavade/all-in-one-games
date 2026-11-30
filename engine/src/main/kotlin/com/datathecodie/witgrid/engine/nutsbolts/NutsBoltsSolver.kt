package com.datathecodie.witgrid.engine.nutsbolts

import java.util.PriorityQueue

/**
 * A* search solver for Nuts & Bolts.
 *
 * Explores legal forward moves using:
 *   h = 0 if boundaries == 0 else max(boundaries, spread)
 * where boundaries is the number of colour changes across all bolts,
 * and spread is the sum of (bolts containing colour - 1) across all colours.
 *
 * Canonical state keys are used for the closed set and distance tracking,
 * pruning bolt permutations and redundant moves into empty bolts.
 *
 * Returns a shortest action sequence to reach a won state, or null if unsolvable.
 */
object NutsBoltsSolver {
    const val MAX_EXPLORED_STATES = 150_000

    var maxExploredNodesSeen: Int = 0
        internal set

    var lastExploredNodes: Int = 0
        internal set

    /** Solves [bolts] with [capacity], returning an action sequence to win, or null if unsolvable. */
    fun solve(bolts: List<List<Int>>, capacity: Int): List<NutsBoltsAction>? {
        require(capacity in 1..7) { "Bolt capacity must be in 1..7, was $capacity" }
        if (NutsBoltsRules.isWon(bolts, capacity)) return emptyList()
        if (NutsBoltsRules.legalMoves(bolts, capacity).isEmpty()) return null

        val startKey = canonicalKey(bolts, capacity)
        val startH = heuristic(bolts)

        val openSet = PriorityQueue<AStarNode>()
        val gScore = HashMap<CanonicalStateKey, Int>()

        var insertionCounter = 0L
        val startNode = AStarNode(
            bolts = bolts,
            key = startKey,
            parent = null,
            action = null,
            g = 0,
            h = startH,
            insertionOrder = insertionCounter++,
        )

        openSet.add(startNode)
        gScore[startKey] = 0

        var explored = 0
        while (openSet.isNotEmpty() && explored < MAX_EXPLORED_STATES) {
            val current = openSet.poll() ?: break

            // Skip stale entries when a strictly shorter path to this canonical state already exists.
            val recordedG = gScore[current.key]
            if (recordedG != null && current.g > recordedG) {
                continue
            }

            explored++

            if (NutsBoltsRules.isWon(current.bolts, capacity)) {
                recordExplored(explored)
                return reconstructPath(current)
            }

            val moves = legalMoves(current.bolts, capacity)
            val nextG = current.g + 1

            for (action in moves) {
                val nextBolts = NutsBoltsRules.applyMove(current.bolts, action.from, action.to, capacity)
                val nextKey = canonicalKey(nextBolts, capacity)

                val prevG = gScore[nextKey]
                if (prevG != null && nextG >= prevG) {
                    continue
                }

                gScore[nextKey] = nextG
                val nextH = heuristic(nextBolts)

                val nextNode = AStarNode(
                    bolts = nextBolts,
                    key = nextKey,
                    parent = current,
                    action = action,
                    g = nextG,
                    h = nextH,
                    insertionOrder = insertionCounter++,
                )
                openSet.add(nextNode)
            }
        }

        recordExplored(explored)
        return null
    }

    /** Returns true if [bolts] with [capacity] can be solved from its current position. */
    fun isWinnable(bolts: List<List<Int>>, capacity: Int): Boolean = solve(bolts, capacity) != null

    private fun recordExplored(explored: Int) {
        lastExploredNodes = explored
        if (explored > maxExploredNodesSeen) {
            maxExploredNodesSeen = explored
        }
    }

    private fun reconstructPath(goalNode: AStarNode): List<NutsBoltsAction> {
        val path = ArrayList<NutsBoltsAction>(goalNode.g)
        var curr: AStarNode? = goalNode
        while (curr?.parent != null) {
            path.add(curr.action!!)
            curr = curr.parent
        }
        path.reverse()
        return path
    }

    internal fun heuristic(bolts: List<List<Int>>): Int {
        var boundaries = 0
        var maxColour = 0
        for (bolt in bolts) {
            for (colour in bolt) {
                if (colour > maxColour) maxColour = colour
            }
        }
        val colourBoltCounts = IntArray(maxColour + 1)

        for (bolt in bolts) {
            if (bolt.isEmpty()) continue
            for (i in 0 until bolt.size - 1) {
                if (bolt[i] != bolt[i + 1]) {
                    boundaries++
                }
            }
            for (i in bolt.indices) {
                val colour = bolt[i]
                var seenEarlierInBolt = false
                for (j in 0 until i) {
                    if (bolt[j] == colour) {
                        seenEarlierInBolt = true
                        break
                    }
                }
                if (!seenEarlierInBolt) {
                    colourBoltCounts[colour]++
                }
            }
        }

        // Won states have zero boundaries, so h must be zero even if a colour spans multiple pure bolts.
        if (boundaries == 0) return 0

        var spread = 0
        for (c in 1..maxColour) {
            if (colourBoltCounts[c] > 1) {
                spread += (colourBoltCounts[c] - 1)
            }
        }

        return maxOf(boundaries, spread)
    }

    internal fun legalMoves(bolts: List<List<Int>>, capacity: Int): List<NutsBoltsAction> {
        val actions = ArrayList<NutsBoltsAction>()
        val firstEmptyBolt = bolts.indexOfFirst { it.isEmpty() }

        for (from in bolts.indices) {
            val source = bolts[from]
            if (source.isEmpty()) continue

            val sourceIsPure = source.all { it == source[0] }
            // Never disturb a fully sorted bolt.
            if (source.size == capacity && sourceIsPure) continue

            val sourceTop = source.last()

            for (to in bolts.indices) {
                if (from == to) continue

                val dest = bolts[to]
                if (dest.size >= capacity) continue

                if (dest.isEmpty()) {
                    // Only move into the first empty bolt to prune empty-bolt symmetries.
                    if (to != firstEmptyBolt) continue
                    // Moving a pure bolt into an empty bolt yields an identical canonical state.
                    if (sourceIsPure) continue
                } else {
                    if (dest.last() != sourceTop) continue
                }

                actions.add(NutsBoltsAction(from, to))
            }
        }
        return actions
    }

    private class AStarNode(
        val bolts: List<List<Int>>,
        val key: CanonicalStateKey,
        val parent: AStarNode?,
        val action: NutsBoltsAction?,
        val g: Int,
        val h: Int,
        val insertionOrder: Long,
    ) : Comparable<AStarNode> {
        val f: Int = g + h

        override fun compareTo(other: AStarNode): Int {
            val fComp = this.f.compareTo(other.f)
            if (fComp != 0) return fComp
            val hComp = this.h.compareTo(other.h)
            if (hComp != 0) return hComp
            return this.insertionOrder.compareTo(other.insertionOrder)
        }
    }

    /** Sorted bolt codes; sorting makes bolt order irrelevant while supporting Continue's extra bolts. */
    internal class CanonicalStateKey(private val codes: IntArray) {
        private val hash = codes.contentHashCode()

        override fun equals(other: Any?): Boolean =
            other is CanonicalStateKey && codes.contentEquals(other.codes)

        override fun hashCode(): Int = hash
    }

    internal fun canonicalKey(bolts: List<List<Int>>, capacity: Int): CanonicalStateKey {
        val codes = IntArray(bolts.size) { encodeBolt(bolts[it], capacity) }
        codes.sort()
        return CanonicalStateKey(codes)
    }

    private fun encodeBolt(bolt: List<Int>, capacity: Int): Int {
        var code = 0
        for (i in 0 until capacity) {
            val colour = if (i < bolt.size) bolt[i] else 0
            code = (code shl 4) or colour
        }
        return code
    }
}
