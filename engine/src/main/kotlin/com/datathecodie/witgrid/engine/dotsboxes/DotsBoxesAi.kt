package com.datathecodie.witgrid.engine.dotsboxes

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchPlayer

/** Four deterministic search strengths and the chain-aware position score for Dots and Boxes. */
internal object DotsBoxesAi {
    private val search = AlphaBeta(
        engine = DotsBoxesEngine,
        evaluate = ::evaluate,
        movePriority = ::movePriority,
    )

    /** The tie-break seed changes with the match's move count and is stable after saving. */
    fun chooseAction(state: DotsBoxesState, strength: AiStrength): DrawLine? {
        val seed = state.match.seed xor state.turnCount.toLong()
        return search.chooseAction(state, strength, seed)
    }

    internal fun chainLengths(state: DotsBoxesState): List<Int> {
        val rows = state.match.boxRows
        val sideCounts = List(rows * rows) { box -> boxSideCount(state, box) }
        val visited = BooleanArray(sideCounts.size)
        val lengths = mutableListOf<Int>()

        for (box in sideCounts.indices) {
            if (sideCounts[box] != 2 || visited[box]) continue

            val pending = mutableListOf(box)
            visited[box] = true
            var chainLength = 0
            while (pending.isNotEmpty()) {
                val current = pending.removeAt(pending.lastIndex)
                chainLength++
                for (neighbor in connectedBoxes(state, current)) {
                    if (sideCounts[neighbor] == 2 && !visited[neighbor]) {
                        visited[neighbor] = true
                        pending += neighbor
                    }
                }
            }
            lengths += chainLength
        }
        return lengths
    }

    private fun evaluate(state: DotsBoxesState, perspective: MatchPlayer): Int {
        val otherPlayerId = 1 - perspective.id
        val material = (
            DotsBoxesEngine.score(state, perspective.id) -
                DotsBoxesEngine.score(state, otherPlayerId)
            ) * BOX_SCORE
        val actingPlayer = DotsBoxesEngine.sideToMove(state) ?: return material
        val actionCount = DotsBoxesEngine.legalActions(state).count { action ->
            adjacentBoxes(state.match.boxRows, action.edge).none { box ->
                state.boxOwners[box] == 0 && boxSideCount(state, box) == 2
            }
        }
        val turnSign = if (actingPlayer.id == perspective.id) 1 else -1

        if (actionCount > 0) {
            return material + turnSign * actionCount.coerceAtMost(MAX_SAFE_ACTION_BONUS)
        }

        // With no safe edge, the player to move must open one chain for the other player.
        val chainSwing = chainLengths(state).sumOf { openingSwing(it) }
        return material + turnSign * chainSwing * CHAIN_SCORE
    }

    private fun movePriority(state: DotsBoxesState, action: DrawLine): Int {
        val adjacent = adjacentBoxes(state.match.boxRows, action.edge)
        val captures = adjacent.count { box ->
            state.boxOwners[box] == 0 && boxSideCount(state, box) == 3
        }
        val newThreats = adjacent.count { box ->
            state.boxOwners[box] == 0 && boxSideCount(state, box) == 2
        }
        val oneSideBoxes = adjacent.count { box ->
            state.boxOwners[box] == 0 && boxSideCount(state, box) == 1
        }
        return captures * CAPTURE_PRIORITY - newThreats * THREAT_PENALTY - oneSideBoxes
    }

    private fun openingSwing(chainLength: Int): Int = when (chainLength) {
        1 -> -1
        2 -> -2
        else -> 4 - chainLength
    }

    private fun boxSideCount(state: DotsBoxesState, box: Int): Int =
        boxEdges(state.match.boxRows, box).count { DotsBoxesEngine.isDrawn(state, it) }

    private fun boxEdges(rows: Int, box: Int): List<DotsBoxesEdge> {
        val row = box / rows
        val column = box % rows
        return listOf(
            DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column),
            DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row + 1, column),
            DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column),
            DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column + 1),
        )
    }

    private fun adjacentBoxes(rows: Int, edge: DotsBoxesEdge): List<Int> =
        when (edge.orientation) {
            DotsBoxesEdgeOrientation.HORIZONTAL -> buildList {
                if (edge.row > 0) add((edge.row - 1) * rows + edge.column)
                if (edge.row < rows) add(edge.row * rows + edge.column)
            }
            DotsBoxesEdgeOrientation.VERTICAL -> buildList {
                if (edge.column > 0) add(edge.row * rows + edge.column - 1)
                if (edge.column < rows) add(edge.row * rows + edge.column)
            }
        }

    private fun connectedBoxes(state: DotsBoxesState, box: Int): List<Int> {
        val rows = state.match.boxRows
        val row = box / rows
        val column = box % rows
        return buildList {
            if (row > 0) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column)
                if (!DotsBoxesEngine.isDrawn(state, edge)) add(box - rows)
            }
            if (row + 1 < rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row + 1, column)
                if (!DotsBoxesEngine.isDrawn(state, edge)) add(box + rows)
            }
            if (column > 0) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column)
                if (!DotsBoxesEngine.isDrawn(state, edge)) add(box - 1)
            }
            if (column + 1 < rows) {
                val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column + 1)
                if (!DotsBoxesEngine.isDrawn(state, edge)) add(box + 1)
            }
        }
    }

    private const val BOX_SCORE = 10_000
    private const val CHAIN_SCORE = 50
    private const val CAPTURE_PRIORITY = 1_000_000
    private const val THREAT_PENALTY = 10_000
    private const val MAX_SAFE_ACTION_BONUS = 20
}
