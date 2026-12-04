package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.engine.core.Cell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FirstLevelSpotlightTest {
    @Test
    fun spotlightShowsNextStepUntilThreeMovesThenStops() {
        val cells = setOf(Cell(2), Cell(5))
        assertEquals(cells, firstLevelSpotlightCells(true, 0, cells))
        assertEquals(cells, firstLevelSpotlightCells(true, 2, cells))
        assertEquals(emptySet<Cell>(), firstLevelSpotlightCells(true, 3, cells))
        assertEquals(emptySet<Cell>(), firstLevelSpotlightCells(false, 0, cells))
    }
}
