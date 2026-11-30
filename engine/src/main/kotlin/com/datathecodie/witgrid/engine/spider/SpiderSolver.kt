package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import java.util.PriorityQueue

/** Bounded deterministic best-first search for winning Spider play sequences. */
object SpiderSolver {
    private const val DEFAULT_MAX_EXPANDED_NODES = 40_000
    private const val MAX_SEARCH_STEPS = 180
    private const val HINT_CACHE_CAPACITY = 24_000
    private const val VERDICT_CACHE_CAPACITY = 256

    private data class VerdictCacheKey(val stateKey: String, val nodeBudget: Int)

    private data class SearchNode(
        val state: SpiderState,
        val parent: SearchNode?,
        val action: SpiderAction?,
        val depth: Int,
        val progress: Int,
        val order: Long,
    )

    data class SolveResult(
        val moves: List<SpiderAction>,
        val expandedNodes: Int,
    )

    /** A bounded search reports unknown when its node limit is reached; it never calls that a loss. */
    sealed interface SolveVerdict {
        data class Win(val result: SolveResult) : SolveVerdict

        data object Unknown : SolveVerdict
    }

    private val hintCache = object : LinkedHashMap<String, SpiderAction>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SpiderAction>?): Boolean =
            size > HINT_CACHE_CAPACITY
    }
    private val verdictCache = object : LinkedHashMap<VerdictCacheKey, SolveVerdict>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<VerdictCacheKey, SolveVerdict>?): Boolean =
            size > VERDICT_CACHE_CAPACITY
    }

    /** Finds a winning sequence within the default deterministic search budget, or returns null. */
    fun solve(state: SpiderState): List<SpiderAction>? =
        (solveVerdict(state) as? SolveVerdict.Win)?.result?.moves

    /** Searches [state]; a search limit is reported as [SolveVerdict.Unknown], never as a loss. */
    fun solveVerdict(state: SpiderState): SolveVerdict =
        solveVerdict(state, DEFAULT_MAX_EXPANDED_NODES)

    internal fun solveVerdict(state: SpiderState, maxExpandedNodes: Int): SolveVerdict {
        require(maxExpandedNodes > 0) { "Search node budget must be positive" }
        val start = canonical(state)
        if (SpiderRules.isWon(start)) {
            return SolveVerdict.Win(SolveResult(emptyList(), expandedNodes = 0))
        }
        val initialKey = stateKey(start)
        val cacheKey = VerdictCacheKey(initialKey, maxExpandedNodes)
        val useCache = maxExpandedNodes == DEFAULT_MAX_EXPANDED_NODES
        if (useCache) {
            synchronized(verdictCache) {
                verdictCache[cacheKey]?.let { return it }
            }
        }
        if (useCache) cachedWinningLine(start)?.let { moves ->
            return SolveVerdict.Win(SolveResult(moves, expandedNodes = 0)).also {
                synchronized(verdictCache) { verdictCache[cacheKey] = it }
            }
        }

        var sequence = 0L
        val frontier = PriorityQueue<SearchNode>(
            compareByDescending<SearchNode> { it.progress }
                .thenBy { it.depth }
                .thenBy { it.order },
        )
        val bestDepths = HashMap<String, Int>()
        bestDepths[stateKey(start)] = 0
        frontier.add(
            SearchNode(
                state = start,
                parent = null,
                action = null,
                depth = 0,
                progress = score(start),
                order = sequence++,
            ),
        )

        var expanded = 0
        while (frontier.isNotEmpty()) {
            val current = frontier.remove()
            val currentKey = stateKey(current.state)
            if (bestDepths[currentKey] != current.depth) continue
            if (SpiderRules.isWon(current.state)) {
                val moves = pathFrom(current)
                val result = SolveResult(moves, expandedNodes = expanded)
                if (useCache) rememberWinningLine(start, moves)
                return SolveVerdict.Win(result).also {
                    if (useCache) synchronized(verdictCache) { verdictCache[cacheKey] = it }
                }
            }
            if (expanded >= maxExpandedNodes) {
                return SolveVerdict.Unknown.also {
                    if (useCache) synchronized(verdictCache) { verdictCache[cacheKey] = it }
                }
            }
            expanded++
            if (current.depth >= MAX_SEARCH_STEPS) continue

            for (action in legalActions(current.state)) {
                val next = canonical(SpiderRules.applyAction(current.state, action))
                val key = stateKey(next)
                val nextDepth = current.depth + 1
                val priorDepth = bestDepths[key]
                if (priorDepth != null && priorDepth <= nextDepth) continue
                if (priorDepth == null && bestDepths.size >= maxExpandedNodes) {
                    return SolveVerdict.Unknown.also {
                        if (useCache) synchronized(verdictCache) { verdictCache[cacheKey] = it }
                    }
                }
                if (frontier.size >= maxExpandedNodes) {
                    return SolveVerdict.Unknown.also {
                        if (useCache) synchronized(verdictCache) { verdictCache[cacheKey] = it }
                    }
                }
                bestDepths[key] = nextDepth
                frontier.add(
                    SearchNode(
                        state = next,
                        parent = current,
                        action = action,
                        depth = nextDepth,
                        progress = score(next),
                        order = sequence++,
                    ),
                )
            }
        }
        return SolveVerdict.Unknown.also {
            if (useCache) synchronized(verdictCache) { verdictCache[cacheKey] = it }
        }
    }

    /** Returns the first move from a known winning line, solving the position if needed. */
    fun hintAction(state: SpiderState): SpiderAction? {
        if (SpiderRules.isWon(state)) return null
        if (state.moveCount > 0 && state.extraUndos == 0 && SpiderRules.isDeadlocked(state)) return null
        val key = stateKey(canonical(state))
        synchronized(hintCache) {
            hintCache[key]?.let { return it }
        }
        val verdict = solveVerdict(state)
        return (verdict as? SolveVerdict.Win)?.result?.moves?.firstOrNull()
    }

    private fun rememberWinningLine(start: SpiderState, moves: List<SpiderAction>) {
        var state = canonical(start)
        synchronized(hintCache) {
            for (action in moves) {
                hintCache[stateKey(state)] = action
                state = canonical(SpiderRules.applyAction(state, action))
            }
        }
    }

    private fun cachedWinningLine(start: SpiderState): List<SpiderAction>? {
        var state = start
        val moves = ArrayList<SpiderAction>()
        val seen = HashSet<String>()
        synchronized(hintCache) {
            while (!SpiderRules.isWon(state)) {
                val key = stateKey(state)
                if (!seen.add(key)) return null
                val action = hintCache[key] ?: return null
                moves.add(action)
                state = canonical(SpiderRules.applyAction(state, action))
            }
        }
        return moves
    }

    private fun pathFrom(node: SearchNode): List<SpiderAction> {
        val reversed = ArrayList<SpiderAction>(node.depth)
        var current: SearchNode? = node
        while (current != null) {
            current.action?.let(reversed::add)
            current = current.parent
        }
        reversed.reverse()
        return reversed
    }

    private fun canonical(state: SpiderState): SpiderState =
        state.copy(moveCount = 0, previousState = null, extraUndos = 0)

    /** Records a verified constructive line so hints remain available when bounded search stalls. */
    internal fun rememberKnownWinningLine(start: SpiderState, moves: List<SpiderAction>) {
        var state = canonical(start)
        for (action in moves) {
            state = canonical(SpiderRules.applyAction(state, action))
        }
        require(SpiderRules.isWon(state)) { "Constructive Spider line does not reach a win" }
        rememberWinningLine(start, moves)
    }

    private fun legalActions(state: SpiderState): List<SpiderAction> = buildList {
        for (fromColumn in 0 until SpiderRules.TABLEAU_COLUMNS) {
            val source = state.tableau[fromColumn]
            if (source.isEmpty()) continue

            var firstMovableIndex = source.lastIndex
            while (firstMovableIndex > 0) {
                val upper = source[firstMovableIndex - 1]
                val lower = source[firstMovableIndex]
                if (!upper.faceUp || upper.suit != lower.suit || upper.rank != lower.rank + 1) break
                firstMovableIndex--
            }

            for (cardIndex in firstMovableIndex..source.lastIndex) {
                val baseCard = source[cardIndex]
                val sameTargetPiles = HashSet<List<Card>>()
                for (toColumn in 0 until SpiderRules.TABLEAU_COLUMNS) {
                    if (toColumn == fromColumn) continue
                    val target = state.tableau[toColumn]
                    if (!SpiderRules.isTableauPlacementLegal(target, baseCard)) continue
                    if (!sameTargetPiles.add(target)) continue
                    if (cardIndex == 0 && target.isEmpty()) continue
                    add(SpiderAction.CardMove(fromColumn, cardIndex, toColumn))
                }
            }
        }
        if (SpiderRules.canDealRow(state)) add(SpiderAction.DealRow)
    }

    private fun score(state: SpiderState): Int {
        var faceUpCount = 0
        var sameSuitLinks = 0
        var emptyColumns = 0
        for (column in state.tableau) {
            if (column.isEmpty()) {
                emptyColumns++
                continue
            }
            faceUpCount += column.count { it.faceUp }
            for (index in 0 until column.lastIndex) {
                val upper = column[index]
                val lower = column[index + 1]
                if (upper.faceUp && lower.faceUp && upper.suit == lower.suit && upper.rank == lower.rank + 1) {
                    sameSuitLinks++
                }
            }
        }
        val rowsLeft = state.stock.size / SpiderRules.TABLEAU_COLUMNS
        return state.completedRunCount * 10_000 +
            faceUpCount * 250 +
            sameSuitLinks * 80 +
            emptyColumns * 40 -
            rowsLeft * 120
    }

    private fun stateKey(state: SpiderState): String = buildString {
        append(state.completedRunCount.toChar())
        for (column in state.tableau) {
            append('\u007e')
            append(column.size.toChar())
            appendCards(this, column)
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
}
