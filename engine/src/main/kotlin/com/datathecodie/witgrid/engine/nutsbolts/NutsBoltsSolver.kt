package com.datathecodie.witgrid.engine.nutsbolts

import java.util.PriorityQueue

/**
 * Search solver for Nuts & Bolts.
 *
 * [solveShortest] runs A* with an admissible, consistent heuristic equal to the number of
 * colour boundaries across all bolts (adjacent nuts of different colours). Because `isWon`
 * allows a colour to remain split across multiple pure bolts, colour spread is excluded from
 * the shortest-win heuristic.
 *
 * [solveGreedy] runs a bounded greedy weighted search (`boundaries * 2 + spread`) used as a
 * fallback by [hintAction] when [solveShortest] reaches its exploration limit.
 *
 * Canonical state keys are used for deduplication, pruning bolt permutations and redundant
 * moves into empty bolts.
 */
object NutsBoltsSolver {
    const val MAX_EXPLORED_STATES = 150_000
    const val MAX_GREEDY_EXPLORED_STATES = 50_000

    /**
     * Cap for the after-move loss search. It is small because that search runs on every move.
     * Stopping at this cap is undecided, not a loss.
     */
    const val LOSS_SEARCH_NODE_LIMIT = 128
    private const val GREEDY_HEURISTIC_WEIGHT = 4

    /** Result of running a bounded Nuts & Bolts search, including the explored state count. */
    sealed interface SolveResult {
        val exploredStates: Int

        data class Solved(
            val actions: List<NutsBoltsAction>,
            override val exploredStates: Int,
        ) : SolveResult

        data class Unsolvable(
            override val exploredStates: Int,
        ) : SolveResult

        data class LimitReached(
            override val exploredStates: Int,
        ) : SolveResult
    }

    /** Result of resolving a hint, distinguishing unsolvable boards from search limits. */
    sealed interface HintResult {
        val shortestExploredStates: Int
        val greedyExploredStates: Int

        data class Found(
            val action: NutsBoltsAction,
            override val shortestExploredStates: Int,
            override val greedyExploredStates: Int,
        ) : HintResult

        data class AlreadyWon(
            override val shortestExploredStates: Int = 0,
            override val greedyExploredStates: Int = 0,
        ) : HintResult

        data class Unsolvable(
            override val shortestExploredStates: Int,
            override val greedyExploredStates: Int,
        ) : HintResult

        data class LimitReached(
            override val shortestExploredStates: Int,
            override val greedyExploredStates: Int,
        ) : HintResult
    }

    /**
     * Solves [bolts] with [capacity] using admissible A*, returning the shortest action sequence
     * to win, or null if unsolvable or the exploration limit is reached.
     */
    fun solve(
        bolts: List<List<Int>>,
        capacity: Int,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
    ): List<NutsBoltsAction>? =
        (solveShortest(bolts, capacity, maxExploredStates) as? SolveResult.Solved)?.actions

    /**
     * Searches for a shortest winning path from [bolts] with [capacity], exploring at most
     * [maxExploredStates] states and reporting whether the board was solved, unsolvable,
     * or stopped by the limit.
     */
    fun solveShortest(
        bolts: List<List<Int>>,
        capacity: Int,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
    ): SolveResult {
        require(capacity in 1..7) { "Bolt capacity must be in 1..7, was $capacity" }
        require(maxExploredStates > 0) { "maxExploredStates must be positive, was $maxExploredStates" }
        if (NutsBoltsRules.isWon(bolts, capacity)) return SolveResult.Solved(emptyList(), 0)
        if (NutsBoltsRules.legalMoves(bolts, capacity).isEmpty()) return SolveResult.Unsolvable(0)

        val startKey = canonicalKey(bolts, capacity)
        val startH = heuristic(bolts)

        val openSet = PriorityQueue<SearchNode>()
        val gScore = HashMap<CanonicalStateKey, Int>()

        var insertionCounter = 0L
        openSet.add(
            SearchNode(
                bolts = bolts,
                key = startKey,
                parent = null,
                action = null,
                g = 0,
                h = startH,
                f = startH,
                insertionOrder = insertionCounter++,
            ),
        )
        gScore[startKey] = 0

        var explored = 0
        while (openSet.isNotEmpty() && explored < maxExploredStates) {
            val current = openSet.poll() ?: break

            // Skip stale entries when a strictly shorter path to this canonical state already exists.
            val recordedG = gScore[current.key]
            if (recordedG != null && current.g > recordedG) {
                continue
            }

            explored++

            if (NutsBoltsRules.isWon(current.bolts, capacity)) {
                return SolveResult.Solved(reconstructPath(current), explored)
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

                openSet.add(
                    SearchNode(
                        bolts = nextBolts,
                        key = nextKey,
                        parent = current,
                        action = action,
                        g = nextG,
                        h = nextH,
                        f = nextG + nextH,
                        insertionOrder = insertionCounter++,
                    ),
                )
            }
        }

        // Drain stale frontier entries so an exhausted graph is never misclassified as LimitReached.
        while (openSet.isNotEmpty()) {
            val peek = openSet.peek()
            val recordedG = gScore[peek.key]
            if (recordedG != null && peek.g > recordedG) {
                openSet.poll()
            } else {
                break
            }
        }

        return if (openSet.isEmpty()) {
            SolveResult.Unsolvable(explored)
        } else {
            SolveResult.LimitReached(explored)
        }
    }

