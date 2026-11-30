package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Random playouts from sampled positions. [determinise] must sample only from what the acting seat
 * knows, keeping its legal actions and the current turn intact. [terminalOutcome] gives the
 * completed match's result from that seat's or its team's perspective. [stepCap] supplies the
 * maximum number of applied actions in a playout, and [estimate] scores a nonterminal position in
 * the same integer scale as terminal outcomes (+100 for a win, 0 for a draw, -100 for a loss).
 *
 * [applyAction] can use the supplied stream for random events after a decision. If the sampled
 * state already contains those events, the default applies the engine's normal rules.
 */
class DeterminisedMonteCarlo<P : Any, S : Any, A : Any>(
    private val engine: MatchEngine<P, S, A>,
    private val determinise: (S, MatchPlayer, SplitMix64) -> S,
    private val terminalOutcome: (S, MatchPlayer) -> MatchOutcome,
    private val stepCap: (S, MatchPlayer) -> Int,
    private val estimate: (S, MatchPlayer) -> Int,
    private val applyAction: (S, A, SplitMix64) -> S = { state, action, _ ->
        engine.applyAction(state, action)
    },
) {
    /**
     * Samples root actions round-robin, using one determinisation and random event stream per
     * round. A playout counts at its step cap; one cut short by [AiStrength.playoutStepBudget] is
     * also scored with [estimate]. Equal means keep the engine's legal-action order. [seed] must
     * come from this match state, such as the match seed combined with its move count, and must not
     * be constant.
     */
    fun chooseAction(state: S, strength: AiStrength, seed: Long): A? {
        val player = engine.sideToMove(state) ?: return null
        val legal = engine.legalActions(state)
        check(legal.isNotEmpty())
        if (legal.size == 1) return legal.single()

        val rng = SplitMix64(seed)
        val budget = NodeBudget(strength.playoutStepBudget)
        val candidates = legal.map { SampledAction(it) }
        // A partial final pass must not always give the first legal actions extra steps.
        var firstActionIndex = rng.nextInt(legal.size)
        while (!budget.exhausted) {
            val sampledState = determinise(state, player, rng)
            val maximumSteps = stepCap(sampledState, player)
            require(maximumSteps > 0)
            val roundSeed = rng.nextLong()
            val playouts = legal.mapIndexed { index, action ->
                Playout(index, action, sampledState, player, maximumSteps, SplitMix64(roundSeed))
            }

            var hasActivePlayout = true
            while (hasActivePlayout && !budget.exhausted) {
                hasActivePlayout = false
                for (offset in playouts.indices) {
                    val index = (firstActionIndex + offset) % playouts.size
                    val playout = playouts[index]
                    if (playout.finished) continue
                    hasActivePlayout = true
                    if (!budget.visit()) break
                    val score = playout.advance()
                    if (score != null) {
                        candidates[playout.candidateIndex].record(score)
                        playout.finished = true
                    }
                }
                firstActionIndex = (firstActionIndex + 1) % playouts.size
            }

            if (budget.exhausted) {
                for (playout in playouts) {
                    if (!playout.finished && playout.steps > 0) {
                        candidates[playout.candidateIndex].record(estimate(playout.state, player))
                        playout.finished = true
                    }
                }
            }
        }
        val scores = Comparator<SampledAction<A>> { first, second ->
            first.compareMean(second)
        }
        return selectScoredAction(candidates.filter { it.samples > 0 }, scores, strength, rng)?.action
    }

    private inner class Playout(
        val candidateIndex: Int,
        private val rootAction: A,
        initialState: S,
        private val player: MatchPlayer,
        private val maximumSteps: Int,
        private val rng: SplitMix64,
    ) {
        var state = initialState
            private set
        var steps = 0
            private set
        var finished = false

        fun advance(): Int? {
            val action = if (steps == 0) {
                rootAction
            } else {
                val actions = engine.legalActions(state)
                check(actions.isNotEmpty())
                actions[rng.nextInt(actions.size)]
            }
            state = applyAction(state, action, rng)
            steps++

            if (engine.sideToMove(state) == null) {
                return when (terminalOutcome(state, player)) {
                    MatchOutcome.WIN -> TERMINAL_SCORE
                    MatchOutcome.DRAW -> 0
                    MatchOutcome.LOSS -> -TERMINAL_SCORE
                    MatchOutcome.ONGOING -> error("Expected a terminal outcome")
                }
            }
            return if (steps >= maximumSteps) estimate(state, player) else null
        }
    }

    private inner class SampledAction<T>(val action: T) {
        var total = 0L
            private set
        var samples = 0
            private set

        fun record(score: Int) {
            total += score.toLong()
            samples++
        }

        fun compareMean(other: SampledAction<T>): Int {
            val thisWhole = total / samples
            val otherWhole = other.total / other.samples
            if (thisWhole != otherWhole) return thisWhole.compareTo(otherWhole)
            val thisRemainder = total % samples
            val otherRemainder = other.total % other.samples
            return (thisRemainder * other.samples.toLong())
                .compareTo(otherRemainder * samples.toLong())
        }
    }

    private companion object {
        const val TERMINAL_SCORE = 100
    }
}
