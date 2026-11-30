package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import java.util.ArrayDeque
import java.util.PriorityQueue

/** Searches for a winning action sequence with deterministic node budgets. */
object FreeCellSolver {
    private const val DEFAULT_SEARCH_NODES = 50_000
    private const val GENERATION_SEARCH_NODES = 12_000
    private const val GUIDED_SEARCH_NODES = 180_000

    internal data class SolveResult(
        val moves: List<CardMove>,
        val exploredNodes: Int,
        val fewestEmptyFreeCells: Int,
    )

    private data class SearchNode(
        val state: FreeCellState,
        val parentIndex: Int,
        val action: CardMove?,
        val depth: Int,
        val fewestEmptyFreeCells: Int,
    )

    /** Returns a winning line; breadth-first search supplies the shortest line when it succeeds. */
    fun solve(state: FreeCellState): List<CardMove>? =
        (solveDetailed(state, DEFAULT_SEARCH_NODES) ?: solveGuided(state, GUIDED_SEARCH_NODES))?.moves

    internal fun solveForGeneration(state: FreeCellState): SolveResult? =
        solveDetailed(state, GENERATION_SEARCH_NODES) ?: solveGuided(state, GUIDED_SEARCH_NODES)

    internal fun solveDetailed(state: FreeCellState, maxNodes: Int): SolveResult? {
        require(maxNodes > 0) { "Search limit must be positive" }

        val start = state.copy(moveCount = 0, previousState = null, extraUndos = 0)
        val nodes = ArrayList<SearchNode>()
        val frontier = PriorityQueue<Int> { firstIndex, secondIndex ->
            val first = nodes[firstIndex]
            val second = nodes[secondIndex]
            val depthOrder = first.depth.compareTo(second.depth)
            if (depthOrder != 0) {
                depthOrder
            } else {
                val foundationOrder = second.state.totalFoundationCards.compareTo(first.state.totalFoundationCards)
                if (foundationOrder != 0) foundationOrder else firstIndex.compareTo(secondIndex)
            }
        }
        val visited = HashSet<String>()
        val initialFewestEmpty = start.emptyFreeCellCount
        nodes.add(
            SearchNode(
                state = start,
                parentIndex = -1,
                action = null,
                depth = 0,
                fewestEmptyFreeCells = initialFewestEmpty,
            ),
        )
        frontier.add(0)
        visited.add(stateKey(start))

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxNodes) {
            val nodeIndex = frontier.remove()
            val node = nodes[nodeIndex]
            explored++
            if (FreeCellRules.isWon(node.state)) {
                return SolveResult(
                    moves = reconstructPath(nodes, nodeIndex),
                    exploredNodes = explored,
                    fewestEmptyFreeCells = node.fewestEmptyFreeCells,
                )
            }

            for (action in legalActions(node.state)) {
                val nextState = FreeCellRules.applyAction(node.state, action).copy(
                    moveCount = 0,
                    previousState = null,
                    extraUndos = 0,
                )
                if (!visited.add(stateKey(nextState))) continue
                if (nodes.size >= maxNodes) return null

                val nextIndex = nodes.size
                nodes.add(
                    SearchNode(
                        state = nextState,
                        parentIndex = nodeIndex,
                        action = action,
                        depth = node.depth + 1,
                        fewestEmptyFreeCells = minOf(
                            node.fewestEmptyFreeCells,
                            nextState.emptyFreeCellCount,
                        ),
                    ),
                )
                frontier.add(nextIndex)
            }
        }
        return null
    }

    private fun solveGuided(state: FreeCellState, maxNodes: Int): SolveResult? {
        val start = state.copy(moveCount = 0, previousState = null, extraUndos = 0)
        val nodes = ArrayList<SearchNode>()
        val frontier = ArrayDeque<Int>()
        val visited = HashSet<String>()
        nodes.add(
            SearchNode(
                state = start,
                parentIndex = -1,
                action = null,
                depth = 0,
                fewestEmptyFreeCells = start.emptyFreeCellCount,
            ),
        )
        frontier.addLast(0)
        visited.add(stateKey(start))

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxNodes && nodes.size < maxNodes) {
            val nodeIndex = frontier.removeLast()
            val node = nodes[nodeIndex]
            explored++
            if (FreeCellRules.isWon(node.state)) {
                return SolveResult(
                    moves = reconstructPath(nodes, nodeIndex),
                    exploredNodes = explored,
                    fewestEmptyFreeCells = node.fewestEmptyFreeCells,
                )
            }

            val actions = legalActions(node.state)
            for (action in actions.asReversed()) {
                val nextState = FreeCellRules.applyAction(node.state, action).copy(
                    moveCount = 0,
                    previousState = null,
                    extraUndos = 0,
                )
                if (!visited.add(stateKey(nextState))) continue
                if (nodes.size >= maxNodes) break

                val nextIndex = nodes.size
                nodes.add(
                    SearchNode(
                        state = nextState,
                        parentIndex = nodeIndex,
                        action = action,
                        depth = node.depth + 1,
                        fewestEmptyFreeCells = minOf(
                            node.fewestEmptyFreeCells,
                            nextState.emptyFreeCellCount,
                        ),
                    ),
                )
                frontier.addLast(nextIndex)
            }
        }
        return null
    }

    private fun legalActions(state: FreeCellState): List<CardMove> {
        val actions = ArrayList<CardMove>()

        for (freeCellIndex in state.freeCells.indices) {
            val card = state.freeCells[freeCellIndex] ?: continue
            if (card.faceUp && FreeCellRules.isFoundationPlacementLegal(state.foundations, card)) {
                actions.add(CardMove.FreeCellToFoundation(freeCellIndex))
            }
        }
        for (column in 0 until FreeCellRules.TABLEAU_COLUMNS) {
            val pile = state.tableau[column]
            val topCard = pile.lastOrNull() ?: continue
            if (topCard.faceUp && FreeCellRules.isFoundationPlacementLegal(state.foundations, topCard)) {
                actions.add(CardMove.TableauToFoundation(column))
            }
        }

        for (freeCellIndex in state.freeCells.indices) {
            val card = state.freeCells[freeCellIndex] ?: continue
            if (!card.faceUp) continue
            for (column in 0 until FreeCellRules.TABLEAU_COLUMNS) {
                if (FreeCellRules.isTableauPlacementLegal(state.tableau[column], card)) {
                    actions.add(CardMove.FreeCellToTableau(freeCellIndex, column))
                }
            }
        }

        val firstEmptyFreeCell = state.freeCells.indexOfFirst { it == null }
        for (fromColumn in 0 until FreeCellRules.TABLEAU_COLUMNS) {
            val pile = state.tableau[fromColumn]
            if (pile.isEmpty()) continue

            if (firstEmptyFreeCell >= 0 && pile.last().faceUp) {
                actions.add(CardMove.TableauToFreeCell(fromColumn, firstEmptyFreeCell))
            }

            for (startIndex in pile.lastIndex downTo 0) {
                val run = pile.subList(startIndex, pile.size)
                if (!FreeCellRules.isValidRun(run)) break
                val baseCard = run.first()
                for (toColumn in 0 until FreeCellRules.TABLEAU_COLUMNS) {
                    if (toColumn == fromColumn) continue
                    val target = state.tableau[toColumn]
                    if (startIndex == 0 && target.isEmpty()) continue
                    if (run.size > FreeCellRules.maxMovableRunSize(state, toColumn)) continue
                    if (FreeCellRules.isTableauPlacementLegal(target, baseCard)) {
                        actions.add(CardMove.TableauToTableau(fromColumn, startIndex, toColumn))
                    }
                }
            }
        }
        return actions
    }

    private fun stateKey(state: FreeCellState): String = buildString {
        val columns = state.tableau.map { pile ->
            buildString {
                for (card in pile) append(cardCode(card))
            }
        }.sorted()
        for (column in columns) append(column).append('\u0000')

        append('\u0001')
        val freeCellCodes = state.freeCells.map { card ->
            if (card == null) '\u0000' else cardCode(card)
        }.sorted()
        for (cardCode in freeCellCodes) append(cardCode)

        append('\u0002')
        for (suit in Suit.entries) {
            val foundation = state.foundations[suit].orEmpty()
            append((foundation.size + 1).toChar())
            append(((foundation.lastOrNull()?.rank ?: 0) + 1).toChar())
        }
    }

    private fun cardCode(card: Card): Char =
        (card.suit.ordinal * FreeCellRules.KING_RANK + card.rank + (if (card.faceUp) 0 else 53)).toChar()

    private fun reconstructPath(nodes: List<SearchNode>, goalIndex: Int): List<CardMove> {
        val reversed = ArrayList<CardMove>()
        var currentIndex = goalIndex
        while (nodes[currentIndex].parentIndex >= 0) {
            reversed.add(requireNotNull(nodes[currentIndex].action))
            currentIndex = nodes[currentIndex].parentIndex
        }
        reversed.reverse()
        return reversed
    }
}
