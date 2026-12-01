package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Test

class HeartsTuneTest {
    @Test fun tune() {
        for (e in listOf(40, 60, 80)) for (m in listOf(10, 20, 30, 45)) {
            HeartsAi.tuneCareless = intArrayOf(e, m, 0, 0)
            println("E$e M$m: ${compare(Pack.MEDIUM, Pack.EASY, 300)}/300")
        }
        for (m in listOf(10, 20, 30, 45)) for (h in listOf(0, 5, 10)) {
            HeartsAi.tuneCareless = intArrayOf(0, m, h, 0)
            println("M$m H$h: ${compare(Pack.HARD, Pack.MEDIUM, 300)}/300")
        }
        for ((b, n) in listOf(2_000 to 24, 8_000 to 96, 24_000 to 200)) for (h in listOf(0, 5, 10)) {
            HeartsAi.tuneCareless = intArrayOf(0, 0, h, 0); HeartsAi.tuneBudget = b; HeartsAi.tuneSamples = n
            println("H$h X$b: ${compare(Pack.EXPERT, Pack.HARD, 200)}/200")
        }
    }

    private fun compare(stronger: Pack, weaker: Pack, games: Int): Int {
        val wins = java.util.concurrent.atomic.AtomicInteger()
        java.util.stream.IntStream.range(0, games).parallel().forEach { game ->
            val seats = if (game % 2 == 0) setOf(0, 2) else setOf(1, 3)
            var state = HeartsEngine.initialState(HeartsEngine.newMatch(910_003L + game, Pack.EASY))
            while (HeartsEngine.outcome(state) == MatchOutcome.ONGOING) {
                val pack = if (state.turn in seats) stronger else weaker
                state = HeartsEngine.applyAction(state, checkNotNull(HeartsEngine.computerAction(state, pack)))
            }
            val low = state.scores.min()
            if (state.scores.indices.filter { state.scores[it] == low }.all { it in seats }) wins.incrementAndGet()
        }
        return wins.get()
    }
}
