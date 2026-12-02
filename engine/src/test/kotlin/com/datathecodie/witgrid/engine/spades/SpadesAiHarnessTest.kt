package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class SpadesAiHarnessTest {
    @Test
    fun eachStrengthBeatsTheOneBelowInOneHundredPartnerMatches() {
        assumeTrue(System.getenv(HARNESS_ENVIRONMENT_VARIABLE) == "1")

        val packs = listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD, Pack.EXPERT)
        val comparisons = packs.zipWithNext().map { (weaker, stronger) ->
            Triple(stronger, weaker, compare(stronger, weaker))
        }
        for ((stronger, weaker, results) in comparisons) {
            val winTenthsOfPercent = results.strongerWins * 1_000 / GAME_COUNT
            val strongerMilliseconds = results.strongerNanos / NANOS_PER_MILLISECOND
            val weakerMilliseconds = results.weakerNanos / NANOS_PER_MILLISECOND
            println(
                "$stronger over $weaker: ${winTenthsOfPercent / 10}.${winTenthsOfPercent % 10}% " +
                    "(${results.strongerWins}/$GAME_COUNT wins); " +
                    "slowest $stronger move ${strongerMilliseconds}ms, $weaker move ${weakerMilliseconds}ms",
            )
        }
        for ((stronger, weaker, results) in comparisons) {
            assertTrue(
                results.strongerWins * 100 > GAME_COUNT * 60,
                "$stronger must win more than 60% against $weaker",
            )
            assertTrue(
                maxOf(results.strongerNanos, results.weakerNanos) < NANOS_PER_SECOND,
                "$stronger or $weaker took at least one second to choose a move",
            )
        }
    }

    private fun compare(stronger: Pack, weaker: Pack): MatchResults {
        var strongerWins = 0
        var strongerNanos = 0L
        var weakerNanos = 0L
        repeat(GAME_COUNT) { game ->
            val strongerTeam = game % 2
            val match = SpadesEngine.newMatch(HARNESS_SEED + game, Pack.EASY)
            var state = SpadesEngine.initialState(match)
            var actions = 0
            while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
                check(actions++ < MAX_MATCH_ACTIONS) { "Match $game did not finish in $MAX_MATCH_ACTIONS actions" }
                val team = state.turn % 2
                val pack = if (team == strongerTeam) stronger else weaker
                val startedAt = System.nanoTime()
                val action = checkNotNull(SpadesEngine.computerAction(state, pack))
                val elapsed = System.nanoTime() - startedAt
                if (team == strongerTeam) {
                    strongerNanos = maxOf(strongerNanos, elapsed)
                } else {
                    weakerNanos = maxOf(weakerNanos, elapsed)
                }
                state = SpadesEngine.applyAction(state, action)
            }
            if (state.teamScores[strongerTeam] > state.teamScores[1 - strongerTeam]) {
                strongerWins++
            }
        }
        return MatchResults(strongerWins, strongerNanos, weakerNanos)
    }

    private data class MatchResults(val strongerWins: Int, val strongerNanos: Long, val weakerNanos: Long)

    private companion object {
        const val HARNESS_ENVIRONMENT_VARIABLE = "WITGRID_SPADES_AI_HARNESS"
        const val GAME_COUNT = 100
        const val HARNESS_SEED = 58_721L
        const val MAX_MATCH_ACTIONS = 5_000
        const val NANOS_PER_MILLISECOND = 1_000_000L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
