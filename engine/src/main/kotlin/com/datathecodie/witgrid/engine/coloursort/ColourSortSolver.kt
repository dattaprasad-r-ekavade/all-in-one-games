package com.datathecodie.witgrid.engine.coloursort

import java.util.PriorityQueue

/**
 * Search solver for Colour Sort.
 *
 * [solveShortest] runs A* with an admissible, consistent heuristic equal to the number of
 * colour boundaries across all tubes (adjacent units of different colours). Because `isWon`
 * allows a colour to remain split across multiple pure tubes, colour spread is excluded from
 * the shortest-win heuristic.
 *
 * [solveGreedy] runs a bounded greedy weighted search (`boundaries * 2 + spread`) used as a
 * fallback by [hintAction] and [isWinnable] when [solveShortest] reaches its exploration limit.
 *
 * Canonical state keys are used for deduplication, pruning tube permutations and redundant
 * moves into empty tubes.
 */
object ColourSortSolver {
    const val MAX_EXPLORED_STATES = 150_000
    const val MAX_GREEDY_EXPLORED_STATES = 50_000
    private const val GREEDY_HEURISTIC_WEIGHT = 4

    /** Result of running a bounded Colour Sort search, including the explored state count. */
    sealed interface SolveResult {
        val exploredStates: Int

