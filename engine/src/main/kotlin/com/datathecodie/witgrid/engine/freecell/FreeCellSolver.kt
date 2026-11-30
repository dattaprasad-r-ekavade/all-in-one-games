package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import java.util.ArrayDeque
import java.util.PriorityQueue

/** Searches for a winning action sequence with deterministic node budgets. */
object FreeCellSolver {
    private const val HINT_SEARCH_NODES = 50_000
    private const val HINT_BREADTH_FIRST_NODES = 8_000
    private const val SMALL_HINT_STATE_CARDS = 10
    private const val GENERATION_SEARCH_NODES = 50_000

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

    private data class PrioritySearchNode(
        val state: FreeCellState,
        val parentIndex: Int,
        val actionsFromParent: List<CardMove>,
        val depth: Int,
        val fewestEmptyFreeCells: Int,
        val priority: Long,
    )

    private data class SafeFoundationResult(
        val state: FreeCellState,
        val moves: List<CardMove>,
        val fewestEmptyFreeCells: Int,
    )

    /** Keeps breadth-first search for small hint states, where its shortest line is affordable. */
    fun solve(state: FreeCellState): List<CardMove>? {
        val result = if (FreeCellRules.TOTAL_CARDS - state.totalFoundationCards <= SMALL_HINT_STATE_CARDS) {
            solveDetailed(state, HINT_BREADTH_FIRST_NODES)
        } else {
            null
        }
        return (result ?: solvePrioritized(state, HINT_SEARCH_NODES))?.moves
    }

    internal fun solveForGeneration(state: FreeCellState): SolveResult? =
        solvePrioritized(state, GENERATION_SEARCH_NODES)

    /** Returns the shortest line within [maxNodes], used only for small remaining hint states. */
    internal fun solveDetailed(state: FreeCellState, maxNodes: Int): SolveResult? {
        require(maxNodes > 0) { "Search limit must be positive" }

        val start = state.copy(moveCount = 0, previousState = null, extraUndos = 0)
        val nodes = ArrayList<SearchNode>()
        val frontier = ArrayDeque<Int>()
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
        frontier.addLast(0)
        visited.add(stateKey(start))

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxNodes) {
            val nodeIndex = frontier.removeFirst()
            val node = nodes[nodeIndex]
            explored++
            if (FreeCellRules.isWon(node.state)) {
                return SolveResult(
                    moves = reconstructBreadthFirstPath(nodes, nodeIndex),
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
                frontier.addLast(nextIndex)
            }
        }
        return null
    }

    private fun solvePrioritized(state: FreeCellState, maxNodes: Int): SolveResult? {
        require(maxNodes > 0) { "Search limit must be positive" }

        val start = state.copy(moveCount = 0, previousState = null, extraUndos = 0)
        val normalizedStart = moveSafeCardsToFoundations(start)
        val nodes = ArrayList<PrioritySearchNode>()
        val frontier = PriorityQueue<Int> { firstIndex, secondIndex ->
            val first = nodes[firstIndex]
            val second = nodes[secondIndex]
            val scoreOrder = first.priority.compareTo(second.priority)
            if (scoreOrder != 0) scoreOrder else firstIndex.compareTo(secondIndex)
        }
        val bestDepth = HashMap<String, Int>()
        val initialFewestEmpty = minOf(start.emptyFreeCellCount, normalizedStart.fewestEmptyFreeCells)
        nodes.add(
            PrioritySearchNode(
                state = normalizedStart.state,
                parentIndex = -1,
                actionsFromParent = normalizedStart.moves,
                depth = normalizedStart.moves.size,
                fewestEmptyFreeCells = initialFewestEmpty,
                priority = priorityScore(normalizedStart.state, normalizedStart.moves.size),
            ),
        )
        frontier.add(0)
        bestDepth[searchKey(normalizedStart.state, initialFewestEmpty)] = normalizedStart.moves.size

        var explored = 0
        while (frontier.isNotEmpty() && explored < maxNodes) {
            val nodeIndex = frontier.remove()
            val node = nodes[nodeIndex]
            val nodeKey = searchKey(node.state, node.fewestEmptyFreeCells)
            if (bestDepth[nodeKey] != node.depth) continue

            explored++
            if (FreeCellRules.isWon(node.state)) {
                return SolveResult(
                    moves = reconstructPriorityPath(nodes, nodeIndex),
                    exploredNodes = explored,
                    fewestEmptyFreeCells = node.fewestEmptyFreeCells,
                )
            }

            for (action in legalActions(node.state)) {
                val afterAction = FreeCellRules.applyAction(node.state, action).copy(
                    moveCount = 0,
                    previousState = null,
                    extraUndos = 0,
                )
                val normalized = moveSafeCardsToFoundations(afterAction)
                val fewestEmpty = minOf(
                    node.fewestEmptyFreeCells,
                    afterAction.emptyFreeCellCount,
                    normalized.fewestEmptyFreeCells,
                )
                val actions = listOf(action) + normalized.moves
                val depth = node.depth + actions.size
                val key = searchKey(normalized.state, fewestEmpty)
                if (depth >= (bestDepth[key] ?: Int.MAX_VALUE)) continue
                if (nodes.size >= maxNodes) break

                bestDepth[key] = depth
                val nextIndex = nodes.size
                nodes.add(
                    PrioritySearchNode(
                        state = normalized.state,
                        parentIndex = nodeIndex,
                        actionsFromParent = actions,
                        depth = depth,
                        fewestEmptyFreeCells = fewestEmpty,
                        priority = priorityScore(normalized.state, depth),
                    ),
                )
                frontier.add(nextIndex)
            }
        }
        return null
    }

