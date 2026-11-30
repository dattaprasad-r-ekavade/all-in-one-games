package com.datathecodie.witgrid.engine.sliding

import java.util.PriorityQueue

/** Finds shortest solutions for numbered sliding boards with A* and Manhattan distance. */
object SlidingSolver {
    const val MAX_EXPLORED_STATES: Int = 500_000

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

    /** Returns the first action in a shortest solution, or null if none was found. */
    fun hintAction(tiles: List<Int>, size: Int): SlideTile? =
        (solveShortest(tiles, size) as? SolveResult.Solved)?.actions?.firstOrNull()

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

    private fun manhattan(tiles: IntArray, size: Int): Int {
        var distance = 0
        for (cell in tiles.indices) {
            val tile = tiles[cell]
            if (tile == 0) continue
            val goal = tile - 1
            distance += kotlin.math.abs(cell / size - goal / size) +
                kotlin.math.abs(cell % size - goal % size)
        }
        return distance
    }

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