    /**
     * Runs a bounded greedy weighted search for *some* winning path from [bolts] with [capacity].
     * Used as a fallback when [solveShortest] hits its exploration limit.
     */
    fun solveGreedy(
        bolts: List<List<Int>>,
        capacity: Int,
        maxExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): SolveResult {
        require(capacity in 1..7) { "Bolt capacity must be in 1..7, was $capacity" }
        require(maxExploredStates > 0) { "maxExploredStates must be positive, was $maxExploredStates" }
        if (NutsBoltsRules.isWon(bolts, capacity)) return SolveResult.Solved(emptyList(), 0)
        if (NutsBoltsRules.legalMoves(bolts, capacity).isEmpty()) return SolveResult.Unsolvable(0)

        val startKey = canonicalKey(bolts, capacity)
        val startH = greedyHeuristic(bolts)

        val openSet = PriorityQueue<SearchNode>()
        val visited = HashSet<CanonicalStateKey>()

        var insertionCounter = 0L
        openSet.add(
            SearchNode(
                bolts = bolts,
                key = startKey,
                parent = null,
                action = null,
                g = 0,
                h = startH,
                f = GREEDY_HEURISTIC_WEIGHT * startH,
                insertionOrder = insertionCounter++,
            ),
        )
        visited.add(startKey)

        var explored = 0
        while (openSet.isNotEmpty() && explored < maxExploredStates) {
            val current = openSet.poll() ?: break
            explored++

            if (NutsBoltsRules.isWon(current.bolts, capacity)) {
                return SolveResult.Solved(reconstructPath(current), explored)
            }

            val moves = legalMoves(current.bolts, capacity)
            val nextG = current.g + 1

            for (action in moves) {
                val nextBolts = NutsBoltsRules.applyMove(current.bolts, action.from, action.to, capacity)
                val nextKey = canonicalKey(nextBolts, capacity)
                if (!visited.add(nextKey)) {
                    continue
                }

                val nextH = greedyHeuristic(nextBolts)
                openSet.add(
                    SearchNode(
                        bolts = nextBolts,
                        key = nextKey,
                        parent = current,
                        action = action,
                        g = nextG,
                        h = nextH,
                        f = nextG + GREEDY_HEURISTIC_WEIGHT * nextH,
                        insertionOrder = insertionCounter++,
                    ),
                )
            }
        }

        return if (openSet.isEmpty()) {
            SolveResult.Unsolvable(explored)
        } else {
            SolveResult.LimitReached(explored)
        }
    }

