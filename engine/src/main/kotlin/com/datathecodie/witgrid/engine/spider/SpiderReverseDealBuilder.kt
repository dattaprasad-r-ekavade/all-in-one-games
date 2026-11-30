package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.core.SplitMix64
import java.util.PriorityQueue

/** Builds seeded starting positions by walking legal Spider moves back from a completed game. */
internal object SpiderReverseDealBuilder {
    private const val MAX_EXPANDED_STATES = 12_000
    private const val CANDIDATES_PER_STATE = 8
    private const val COMPLETION_SAMPLES = 192
    private const val MAX_FRONTIER_STATES = 3_000
    private const val FRONTIER_TRIM_INTERVAL = 64

    internal data class ConstructedDeal(
        val state: SpiderState,
        val winningMoves: List<SpiderAction>,
    )

    private data class CacheKey(val bankId: String, val pack: String, val seed: Long, val difficulty: String)

    private data class ReverseNode(
        val state: SpiderState,
        val reversedMoves: List<SpiderAction>,
        val score: Int,
        val order: Long,
    )

    private data class ReverseTransition(val state: SpiderState, val action: SpiderAction)

    private val cache = LinkedHashMap<CacheKey, ConstructedDeal>()

    /** Rebuilds the same deal and known winning line for a given pack and seed. */
    fun construct(puzzle: SpiderPuzzle): ConstructedDeal {
        val cacheKey = CacheKey(puzzle.bankId, puzzle.pack.name, puzzle.seed, puzzle.difficulty)
        synchronized(cache) {
            cache[cacheKey]?.let { return it }
        }

        val result = search(puzzle)
        synchronized(cache) {
            cache[cacheKey] = result
            while (cache.size > 64) cache.remove(cache.keys.first())
        }
        return result
    }

    private fun search(puzzle: SpiderPuzzle): ConstructedDeal {
        val suits = SpiderDeal.suitsForPack(puzzle.pack)
        val copiesPerSuit = SpiderRules.TOTAL_SUIT_RUNS / suits.size
        val completedRuns = buildList {
            repeat(copiesPerSuit) {
                addAll(suits)
            }
        }
        val solved = SpiderState(
            puzzle = puzzle,
            tableau = List(SpiderRules.TABLEAU_COLUMNS) { emptyList() },
            completedRuns = completedRuns,
            stock = emptyList(),
        )
        val rng = SplitMix64(puzzle.seed xor -7046029254386353131L)
        var order = 0L
        val frontier = PriorityQueue<ReverseNode>(
            compareByDescending<ReverseNode> { it.score }.thenBy { it.order },
        )
        frontier.add(ReverseNode(solved, emptyList(), score(solved), order++))
        val seen = HashSet<String>()
        seen.add(stateKey(solved))

        var expanded = 0
        while (frontier.isNotEmpty() && expanded < MAX_EXPANDED_STATES) {
            val current = frontier.remove()
            if (isStartingShape(current.state)) {
                val winningMoves = current.reversedMoves.asReversed()
                verifyWinningLine(current.state, winningMoves)
                return ConstructedDeal(current.state, winningMoves)
            }
            expanded++

            val transitions = if (current.state.completedRunCount > 0) {
                reverseCompletions(current.state, rng)
            } else {
                reverseMoves(current.state).toMutableList().apply {
                    reverseDeal(current.state)?.let(::add)
                }
            }
            val candidates = transitions
                .asSequence()
                .filter { stateKey(it.state) !in seen }
                .sortedByDescending { score(it.state) }
                .take(CANDIDATES_PER_STATE)
                .toList()

            for (transition in candidates) {
                val key = stateKey(transition.state)
                if (!seen.add(key)) continue
                val reversedMoves = current.reversedMoves + transition.action
                frontier.add(
                    ReverseNode(
                        state = transition.state,
                        reversedMoves = reversedMoves,
                        score = score(transition.state),
                        order = order++,
                    ),
                )
            }
            if (expanded % FRONTIER_TRIM_INTERVAL == 0 && frontier.size > MAX_FRONTIER_STATES) {
                val bestNodes = frontier.toList()
                    .sortedWith(compareByDescending<ReverseNode> { it.score }.thenBy { it.order })
                    .take(MAX_FRONTIER_STATES)
                frontier.clear()
                frontier.addAll(bestNodes)
            }
        }
        throw IllegalStateException(
            "Could not construct a winnable Spider deal for ${puzzle.pack} seed ${puzzle.seed} " +
                "within $MAX_EXPANDED_STATES reverse-search states",
        )
    }

