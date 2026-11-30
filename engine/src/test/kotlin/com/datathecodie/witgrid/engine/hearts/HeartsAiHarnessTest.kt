package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class HeartsAiHarnessTest {
    @Test
    fun eachStrengthBeatsTheOneBelowInOneHundredMatches() {
        assumeTrue(System.getenv(HARNESS_ENVIRONMENT_VARIABLE) == "1")

        val packs = listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD, Pack.EXPERT)
        for (index in 1 until packs.size) {
            val stronger = packs[index]
            val weaker = packs[index - 1]
            val results = compare(stronger, weaker)
            val winTenthsOfPercent = results.strongerWins * 1_000 / GAME_COUNT
            val slowestMilliseconds = results.slowestActionNanos / NANOS_PER_MILLISECOND
            println(
                "$stronger over $weaker: ${winTenthsOfPercent / 10}.${winTenthsOfPercent % 10}% " +
                    "(${results.strongerWins}/$GAME_COUNT wins); slowest move ${slowestMilliseconds}ms",
            )
            assertTrue(
                results.strongerWins * 100 > GAME_COUNT * 60,
                "$stronger must win more than 60% against $weaker",
            )
            assertTrue(
                results.slowestActionNanos < NANOS_PER_SECOND,
                "$stronger took at least one second to choose a move",
            )
        }
    }

    private fun compare(stronger: Pack, weaker: Pack): MatchResults {
        var strongerWins = 0
        var slowestActionNanos = 0L
        repeat(GAME_COUNT) { game ->
            val strongerSeats = if (game % 2 == 0) setOf(0, 2) else setOf(1, 3)
            val match = HeartsEngine.newMatch(HARNESS_SEED + game, Pack.EASY)
            var state = HeartsEngine.initialState(match)
            var actions = 0
            while (HeartsEngine.outcome(state) == MatchOutcome.ONGOING) {
                check(actions++ < MAX_MATCH_ACTIONS) { "Match $game did not finish in $MAX_MATCH_ACTIONS actions" }
                val pack = if (state.turn in strongerSeats) stronger else weaker
                val startedAt = System.nanoTime()
                val action = checkNotNull(HeartsEngine.computerAction(state, pack))
                slowestActionNanos = maxOf(slowestActionNanos, System.nanoTime() - startedAt)
                state = HeartsEngine.applyAction(state, action)
            }
            val lowestScore = checkNotNull(state.scores.minOrNull())
            val winners = state.scores.indices.filter { state.scores[it] == lowestScore }
            if (winners.all { it in strongerSeats }) {
                strongerWins++
            }
        }
        return MatchResults(strongerWins, slowestActionNanos)
    }

    private data class MatchResults(val strongerWins: Int, val slowestActionNanos: Long)

    private companion object {
        const val HARNESS_ENVIRONMENT_VARIABLE = "WITGRID_HEARTS_AI_HARNESS"
        const val GAME_COUNT = 100
        const val HARNESS_SEED = 44_917L
        const val MAX_MATCH_ACTIONS = 5_000
        const val NANOS_PER_MILLISECOND = 1_000_000L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
