package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Iterative-deepening search for two opposed seats in a perfect-information game.
 * [evaluate] scores a nonterminal position from the root player's perspective, higher is better.
 * [movePriority] orders actions for the acting seat, with higher values searched first.
 * Both callbacks must be deterministic. Each applied successor costs one node, across all depths.
 */
class AlphaBeta<P : Any, S : Any, A : Any>(
    private val engine: MatchEngine<P, S, A>,
    private val evaluate: (S, MatchPlayer) -> Int,
    private val movePriority: (S, A) -> Int = { _, _ -> 0 },
) {
    /**
     * Uses the last complete depth. If the budget cannot finish depth one, chooses among the
     * successors it evaluated. Equal scores keep their search order. [seed] must come from this
     * match state, such as the match seed combined with its move count, and must not be constant.
     */
    fun chooseAction(state: S, strength: AiStrength, seed: Long): A? {
        val player = engine.sideToMove(state) ?: return null
        require(engine.players(engine.matchOf(state)).size == 2)
        val legal = engine.legalActions(state)
        check(legal.isNotEmpty())
        if (legal.size == 1) return legal.single()

        val budget = NodeBudget(strength.nodeBudget)
        var ordered = orderActions(state, legal)
        var candidates = emptyList<ScoredAction<A>>()
        var depth = 1
        while (!budget.exhausted) {
            val search = Search(player, budget)
            val iteration = mutableListOf<ScoredAction<A>>()
            for (action in ordered) {
                if (!budget.visit()) break
                // A full window per root action gives exact depth-limited scores for weakening.
                val score = search.score(
                    engine.applyAction(state, action),
                    depth - 1,
                    -WIN_SCORE,
                    WIN_SCORE,
                    ply = 1,
                ) ?: break
                iteration += ScoredAction(action, score)
            }
            if (iteration.size < ordered.size) {
                if (depth == 1) candidates = iteration
                break
            }
            candidates = iteration
            if (!search.reachedHorizon ||
                (strength.weakerMovePercent == 0 && iteration.any { it.score > HEURISTIC_LIMIT })
            ) {
                break
            }
            ordered = iteration.sortedByDescending { it.score }.map { it.action }
            depth++
        }

        return checkNotNull(
            selectScoredAction(candidates, compareBy { it.score }, strength, SplitMix64(seed)),
        ).action
    }

    private fun orderActions(state: S, actions: List<A>): List<A> =
        actions.sortedByDescending { movePriority(state, it) }

    private inner class Search(private val player: MatchPlayer, private val budget: NodeBudget) {
        var reachedHorizon = false
            private set

        fun score(state: S, depth: Int, lowerBound: Int, upperBound: Int, ply: Int): Int? {
            when (engine.outcome(state)) {
                MatchOutcome.WIN -> return if (player.isHuman) WIN_SCORE - ply else -WIN_SCORE + ply
                MatchOutcome.LOSS -> return if (player.isHuman) -WIN_SCORE + ply else WIN_SCORE - ply
                MatchOutcome.DRAW -> return 0
                MatchOutcome.ONGOING -> Unit
            }
            if (depth == 0) {
                reachedHorizon = true
                return evaluate(state, player).coerceIn(-HEURISTIC_LIMIT, HEURISTIC_LIMIT)
            }
            // Games such as Mancala may give a seat consecutive turns.
            val maximising = checkNotNull(engine.sideToMove(state)).id == player.id
            val actions = orderActions(state, engine.legalActions(state))
            check(actions.isNotEmpty())
            var lower = lowerBound
            var upper = upperBound
            var best = if (maximising) -WIN_SCORE else WIN_SCORE
            for (action in actions) {
                if (!budget.visit()) return null
                val child = engine.applyAction(state, action)
                val score = score(child, depth - 1, lower, upper, ply + 1) ?: return null
                if (maximising) {
                    best = maxOf(best, score)
                    lower = maxOf(lower, best)
                } else {
                    best = minOf(best, score)
                    upper = minOf(upper, best)
                }
                if (lower >= upper) break
            }
            return best
        }
    }

    private data class ScoredAction<A>(val action: A, val score: Int)

    private companion object {
        const val WIN_SCORE = Int.MAX_VALUE
        const val HEURISTIC_LIMIT = WIN_SCORE / 2
    }
}