    private fun reverseCompletions(state: SpiderState, rng: SplitMix64): List<ReverseTransition> {
        if (state.completedRuns.isEmpty()) return emptyList()
        val transitions = ArrayList<ReverseTransition>()
        repeat(COMPLETION_SAMPLES) {
            val sourceColumn = rng.nextInt(SpiderRules.TABLEAU_COLUMNS)
            var targetColumn = rng.nextInt(SpiderRules.TABLEAU_COLUMNS - 1)
            if (targetColumn >= sourceColumn) targetColumn++
            val prefixLength = rng.nextInt(SpiderRules.RUN_LENGTH)
            transitions.addAll(
                reverseCompletionVariants(state, sourceColumn, targetColumn, prefixLength),
            )
        }
        return transitions.distinctBy { stateKey(it.state) }
    }

    private fun reverseCompletionVariants(
        state: SpiderState,
        sourceColumn: Int,
        targetColumn: Int,
        prefixLength: Int,
    ): List<ReverseTransition> {
        val suit = state.completedRuns.last()
        val currentSource = state.tableau[sourceColumn]
        val currentTarget = state.tableau[targetColumn]
        val sourceVariants = pileVariants(currentSource)
        val targetVariants = pileVariants(currentTarget)
        val prefix = (SpiderRules.KING_RANK downTo SpiderRules.KING_RANK - prefixLength + 1)
            .map { Card(it, suit, true) }
        val suffix = (SpiderRules.KING_RANK - prefixLength downTo SpiderRules.ACE_RANK)
            .map { Card(it, suit, true) }
        val transitions = ArrayList<ReverseTransition>()

        for (sourceBase in sourceVariants) {
            for (targetBase in targetVariants) {
                val tableau = state.tableau.map { it.toMutableList() }
                tableau[sourceColumn] = sourceBase + suffix
                tableau[targetColumn] = targetBase + prefix
                val predecessor = state.copy(
                    tableau = tableau.map { it.toList() },
                    completedRuns = state.completedRuns.dropLast(1),
                    moveCount = 0,
                    previousState = null,
                    extraUndos = 0,
                )
                val action = SpiderAction.CardMove(
                    fromColumn = sourceColumn,
                    cardIndex = sourceBase.size,
                    toColumn = targetColumn,
                )
                if (actionProduces(predecessor, action, state)) {
                    transitions.add(ReverseTransition(predecessor, action))
                }
            }
        }
        return transitions
    }

    private fun reverseMoves(state: SpiderState): List<ReverseTransition> {
        val transitions = ArrayList<ReverseTransition>()
        for (targetColumn in 0 until SpiderRules.TABLEAU_COLUMNS) {
            val target = state.tableau[targetColumn]
            if (target.isEmpty() || !target.last().faceUp) continue
            val card = target.last()
            val targetBefore = target.dropLast(1)
            if (targetBefore.isNotEmpty() &&
                (!targetBefore.last().faceUp || targetBefore.last().rank != card.rank + 1)
            ) {
                continue
            }

            for (sourceColumn in 0 until SpiderRules.TABLEAU_COLUMNS) {
                if (sourceColumn == targetColumn) continue
                val source = state.tableau[sourceColumn]
                for (sourceBefore in pileVariants(source)) {
                    val tableau = state.tableau.map { it.toMutableList() }
                    tableau[sourceColumn] = sourceBefore + card
                    tableau[targetColumn] = targetBefore
                    val predecessor = state.copy(
                        tableau = tableau.map { it.toList() },
                        moveCount = 0,
                        previousState = null,
                        extraUndos = 0,
                    )
                    val action = SpiderAction.CardMove(
                        fromColumn = sourceColumn,
                        cardIndex = sourceBefore.size,
                        toColumn = targetColumn,
                    )
                    if (actionProduces(predecessor, action, state)) {
                        transitions.add(ReverseTransition(predecessor, action))
                    }
                }
            }
        }
        return transitions.distinctBy { stateKey(it.state) }
    }

    private fun reverseDeal(state: SpiderState): ReverseTransition? {
        if (state.stock.size >= SpiderDeal.STOCK_SIZE || state.tableau.any { it.isEmpty() }) return null
        if (state.stock.size % SpiderRules.TABLEAU_COLUMNS != 0) return null
        if (state.tableau.any { !it.last().faceUp }) return null

        val tableau = state.tableau.map { it.dropLast(1) }
        val stock = state.stock.toMutableList()
        for (column in state.tableau.indices.reversed()) {
            stock.add(state.tableau[column].last().withFaceUp(false))
        }
        val predecessor = state.copy(
            tableau = tableau,
            stock = stock,
            moveCount = 0,
            previousState = null,
            extraUndos = 0,
        )
        return if (actionProduces(predecessor, SpiderAction.DealRow, state)) {
            ReverseTransition(predecessor, SpiderAction.DealRow)
        } else {
            null
        }
    }

    private fun pileVariants(pile: List<Card>): List<List<Card>> {
        if (!canHideTop(pile)) return listOf(pile)
        val hiddenTop = pile.dropLast(1) + pile.last().withFaceUp(false)
        return listOf(pile, hiddenTop)
    }

