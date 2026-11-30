package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Alpha-beta node and Monte Carlo playout-step budgets, plus a chance to weaken a move. */
data class AiStrength(
    val nodeBudget: Int,
    val weakerMovePercent: Int,
    val playoutStepBudget: Int = 2_000,
) {
    init {
        require(nodeBudget > 0)
        require(weakerMovePercent in 0..100)
        require(playoutStepBudget > 0)
    }

    companion object {
        private val easy = AiStrength(
            nodeBudget = 32,
            weakerMovePercent = 95,
            playoutStepBudget = 2_000,
        )
        private val medium = AiStrength(
            nodeBudget = 128,
            weakerMovePercent = 50,
            playoutStepBudget = 8_000,
        )
        private val hard = AiStrength(
            nodeBudget = 512,
            weakerMovePercent = 20,
            playoutStepBudget = 30_000,
        )
        private val expert = AiStrength(
            nodeBudget = 4_096,
            weakerMovePercent = 0,
            playoutStepBudget = 120_000,
        )

        fun forPack(pack: Pack): AiStrength = when (pack) {
            Pack.EASY -> easy
            Pack.MEDIUM -> medium
            Pack.HARD -> hard
            Pack.EXPERT -> expert
        }
    }
}

internal class NodeBudget(private var remaining: Int) {
    fun visit(): Boolean {
        if (remaining == 0) return false
        remaining--
        return true
    }

    val exhausted: Boolean get() = remaining == 0
}

internal fun <T> selectScoredAction(
    candidates: List<T>,
    scores: Comparator<T>,
    strength: AiStrength,
    rng: SplitMix64,
): T? {
    val ordered = candidates.sortedWith(scores.reversed())
    val best = ordered.firstOrNull() ?: return null
    if (strength.weakerMovePercent > 0 && rng.nextInt(100) < strength.weakerMovePercent) {
        val nextBest = ordered.asSequence()
            .filter { scores.compare(it, best) < 0 }
            .take(2)
            .toList()
        if (nextBest.isNotEmpty()) return nextBest[rng.nextInt(nextBest.size)]
    }
    return best
}