    private fun moveSafeCardsToFoundations(state: FreeCellState): SafeFoundationResult {
        var current = state
        val moves = ArrayList<CardMove>()
        var fewestEmpty = current.emptyFreeCellCount

        while (true) {
            val action = safeFoundationAction(current) ?: break
            current = FreeCellRules.applyAction(current, action).copy(
                moveCount = 0,
                previousState = null,
                extraUndos = 0,
            )
            moves.add(action)
            fewestEmpty = minOf(fewestEmpty, current.emptyFreeCellCount)
        }

        return SafeFoundationResult(current, moves, fewestEmpty)
    }

    private fun safeFoundationAction(state: FreeCellState): CardMove? {
        for (freeCellIndex in state.freeCells.indices) {
            val card = state.freeCells[freeCellIndex] ?: continue
            if (card.faceUp &&
                FreeCellRules.isFoundationPlacementLegal(state.foundations, card) &&
                isSafeFoundationCard(state, card)
            ) {
                return CardMove.FreeCellToFoundation(freeCellIndex)
            }
        }
        for (column in 0 until FreeCellRules.TABLEAU_COLUMNS) {
            val card = state.tableau[column].lastOrNull() ?: continue
            if (card.faceUp &&
                FreeCellRules.isFoundationPlacementLegal(state.foundations, card) &&
                isSafeFoundationCard(state, card)
            ) {
                return CardMove.TableauToFoundation(column)
            }
        }
        return null
    }

    private fun isSafeFoundationCard(state: FreeCellState, card: Card): Boolean {
        val lowestOppositeFoundationRank = Suit.entries
            .asSequence()
            .filter { suit -> suit.isRed != card.isRed }
            .minOf { suit -> state.foundations[suit]?.lastOrNull()?.rank ?: 0 }
        return card.rank <= lowestOppositeFoundationRank + 1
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

    private fun priorityScore(state: FreeCellState, depth: Int): Long {
        val remainingFoundationCards = FreeCellRules.TOTAL_CARDS - state.totalFoundationCards
        val occupiedFreeCells = FreeCellRules.FREE_CELL_COUNT - state.emptyFreeCellCount
        val buriedLowCards = state.tableau.sumOf { pile ->
            pile.dropLast(1).sumOf { card -> if (card.rank <= 7) 8 - card.rank else 0 }
        }
        val unsafeFoundationTops = Suit.entries.count { suit ->
            val card = state.foundations[suit]?.lastOrNull()
            card != null && !isSafeFoundationCard(state, card)
        }
        return remainingFoundationCards * 10_000L +
            depth * 100L +
            occupiedFreeCells * 400L +
            buriedLowCards * 40L +
            unsafeFoundationTops * 25_000L -
            state.emptyTableauColumnCount * 500L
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

    private fun searchKey(state: FreeCellState, fewestEmptyFreeCells: Int): String =
        stateKey(state) + fewestEmptyFreeCells.toChar()

    private fun cardCode(card: Card): Char =
        (card.suit.ordinal * FreeCellRules.KING_RANK + card.rank + (if (card.faceUp) 0 else 53)).toChar()

    private fun reconstructBreadthFirstPath(nodes: List<SearchNode>, goalIndex: Int): List<CardMove> {
        val reversed = ArrayList<CardMove>()
        var currentIndex = goalIndex
        while (nodes[currentIndex].parentIndex >= 0) {
            reversed.add(requireNotNull(nodes[currentIndex].action))
            currentIndex = nodes[currentIndex].parentIndex
        }
        reversed.reverse()
        return reversed
    }

    private fun reconstructPriorityPath(nodes: List<PrioritySearchNode>, goalIndex: Int): List<CardMove> {
        val reversed = ArrayList<List<CardMove>>()
        var currentIndex = goalIndex
        while (nodes[currentIndex].parentIndex >= 0) {
            reversed.add(nodes[currentIndex].actionsFromParent)
            currentIndex = nodes[currentIndex].parentIndex
        }
        reversed.add(nodes[currentIndex].actionsFromParent)
        reversed.reverse()
        return reversed.flatten()
    }
}