    private fun canHideTop(pile: List<Card>): Boolean =
        pile.isNotEmpty() && pile.last().faceUp && pile.dropLast(1).none { it.faceUp }

    private fun actionProduces(
        predecessor: SpiderState,
        action: SpiderAction,
        expected: SpiderState,
    ): Boolean = try {
        samePosition(SpiderRules.applyAction(predecessor, action), expected)
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun samePosition(first: SpiderState, second: SpiderState): Boolean =
        first.tableau == second.tableau &&
            first.completedRuns == second.completedRuns &&
            first.stock == second.stock

    private fun isStartingShape(state: SpiderState): Boolean {
        if (state.completedRuns.isNotEmpty() || state.stock.size != SpiderDeal.STOCK_SIZE) return false
        if (state.tableau.map { it.size } != listOf(6, 6, 6, 6, 5, 5, 5, 5, 5, 5)) return false
        if (state.stock.any { it.faceUp }) return false
        return state.tableau.all { pile ->
            pile.lastOrNull()?.faceUp == true && pile.dropLast(1).none { it.faceUp }
        }
    }

    private fun score(state: SpiderState): Int {
        val runsRemaining = state.completedRunCount
        if (runsRemaining > 0) {
            val targetAverage = (SpiderRules.TOTAL_CARDS - state.stock.size - runsRemaining * SpiderRules.RUN_LENGTH) /
                SpiderRules.TABLEAU_COLUMNS
            val pileBalancePenalty = state.tableau.sumOf { kotlin.math.abs(it.size - targetAverage) }
            var facePenalty = 0
            var singleFaceUpColumns = 0
            for (pile in state.tableau) {
                val hiddenPrefixSize = (pile.size - 6).coerceAtLeast(0)
                facePenalty += pile.take(hiddenPrefixSize).count { it.faceUp }
                facePenalty += pile.drop(hiddenPrefixSize).count { !it.faceUp }
                if (pile.count { it.faceUp } == 1 && pile.lastOrNull()?.faceUp == true) {
                    singleFaceUpColumns++
                }
            }
            return -runsRemaining * 1_000_000 - pileBalancePenalty * 100 - facePenalty * 20 + singleFaceUpColumns * 10
        }

        if (state.stock.size > SpiderDeal.STOCK_SIZE || state.stock.size % SpiderRules.TABLEAU_COLUMNS != 0) {
            return Int.MIN_VALUE / 2
        }
        val rowsToReverse = (SpiderDeal.STOCK_SIZE - state.stock.size) / SpiderRules.TABLEAU_COLUMNS
        var lengthPenalty = 0
        var facePenalty = 0
        for (columnIndex in state.tableau.indices) {
            val initialLength = if (columnIndex < 4) 6 else 5
            val expectedLength = initialLength + rowsToReverse
            val pile = state.tableau[columnIndex]
            lengthPenalty += kotlin.math.abs(pile.size - expectedLength)

            val initialCards = pile.take(initialLength.coerceAtMost(pile.size))
            if (initialCards.isNotEmpty()) {
                facePenalty += initialCards.dropLast(1).count { it.faceUp }
                if (!initialCards.last().faceUp) facePenalty++
                if (initialCards.size < initialLength) facePenalty += initialLength - initialCards.size
            } else {
                facePenalty += initialLength
            }
            val stockCards = pile.drop(initialLength.coerceAtMost(pile.size))
            facePenalty += stockCards.count { !it.faceUp }
            if (stockCards.size < rowsToReverse) facePenalty += rowsToReverse - stockCards.size
        }
        val stockFacePenalty = state.stock.count { it.faceUp }
        return -lengthPenalty * 10_000 - facePenalty * 100 - stockFacePenalty * 100 + state.stock.size * 20
    }

    private fun stateKey(state: SpiderState): String = buildString {
        for (suit in state.completedRuns) append(suit.ordinal.toChar())
        append('\u007e')
        for (column in state.tableau) {
            append(column.size.toChar())
            appendCards(this, column)
            append('\u007e')
        }
        append('\u007f')
        append(state.stock.size.toChar())
        appendCards(this, state.stock)
    }

    private fun appendCards(target: StringBuilder, cards: List<Card>) {
        for (card in cards) {
            val code = 1 + card.suit.ordinal * 28 + card.rank * 2 + (if (card.faceUp) 1 else 0)
            target.append(code.toChar())
        }
    }

    private fun verifyWinningLine(start: SpiderState, moves: List<SpiderAction>) {
        var state = start
        for (action in moves) state = SpiderRules.applyAction(state, action)
        check(SpiderRules.isWon(state)) { "Reverse-built Spider line did not reach a win" }
    }
}
