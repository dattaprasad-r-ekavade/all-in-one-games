package com.datathecodie.witgrid.engine.sliding

import java.util.PriorityQueue

/** Finds shortest solutions for numbered sliding boards with A* and Manhattan distance. */
object SlidingSolver {
    const val MAX_EXPLORED_STATES: Int = 500_000
    const val HINT_NODE_LIMIT_SMALL: Int = 40_000
    const val HINT_NODE_LIMIT_MEDIUM: Int = 10_000
    const val HINT_NODE_LIMIT_LARGE: Int = 10_000

    sealed interface SolveResult {
        data class Solved(val actions: List<SlideTile>, val exploredStates: Int) : SolveResult
        data object Unsolvable : SolveResult
        data object LimitReached : SolveResult
    }

    /** Returns a shortest path, or reports an invalid parity or search limit. */
    fun solveShortest(
        tiles: List<Int>,
        size: Int,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
    ): SolveResult {
        SlidingRules.validateTiles(size, tiles)
        require(maxExploredStates > 0) { "maxExploredStates must be positive" }
        if (!SlidingRules.isSolvable(size, tiles)) return SolveResult.Unsolvable
        if (SlidingRules.isWon(size, tiles)) return SolveResult.Solved(emptyList(), 0)

        val start = tiles.toIntArray()
        val startKey = BoardKey(start)
        val frontier = PriorityQueue<SearchNode>()
        val bestDistance = HashMap<BoardKey, Int>()
        var insertionOrder = 0L
        val startHeuristic = manhattan(start, size)
        frontier.add(SearchNode(start, startKey, null, null, 0, startHeuristic, insertionOrder++))
        bestDistance[startKey] = 0

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxExploredStates) {
            val current = frontier.poll()
            if (current.distance != bestDistance[current.key]) continue
            explored++
            if (SlidingRules.isWon(size, current.tiles.asList())) {
                return SolveResult.Solved(reconstructPath(current), explored)
            }

            val blank = current.tiles.indexOf(0)
            for (cell in adjacentCells(blank, size)) {
                val nextTiles = current.tiles.copyOf()
                nextTiles[blank] = nextTiles[cell]
                nextTiles[cell] = 0
                val nextKey = BoardKey(nextTiles)
                val nextDistance = current.distance + 1
                val previousDistance = bestDistance[nextKey]
                if (previousDistance != null && previousDistance <= nextDistance) continue
                bestDistance[nextKey] = nextDistance
                val heuristic = manhattan(nextTiles, size)
                frontier.add(
                    SearchNode(
                        tiles = nextTiles,
                        key = nextKey,
                        parent = current,
                        action = SlideTile(cell),
                        distance = nextDistance,
                        heuristic = heuristic,
                        insertionOrder = insertionOrder++,
                    ),
                )
            }
        }
        return if (frontier.isEmpty()) SolveResult.Unsolvable else SolveResult.LimitReached
    }

    /**
     * First move of a shortest path when IDA* finds one inside its node limit on this board and on
     * every board of the path; otherwise the constructive placer. All these searches share one node
     * budget, so each later board of the path costs less and one method never undoes the other.
     */
    fun hintAction(tiles: List<Int>, size: Int): SlideTile? =
        hintAction(tiles, size, intArrayOf(0))

    internal fun hintAction(tiles: List<Int>, size: Int, explored: IntArray): SlideTile? {
        SlidingRules.validateTiles(size, tiles)
        if (!SlidingRules.isSolvable(size, tiles)) return null
        if (SlidingRules.isWon(size, tiles)) return null
        return searchedMove(tiles, size, explored) ?: SlidingConstructive.firstMove(tiles, size)
    }

    private fun searchedMove(tiles: List<Int>, size: Int, explored: IntArray): SlideTile? {
        var current = tiles
        var first: SlideTile? = null
        while (!SlidingRules.isWon(size, current)) {
            val searched = solveIda(current, size, hintNodeLimit(size), explored) as? SolveResult.Solved ?: return null
            val move = searched.actions.first()
            if (first == null) first = move
            val next = current.toMutableList()
            next[current.indexOf(0)] = current[move.cell]
            next[move.cell] = 0
            current = next
        }
        return first
    }

    private fun hintNodeLimit(size: Int): Int = when {
        size <= 3 -> HINT_NODE_LIMIT_SMALL
        size == 4 -> HINT_NODE_LIMIT_MEDIUM
        else -> HINT_NODE_LIMIT_LARGE
    }

    private fun solveIda(tiles: List<Int>, size: Int, nodeLimit: Int, explored: IntArray): SolveResult {
        if (!SlidingRules.isSolvable(size, tiles)) return SolveResult.Unsolvable
        if (SlidingRules.isWon(size, tiles)) return SolveResult.Solved(emptyList(), 0)
        val board = tiles.toIntArray()
        var bound = SlidingRules.manhattanDistance(size, board)
        val path = ArrayList<SlideTile>()
        while (explored[0] < nodeLimit) {
            path.clear()
            val outcome = idaSearch(board, size, 0, bound, path, -1, explored, nodeLimit)
            if (outcome == IDA_FOUND) return SolveResult.Solved(path.toList(), explored[0])
            if (outcome == IDA_LIMIT || outcome == Int.MAX_VALUE) {
                return if (outcome == IDA_LIMIT) SolveResult.LimitReached else SolveResult.Unsolvable
            }
            bound = outcome
        }
        return SolveResult.LimitReached
    }

    private fun idaSearch(
        board: IntArray,
        size: Int,
        distance: Int,
        bound: Int,
        path: MutableList<SlideTile>,
        previousBlank: Int,
        explored: IntArray,
        nodeLimit: Int,
    ): Int {
        val heuristic = SlidingRules.manhattanDistance(size, board)
        val estimate = distance + heuristic
        if (estimate > bound) return estimate
        if (heuristic == 0) return IDA_FOUND
        if (explored[0] >= nodeLimit) return IDA_LIMIT
        explored[0]++
        var minimum = Int.MAX_VALUE
        val blank = board.indexOf(0)
        for (cell in adjacentCells(blank, size)) {
            if (cell == previousBlank) continue
            board[blank] = board[cell]
            board[cell] = 0
            path.add(SlideTile(cell))
            val outcome = idaSearch(board, size, distance + 1, bound, path, blank, explored, nodeLimit)
            if (outcome == IDA_FOUND || outcome == IDA_LIMIT) return outcome
            if (outcome < minimum) minimum = outcome
            path.removeAt(path.lastIndex)
            board[cell] = board[blank]
            board[blank] = 0
        }
        return minimum
    }

    private fun adjacentCells(cell: Int, size: Int): List<Int> {
        val row = cell / size
        val column = cell % size
        val cells = ArrayList<Int>(4)
        if (row > 0) cells.add(cell - size)
        if (column > 0) cells.add(cell - 1)
        if (column + 1 < size) cells.add(cell + 1)
        if (row + 1 < size) cells.add(cell + size)
        return cells
    }

    private fun manhattan(tiles: IntArray, size: Int): Int = SlidingRules.manhattanDistance(size, tiles)

    private const val IDA_FOUND: Int = -1
    private const val IDA_LIMIT: Int = -2

    private fun reconstructPath(goal: SearchNode): List<SlideTile> {
        val actions = ArrayList<SlideTile>(goal.distance)
        var node: SearchNode? = goal
        while (node?.parent != null) {
            actions.add(requireNotNull(node.action))
            node = node.parent
        }
        actions.reverse()
        return actions
    }

    private class SearchNode(
        val tiles: IntArray,
        val key: BoardKey,
        val parent: SearchNode?,
        val action: SlideTile?,
        val distance: Int,
        val heuristic: Int,
        val insertionOrder: Long,
    ) : Comparable<SearchNode> {
        override fun compareTo(other: SearchNode): Int {
            val scoreOrder = (distance + heuristic).compareTo(other.distance + other.heuristic)
            if (scoreOrder != 0) return scoreOrder
            val heuristicOrder = heuristic.compareTo(other.heuristic)
            if (heuristicOrder != 0) return heuristicOrder
            return insertionOrder.compareTo(other.insertionOrder)
        }
    }

    private class BoardKey(private val tiles: IntArray) {
        private val cachedHash = tiles.contentHashCode()

        override fun equals(other: Any?): Boolean = other is BoardKey && tiles.contentEquals(other.tiles)

        override fun hashCode(): Int = cachedHash
    }
}
