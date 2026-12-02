package com.datathecodie.witgrid.ui.screens.stats

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatisticsLayoutTest {
    @Test
    fun usesTwoColumnsWhenMetricsRemainReadableAtCurrentFontScale() {
        assertEquals(2, statisticsColumnCount(440f, 2f))
        assertEquals(1, statisticsColumnCount(439f, 2f))
    }
}
