package com.datathecodie.witgrid.ui.screens.stats

import com.datathecodie.witgrid.domain.stats.GameStatistics
import com.datathecodie.witgrid.domain.stats.MatchStatistics
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatisticsVisibilityTest {
    @Test
    fun hidesTimeTilesUntilTimedSolveExists() {
        val statistics = GameStatistics("grid", 2, 1, null, null)

        assertEquals(
            listOf(StatisticKind.SOLVED, StatisticKind.DAILY),
            visibleStatistics(statistics),
        )
    }

    @Test
    fun hidesZeroCountTilesAndReturnsNoTilesWhenNothingHasBeenRecorded() {
        val statistics = GameStatistics("grid", 0, 0, null, null)

        assertEquals(emptyList<StatisticKind>(), visibleStatistics(statistics))
    }

    @Test
    fun showsOnlyPositiveMatchCounts() {
        val statistics = GameStatistics("match", 0, 0, null, null, MatchStatistics(2, 0, 1))

        assertEquals(
            listOf(StatisticKind.WINS, StatisticKind.DRAWS),
            visibleStatistics(statistics),
        )
    }
}
