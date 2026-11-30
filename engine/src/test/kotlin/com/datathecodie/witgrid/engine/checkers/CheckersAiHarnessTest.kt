package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class CheckersAiHarnessTest {
    @Test
    fun strongerPackBeatsThePreviousPackInTheHarness() {
        assumeTrue(System.getenv(HARNESS_ENV) == HARNESS_ENABLED)

        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(
                CheckersEngine,
                stronger,
                weaker,
                games = GAMES_PER_PAIR,
                seed = HARNESS_SEED,
                printLine = report::add,
            )

            assertEquals(GAMES_PER_PAIR, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > MINIMUM_STRONGER_WINS) { report.single() }
        }
    }

    private companion object {
        const val HARNESS_ENV = "WITGRID_CHECKERS_AI_HARNESS"
        const val HARNESS_ENABLED = "1"
        const val GAMES_PER_PAIR = 100
        const val MINIMUM_STRONGER_WINS = 60
        const val HARNESS_SEED = 42L
    }
}
