package com.datathecodie.witgrid.engine.blockescape

import java.util.ArrayDeque

/** Finds a shortest sequence of block slides from a state to the exit. */
object BlockEscapeSolver {
    /** Returns the shortest winning path, an empty path when already won, or null if stuck. */
    fun shortestSolution(state: BlockEscapeState): List<SlideBlock>? {
        if (BlockEscapeRules.isWon(state)) return emptyList()

        val startKey = stateKey(state)
        val parents = HashMap<String, ParentLink>()
        parents[startKey] = ParentLink(parentKey = null, action = null)
        val queue = ArrayDeque<BlockEscapeState>()
        queue.addLast(state)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val currentKey = stateKey(current)
            for (action in legalActions(current)) {
                val next = BlockEscapeRules.applyMove(current, action)
                val nextKey = stateKey(next)
                if (parents.containsKey(nextKey)) continue
                parents[nextKey] = ParentLink(parentKey = currentKey, action = action)
                if (BlockEscapeRules.isWon(next)) return reconstructPath(nextKey, parents)
                queue.addLast(next)
            }
        }

        return null
    }

    internal fun legalActions(state: BlockEscapeState): List<SlideBlock> {
        if (state.escaped) return emptyList()
        val actions = ArrayList<SlideBlock>()
        for (block in state.blocks) {
            val maxNegativeSteps = when (block.orientation) {
                BlockOrientation.HORIZONTAL -> block.column
                BlockOrientation.VERTICAL -> block.row
            }
            val maxPositiveSteps = when (block.orientation) {
                BlockOrientation.HORIZONTAL -> state.puzzle.boardSize - block.length - block.column
                BlockOrientation.VERTICAL -> state.puzzle.boardSize - block.length - block.row
            }

            for (steps in -maxNegativeSteps..maxPositiveSteps) {
                if (steps == 0) continue
                val destination = when (block.orientation) {
                    BlockOrientation.HORIZONTAL -> block.column + steps
                    BlockOrientation.VERTICAL -> block.row + steps
                }
                val exitsBoard = block.isKey && block.orientation == BlockOrientation.HORIZONTAL &&
                    steps > 0 && destination == state.puzzle.boardSize
                val staysOnBoard = destination >= 0 && destination + block.length <= state.puzzle.boardSize
                if (!staysOnBoard && !exitsBoard) continue

                val action = SlideBlock(block.id, steps)
                if (BlockEscapeRules.isLegalMove(state, action)) actions.add(action)
            }

            if (block.isKey && block.orientation == BlockOrientation.HORIZONTAL) {
                val exitSteps = state.puzzle.boardSize - block.column
                if (exitSteps > maxPositiveSteps) {
                    val action = SlideBlock(block.id, exitSteps)
                    if (BlockEscapeRules.isLegalMove(state, action)) actions.add(action)
                }
            }
        }
        return actions
    }

    private fun stateKey(state: BlockEscapeState): String {
        val key = StringBuilder(state.puzzle.blocks.size * 2 + 1)
        key.append(if (state.escaped) '1' else '0')
        for (puzzleBlock in state.puzzle.blocks) {
            val block = state.blocks.single { it.id == puzzleBlock.id }
            key.append(block.row.toChar())
            key.append(block.column.toChar())
        }
        return key.toString()
    }

    private fun reconstructPath(goalKey: String, parents: Map<String, ParentLink>): List<SlideBlock> {
        val reversed = ArrayList<SlideBlock>()
        var key = goalKey
        while (true) {
            val link = requireNotNull(parents[key]) { "Search path is missing a parent link" }
            val action = link.action ?: break
            reversed.add(action)
            key = requireNotNull(link.parentKey) { "Search path is missing a parent state" }
        }
        reversed.reverse()
        return reversed
    }

    private data class ParentLink(val parentKey: String?, val action: SlideBlock?)
}