        data class Solved(
            val actions: List<ColourSortAction>,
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
            val action: ColourSortAction,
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
     * Solves [tubes] using admissible A*, returning the shortest action sequence to win,
     * or null if unsolvable or the exploration limit is reached.
     */
    fun solve(
        tubes: List<List<Int>>,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
    ): List<ColourSortAction>? =
        (solveShortest(tubes, maxExploredStates) as? SolveResult.Solved)?.actions

    /**
     * Searches for a shortest winning path from [tubes], exploring at most [maxExploredStates]
     * states and reporting whether the board was solved, unsolvable, or stopped by the limit.
     */
    fun solveShortest(
        tubes: List<List<Int>>,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
    ): SolveResult {
        require(maxExploredStates > 0) { "maxExploredStates must be positive, was $maxExploredStates" }
        if (ColourSortRules.isWon(tubes)) return SolveResult.Solved(emptyList(), 0)
        if (ColourSortRules.legalPours(tubes).isEmpty()) return SolveResult.Unsolvable(0)

        val startKey = canonicalKey(tubes)
        val startH = heuristic(tubes)

        val openSet = PriorityQueue<SearchNode>()
        val gScore = HashMap<CanonicalStateKey, Int>()

        var insertionCounter = 0L
        openSet.add(
            SearchNode(
                tubes = tubes,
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

            if (ColourSortRules.isWon(current.tubes)) {
                return SolveResult.Solved(reconstructPath(current), explored)
            }

            val moves = legalMoves(current.tubes)
            val nextG = current.g + 1

            for (action in moves) {
                val nextTubes = ColourSortRules.applyPour(current.tubes, action.from, action.to)
                val nextKey = canonicalKey(nextTubes)

                val prevG = gScore[nextKey]
                if (prevG != null && nextG >= prevG) {
                    continue
                }

                gScore[nextKey] = nextG
                val nextH = heuristic(nextTubes)

                openSet.add(
                    SearchNode(
                        tubes = nextTubes,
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
     * Runs a bounded greedy weighted search for a verified winning path from [tubes].
     * Used as a fallback when [solveShortest] hits its exploration limit.
     */
    fun solveGreedy(
        tubes: List<List<Int>>,
        maxExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): SolveResult {
        require(maxExploredStates > 0) { "maxExploredStates must be positive, was $maxExploredStates" }
        if (ColourSortRules.isWon(tubes)) return SolveResult.Solved(emptyList(), 0)
        if (ColourSortRules.legalPours(tubes).isEmpty()) return SolveResult.Unsolvable(0)

        val startKey = canonicalKey(tubes)
        val startH = greedyHeuristic(tubes)

        val openSet = PriorityQueue<SearchNode>()
        val visited = HashSet<CanonicalStateKey>()

        var insertionCounter = 0L
        openSet.add(
            SearchNode(
                tubes = tubes,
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

            if (ColourSortRules.isWon(current.tubes)) {
                return SolveResult.Solved(reconstructPath(current), explored)
            }

            val moves = legalMoves(current.tubes)
            val nextG = current.g + 1

            for (action in moves) {
                val nextTubes = ColourSortRules.applyPour(current.tubes, action.from, action.to)
                val nextKey = canonicalKey(nextTubes)
                if (!visited.add(nextKey)) {
                    continue
                }

                val nextH = greedyHeuristic(nextTubes)
                openSet.add(
                    SearchNode(
                        tubes = nextTubes,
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
     * Resolves a hint for [tubes], first attempting [solveShortest] up to
     * [maxShortestExploredStates] and falling back to [solveGreedy] up to [maxGreedyExploredStates]
     * only when the shortest-win search reaches its limit.
     */
    fun hintSearch(
        tubes: List<List<Int>>,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): HintResult {
        return when (val shortest = solveShortest(tubes, maxShortestExploredStates)) {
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
                when (val greedy = solveGreedy(tubes, maxGreedyExploredStates)) {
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

    /** Returns the first move of a winning path for [tubes], or null if won, unsolvable, or limited. */
    fun hintAction(
        tubes: List<List<Int>>,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): ColourSortAction? =
        (hintSearch(tubes, maxShortestExploredStates, maxGreedyExploredStates) as? HintResult.Found)?.action

    /** Returns true if [tubes] can be solved from its current position within the search limits. */
    fun isWinnable(
        tubes: List<List<Int>>,
        maxShortestExploredStates: Int = MAX_EXPLORED_STATES,
        maxGreedyExploredStates: Int = MAX_GREEDY_EXPLORED_STATES,
    ): Boolean = when (solveShortest(tubes, maxShortestExploredStates)) {
        is SolveResult.Solved -> true
        is SolveResult.Unsolvable -> false
        is SolveResult.LimitReached ->
            solveGreedy(tubes, maxGreedyExploredStates) is SolveResult.Solved
    }

    private fun reconstructPath(goalNode: SearchNode): List<ColourSortAction> {
        val path = ArrayList<ColourSortAction>(goalNode.g)
        var curr: SearchNode? = goalNode
        while (curr?.parent != null) {
            path.add(curr.action!!)
            curr = curr.parent
        }
        path.reverse()
        return path
    }

    /**
     * Admissible and consistent lower bound on pours to win: each legal pour can eliminate at most
     * one adjacent colour boundary, and every won state has zero boundaries.
     */
    internal fun heuristic(tubes: List<List<Int>>): Int {
        var boundaries = 0
        for (tube in tubes) {
            for (i in 0 until tube.size - 1) {
                if (tube[i] != tube[i + 1]) {
                    boundaries++
                }
            }
        }
        return boundaries
    }

    /** Stronger, non-admissible heuristic for bounded greedy fallback search. */
    internal fun greedyHeuristic(tubes: List<List<Int>>): Int {
        val boundaries = heuristic(tubes)
        if (boundaries == 0) return 0

        var maxColour = 0
        for (tube in tubes) {
            for (colour in tube) {
                if (colour > maxColour) maxColour = colour
            }
        }
        val colourTubeCounts = IntArray(maxColour + 1)
        for (tube in tubes) {
            for (i in tube.indices) {
                val colour = tube[i]
                var seenEarlierInTube = false
                for (j in 0 until i) {
                    if (tube[j] == colour) {
                        seenEarlierInTube = true
                        break
                    }
                }
                if (!seenEarlierInTube) {
                    colourTubeCounts[colour]++
                }
            }
        }

        var spread = 0
        for (c in 1..maxColour) {
            if (colourTubeCounts[c] > 1) {
                spread += (colourTubeCounts[c] - 1)
            }
        }
        return boundaries * 2 + spread
    }

    internal fun legalMoves(tubes: List<List<Int>>): List<ColourSortAction> {
        val actions = ArrayList<ColourSortAction>()
        val firstEmptyTube = tubes.indexOfFirst { it.isEmpty() }

        for (from in tubes.indices) {
            val source = tubes[from]
            if (source.isEmpty()) continue

            val sourceIsPure = source.all { it == source[0] }
            // Never disturb a fully sorted tube.
            if (source.size == ColourSortRules.TUBE_CAPACITY && sourceIsPure) continue

            val sourceTop = source.last()

            for (to in tubes.indices) {
                if (from == to) continue

                val dest = tubes[to]
                if (dest.size >= ColourSortRules.TUBE_CAPACITY) continue

                if (dest.isEmpty()) {
                    // Only pour into the first empty tube to prune empty-tube symmetries.
                    if (to != firstEmptyTube) continue
                    // Pouring a pure tube into an empty tube yields an identical canonical state.
                    if (sourceIsPure) continue
                } else {
                    if (dest.last() != sourceTop) continue
                }

                actions.add(ColourSortAction(from, to))
            }
        }
        return actions
    }

    private class SearchNode(
        val tubes: List<List<Int>>,
        val key: CanonicalStateKey,
        val parent: SearchNode?,
        val action: ColourSortAction?,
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

    /** Sorted tube codes; sorting makes tube order irrelevant while supporting Continue's extra tubes. */
    internal class CanonicalStateKey(private val codes: IntArray) {
        private val hash = codes.contentHashCode()

        override fun equals(other: Any?): Boolean =
            other is CanonicalStateKey && codes.contentEquals(other.codes)

        override fun hashCode(): Int = hash
    }

    internal fun canonicalKey(tubes: List<List<Int>>): CanonicalStateKey {
        val codes = IntArray(tubes.size) { encodeTube(tubes[it]) }
        codes.sort()
        return CanonicalStateKey(codes)
    }

    private fun encodeTube(tube: List<Int>): Int {
        var code = 0
        for (i in 0 until ColourSortRules.TUBE_CAPACITY) {
            val colour = if (i < tube.size) tube[i] else 0
            code = (code shl 4) or colour
        }
        return code
    }
}
