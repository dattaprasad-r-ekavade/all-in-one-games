package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card

/** Solver verdicts and hints for Spider, based on the bounded [SpiderSearch]. */
object SpiderSolver {
    internal const val DEFAULT_MAX_EXPANDED_NODES = 30_000

    data class SolveResult(
        val moves: List<SpiderAction>,
        val expandedNodes: Int,
    )

    /** An inconclusive bounded search leaves the game playable. */
    sealed interface SolveVerdict {
        data class Win(val result: SolveResult) : SolveVerdict

        data object ProvenLoss : SolveVerdict

        data object Unknown : SolveVerdict
    }

    private val hints = SpiderHints()

    /** Finds a winning sequence within the default deterministic search budget, or returns null. */
    fun solve(state: SpiderState): List<SpiderAction>? =
        (solveVerdict(state) as? SolveVerdict.Win)?.result?.moves

    fun solveVerdict(state: SpiderState): SolveVerdict =
        solveVerdict(state, DEFAULT_MAX_EXPANDED_NODES)

    internal fun solveVerdict(state: SpiderState, maxExpandedNodes: Int): SolveVerdict {
        require(maxExpandedNodes > 0) { "Search node budget must be positive" }
        if (SpiderRules.isWon(state)) return SolveVerdict.Win(SolveResult(emptyList(), 0))
        if (SpiderRules.isDeadlocked(state)) return SolveVerdict.ProvenLoss

        val result = SpiderSearch(state, maxExpandedNodes).run() ?: return SolveVerdict.Unknown
        return SolveVerdict.Win(result)
    }

    /** Returns the next usable hint, searching again if a winning line is unavailable. */
    fun hintAction(state: SpiderState): SpiderAction? = hints.hintAction(state)

    internal fun progressHint(state: SpiderState): SpiderAction? {
        val currentScore = score(state)
        return legalActions(state)
            .map { action -> action to score(SpiderRules.applyAction(state, action, recordHistory = false)) }
            .filter { (action, score) -> score > currentScore || action == SpiderAction.DealRow }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun legalActions(state: SpiderState): List<SpiderAction> = buildList {
        for ((fromColumn, source) in state.tableau.withIndex()) {
            if (source.lastOrNull()?.faceUp != true) continue

            var firstMovableIndex = source.lastIndex
            while (firstMovableIndex > 0 &&
                joinsRun(source[firstMovableIndex - 1], source[firstMovableIndex])
            ) {
                firstMovableIndex--
            }

            for (cardIndex in firstMovableIndex..source.lastIndex) {
                val baseCard = source[cardIndex]
                val sameTargetPiles = if (state.stock.isEmpty()) HashSet<List<Card>>() else null
                for ((toColumn, target) in state.tableau.withIndex()) {
                    if (toColumn == fromColumn) continue
                    if (!SpiderRules.isTableauPlacementLegal(target, baseCard)) continue
                    if (cardIndex == 0 && target.isEmpty()) continue
                    if (sameTargetPiles?.add(target) == false) continue
                    add(SpiderAction.CardMove(fromColumn, cardIndex, toColumn))
                }
            }
        }
        if (SpiderRules.canDealRow(state)) add(SpiderAction.DealRow)
    }

    private fun score(state: SpiderState): Int {
        var score = state.completedRunCount * 1_800
        var emptyColumns = 0
        for (column in state.tableau) {
            if (column.isEmpty()) {
                emptyColumns++
                continue
            }
            var runLength = 0
            for (index in column.indices) {
                val card = column[index]
                if (!card.faceUp) {
                    score -= 65
                } else {
                    runLength = if (index > 0 && joinsRun(column[index - 1], card)) runLength + 1 else 1
                    score += 6 * runLength - 15
                }
            }
        }
        return score + 90 * minOf(emptyColumns, 2) + 20 * emptyColumns
    }

    private fun joinsRun(upper: Card, lower: Card): Boolean =
        upper.faceUp && lower.faceUp && upper.suit == lower.suit && upper.rank == lower.rank + 1

    internal fun positionKey(state: SpiderState): String = buildString {
        append(state.completedRunCount.toChar())
        val columns = state.tableau.map { pile -> buildString { appendCards(pile) } }
        for (column in columns) {
            append(column.length.toChar())
            append(column)
        }
        appendCards(state.stock)
    }

    private fun StringBuilder.appendCards(cards: List<Card>) {
        for (card in cards) {
            val code = card.suit.ordinal * 26 + (card.rank - 1) * 2 + if (card.faceUp) 1 else 0
            append(code.toChar())
        }
    }
}
