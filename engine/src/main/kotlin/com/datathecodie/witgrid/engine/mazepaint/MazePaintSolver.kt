package com.datathecodie.witgrid.engine.mazepaint

import java.util.ArrayDeque

/** Breadth-first shortest-win search over the ball position and painted cells. */
object MazePaintSolver {
    const val MAX_EXPLORED_STATES = 500_000

    /** Returns the shortest winning roll sequence from [state], or null when none is found. */
    fun solve(
        puzzle: MazePaintPuzzle,
        state: MazePaintState,
        maxExploredStates: Int = MAX_EXPLORED_STATES,
        maxDepth: Int = Int.MAX_VALUE,
    ): List<Roll>? {
        require(state.puzzle == puzzle) { "State must belong to the supplied puzzle" }
        require(maxExploredStates > 0) { "maxExploredStates must be positive" }
        require(maxDepth >= 0) { "maxDepth must not be negative" }
        val openCells = puzzle.openCells
        require(state.ballCell in openCells) { "Ball must be on an open cell" }
        require(state.ballCell in state.paintedCells) { "Ball cell must be painted" }
        require(state.paintedCells.all { it in openCells }) { "Painted cells must be open" }
        if (state.paintedCells.containsAll(openCells)) return emptyList()

        val startPainted = LongArray(wordCount(puzzle))
        state.paintedCells.forEach { setPainted(startPainted, it) }
        val start = SearchNode(state.ballCell, startPainted, null, null, 0)
        val frontier = ArrayDeque<SearchNode>()
        val visited = HashSet<SearchKey>()
        frontier.addLast(start)
        visited.add(key(start))

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxExploredStates) {
            val current = frontier.removeFirst()
            explored++
            if (current.depth >= maxDepth) continue

            for (direction in MazePaintDirection.entries) {
                val traversed = MazePaintRules.cellsAlongRoll(puzzle, current.ballCell, direction)
                if (traversed.isEmpty()) continue

                val painted = current.painted.copyOf()
                traversed.forEach { setPainted(painted, it) }
                val next = SearchNode(
                    ballCell = traversed.last(),
                    painted = painted,
                    parent = current,
                    action = Roll(direction),
                    depth = current.depth + 1,
                )
                if (isComplete(openCells, painted)) return reconstructPath(next)
                if (visited.add(key(next))) frontier.addLast(next)
            }
        }
        return null
    }

    private fun reconstructPath(goal: SearchNode): List<Roll> {
        val path = ArrayList<Roll>(goal.depth)
        var current: SearchNode? = goal
        while (current?.parent != null) {
            path.add(requireNotNull(current.action))
            current = current.parent
        }
        path.reverse()
        return path
    }

    private fun isComplete(openCells: Set<Int>, painted: LongArray): Boolean =
        openCells.all { cell -> painted[cell ushr 6] and (1L shl (cell and 63)) != 0L }

    private fun setPainted(painted: LongArray, cell: Int) {
        painted[cell ushr 6] = painted[cell ushr 6] or (1L shl (cell and 63))
    }

    private fun wordCount(puzzle: MazePaintPuzzle): Int = (puzzle.width * puzzle.height + 63) ushr 6

    private fun key(node: SearchNode): SearchKey = SearchKey(node.ballCell, node.painted.toList())

    private data class SearchKey(val ballCell: Int, val painted: List<Long>)

    private class SearchNode(
        val ballCell: Int,
        val painted: LongArray,
        val parent: SearchNode?,
        val action: Roll?,
        val depth: Int,
    )
}