    /**
     * Resolves a hint for [bolts] with [capacity], first attempting [solveShortest] up to
     * [maxShortestExploredStates] and falling back to [solveGreedy] up to [maxGreedyExploredStates]
     * only when the shortest-win search reaches its limit.
     */
    fun hintSearch(
        bolts: List<List<Int>>,
        capacity: Int,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): HintResult {
        return when (val shortest = solveShortest(bolts, capacity, maxShortestExploredStates)) {
            is SolveResult.Solved -> {
                val action = shortest.actions.firstOrNull()
                if (action == null) {
                    HintResult.AlreadyWon(shortestExploredStates = shortest.exploredStates)
                } else {
                    HintResult.Found(
                        action = action,
                        shortestExploredStates = shortest.exploredStates,
                        greedyExploredStates = 0,
                    )
                }
            }
            is SolveResult.Unsolvable -> HintResult.Unsolvable(
                shortestExploredStates = shortest.exploredStates,
                greedyExploredStates = 0,
            )
            is SolveResult.LimitReached -> {
                when (val greedy = solveGreedy(bolts, capacity, maxGreedyExploredStates)) {
                    is SolveResult.Solved -> {
                        val action = greedy.actions.firstOrNull()
                        if (action == null) {
                            HintResult.AlreadyWon(
                                shortestExploredStates = shortest.exploredStates,
                                greedyExploredStates = greedy.exploredStates,
                            )
                        } else {
                            HintResult.Found(
                                action = action,
                                shortestExploredStates = shortest.exploredStates,
                                greedyExploredStates = greedy.exploredStates,
                            )
                        }
                    }
                    is SolveResult.Unsolvable -> HintResult.Unsolvable(
                        shortestExploredStates = shortest.exploredStates,
                        greedyExploredStates = greedy.exploredStates,
                    )
                    is SolveResult.LimitReached -> HintResult.LimitReached(
                        shortestExploredStates = shortest.exploredStates,
                        greedyExploredStates = greedy.exploredStates,
                    )
                }
            }
        }
    }

    /** Returns the first move of a winning path for [bolts], or null if won or unsolvable. */
    fun hintAction(
        bolts: List<List<Int>>,
        capacity: Int,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): NutsBoltsAction? =
        (hintSearch(bolts, capacity, maxShortestExploredStates, maxGreedyExploredStates) as? HintResult.Found)?.action

    /** Returns true if [bolts] with [capacity] can be solved from its current position. */
    fun isWinnable(
        bolts: List<List<Int>>,
        capacity: Int,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): Boolean = when (solveShortest(bolts, capacity, maxShortestExploredStates)) {
        is SolveResult.Solved -> true
        is SolveResult.Unsolvable -> false
        is SolveResult.LimitReached ->
            solveGreedy(bolts, capacity, maxGreedyExploredStates) is SolveResult.Solved
    }

    private fun reconstructPath(goalNode: SearchNode): List<NutsBoltsAction> {
        val path = ArrayList<NutsBoltsAction>(goalNode.g)
        var curr: SearchNode? = goalNode
        while (curr?.parent != null) {
            path.add(curr.action!!)
            curr = curr.parent
        }
        path.reverse()
        return path
    }

    /**
     * Admissible and consistent lower bound on moves to win: each legal move can eliminate at most
     * one adjacent colour boundary, and every won state has zero boundaries.
     */
    internal fun heuristic(bolts: List<List<Int>>): Int {
        var boundaries = 0
        for (bolt in bolts) {
            for (i in 0 until bolt.size - 1) {
                if (bolt[i] != bolt[i + 1]) {
                    boundaries++
                }
            }
        }
        return boundaries
    }

    /** Stronger, non-admissible heuristic for bounded greedy fallback search. */
    internal fun greedyHeuristic(bolts: List<List<Int>>): Int {
        val boundaries = heuristic(bolts)
        if (boundaries == 0) return 0

        var maxColour = 0
        for (bolt in bolts) {
            for (colour in bolt) {
                if (colour > maxColour) maxColour = colour
            }
        }
        val colourBoltCounts = IntArray(maxColour + 1)
        for (bolt in bolts) {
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

        var spread = 0
        for (c in 1..maxColour) {
            if (colourBoltCounts[c] > 1) {
                spread += (colourBoltCounts[c] - 1)
            }
        }
        return boundaries * 2 + spread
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

    private class SearchNode(
        val bolts: List<List<Int>>,
        val key: CanonicalStateKey,
        val parent: SearchNode?,
        val action: NutsBoltsAction?,
        val g: Int,
        val h: Int,
        val f: Int,
        val insertionOrder: Long,
    ) : Comparable<SearchNode> {
        override fun compareTo(other: SearchNode): Int {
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
