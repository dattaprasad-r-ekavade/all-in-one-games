package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Random playouts from independently sampled positions. [determinise] must sample only from what
 * the acting seat knows, keeping its legal actions and the current turn intact. [terminalOutcome]
 * gives the completed match's result from that seat's or its team's perspective.
 *
 * [applyAction] can use the supplied stream for random events after a decision. If the sampled
 * state already contains those events, the default applies the engine's normal rules.
 */
class DeterminisedMonteCarlo<P : Any, S : Any, A : Any>(
    private val engine: MatchEngine<P, S, A>,
    private val determinise: (S, MatchPlayer, SplitMix64) -> S,
    private val terminalOutcome: (S, MatchPlayer) -> MatchOutcome,
    private val applyAction: (S, A, SplitMix64) -> S = { state, action, _ ->
        engine.applyAction(state, action)
    },
) {
    /**
     * Divides the successor budget across root actions so a long playout cannot consume another
     * action's share. Compares completed playouts by mean outcome. If none finish, uses the first
     * legal action. Equal means keep the engine's legal-action order.
     */
    fun chooseAction(state: S, strength: AiStrength, seed: Long): A? {
        val player = engine.sideToMove(state) ?: return null
        val legal = engine.legalActions(state)
        check(legal.isNotEmpty())
        if (legal.size == 1) return legal.single()

        val rng = SplitMix64(seed)
        val nodesPerAction = strength.nodeBudget / legal.size
        val extraNodes = strength.nodeBudget % legal.size
        val candidates = legal.mapIndexedNotNull { index, action ->
            val budget = NodeBudget(nodesPerAction + if (index < extraNodes) 1 else 0)
            var completed = 0
            var total = 0L
            while (!budget.exhausted) {
                val score = playout(determinise(state, player, rng), action, player, budget, rng) ?: break
                completed++
                total += score
            }
            if (completed == 0) null else SampledAction(action, total, completed)
        }
        val scores = Comparator<SampledAction<A>> { first, second ->
            (first.total * second.completed).compareTo(second.total * first.completed)
        }
        return selectScoredAction(candidates, scores, strength, rng)?.action ?: legal.first()
    }

    private fun playout(
        sampledState: S,
        rootAction: A,
        player: MatchPlayer,
        budget: NodeBudget,
        rng: SplitMix64,
    ): Int? {
        check(budget.visit())
        var state = applyAction(sampledState, rootAction, rng)
        while (engine.sideToMove(state) != null) {
            if (!budget.visit()) return null
            val actions = engine.legalActions(state)
            check(actions.isNotEmpty())
            state = applyAction(state, actions[rng.nextInt(actions.size)], rng)
        }
        return when (terminalOutcome(state, player)) {
            MatchOutcome.WIN -> 1
            MatchOutcome.DRAW -> 0
            MatchOutcome.LOSS -> -1
            MatchOutcome.ONGOING -> error("Expected a terminal outcome")
        }
    }

    private data class SampledAction<A>(val action: A, val total: Long, val completed: Int)
}
