package com.datathecodie.witgrid.ui.screens.result

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResultScreenStateTest {
    @Test
    fun resultLineReflectsThePuzzleOrMatchOutcome() {
        assertEquals(R.string.result_solved, resultLineResource(null, isMatch = false))
        assertEquals(R.string.result_won, resultLineResource(MatchOutcome.WIN, isMatch = true))
        assertEquals(R.string.result_lost, resultLineResource(MatchOutcome.LOSS, isMatch = true))
        assertEquals(R.string.result_draw, resultLineResource(MatchOutcome.DRAW, isMatch = true))
    }

    @Test
    fun detailsStartCollapsedAndToggleInPlace() {
        val initial = ResultDetailsState()
        assertFalse(initial.expanded)
        assertTrue(initial.toggle().expanded)
        assertFalse(initial.toggle().toggle().expanded)
    }
}
