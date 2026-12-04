package com.datathecodie.witgrid.ui.screens.result

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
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
    fun easyLevelOneHasLevelLabel() {
        assertEquals(
            R.string.result_level_label,
            resultLevelLabelResource(
                LevelRef("binary", "BI-EASY-001", Pack.EASY, levelNumber = 1L),
            ),
        )
        assertEquals(
            R.string.result_level_label,
            resultLevelLabelResource(LevelRef("binary", "BI-EASY-001", Pack.EASY, levelNumber = 1L)),
        )
    }

    @Test
    fun detailsStartCollapsedAndToggleInPlace() {
        val initial = ResultDetailsState()
        assertFalse(initial.expanded)
        assertTrue(initial.toggle().expanded)
        assertFalse(initial.toggle().toggle().expanded)
    }
}
