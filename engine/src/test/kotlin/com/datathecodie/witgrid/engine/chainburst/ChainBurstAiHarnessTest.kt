package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class ChainBurstAiHarnessTest {
    @Test
    fun adjacentStrengthsPlayOneHundredGamesAndExpertMovesStayWithinTheBudget() {
        assumeTrue(System.getenv(HARNESS_ENVIRONMENT_VARIABLE) == HARNESS_ENABLED)
        var slowestExpertMoveNanos = 0L
        val timedEngine = object : MatchEngine<ChainBurstMatch, ChainBurstState, Place> by ChainBurstEngine {
            override fun computerAction(state: ChainBurstState, strength: Pack): Place? {
                val startedAt = System.nanoTime()
                return try {
                    ChainBurstEngine.computerAction(state, strength)
                } finally {
                    if (strength == Pack.EXPERT) {
                        slowestExpertMoveNanos = maxOf(
                            slowestExpertMoveNanos,
                            System.nanoTime() - startedAt,
                        )
                    }
                }
            }
        }

        val pairResults = Pack.entries.zipWithNext().map { (weaker, stronger) ->
            val report = mutableListOf<String>()
            val result = compareStrengths(
                engine = timedEngine,
                first = stronger,
                second = weaker,
                games = GAMES_PER_PAIR,
                seed = HARNESS_SEED + stronger.ordinal,
                printLine = report::add,
            )

            val summary = report.single()
            println(summary)
            result to summary
        }

        println("Slowest Chain Burst Expert move: ${slowestExpertMoveNanos / NANOS_PER_MILLISECOND} ms")

        for ((result, summary) in pairResults) {
            assertEquals(GAMES_PER_PAIR, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > MINIMUM_STRONGER_WINS) { summary }
        }
        assertTrue(slowestExpertMoveNanos in 1 until NANOS_PER_SECOND) {
            "Expert must choose each move in under one second"
        }
    }

    private companion object {
        const val HARNESS_ENVIRONMENT_VARIABLE = "WITGRID_CHAINBURST_AI_HARNESS"
        const val HARNESS_ENABLED = "1"
        const val GAMES_PER_PAIR = 100
        const val MINIMUM_STRONGER_WINS = 60
        const val HARNESS_SEED = 4_102L
        const val NANOS_PER_MILLISECOND = 1_000_000L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
