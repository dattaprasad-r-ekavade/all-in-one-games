package com.datathecodie.witgrid.games.fourinrow

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FourInRowBoardInputTest {
    @Test
    fun columnActionsPlayAWinningFixtureToTheEnd() {
        var state = FourInRowEngine.initialState(FourInRowEngine.newMatch(1L, Pack.EASY))
        val fixtureColumns = listOf(0, 1, 0, 1, 0, 1, 0)

        fixtureColumns.forEach { column ->
            val humanTurn = FourInRowEngine.sideToMove(state)?.isHuman == true
            val action = dropActionForColumn(state, column, enabled = humanTurn)
            assertEquals(FourInRowAction.Drop(column), action)
            state = FourInRowEngine.applyAction(state, requireNotNull(action))
        }

        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(state))
        assertTrue(FourInRowEngine.legalActions(state).isEmpty())
        assertNull(dropActionForColumn(state, 0, enabled = true))
    }

    @Test
    fun unavailableOrInvalidColumnsDoNotCreateActions() {
        val state = FourInRowEngine.initialState(FourInRowEngine.newMatch(1L, Pack.EASY))

        assertNull(dropActionForColumn(state, 0, enabled = false))
        assertNull(dropActionForColumn(state, -1, enabled = true))
        assertNull(dropActionForColumn(state, FourInRowEngine.COLUMNS, enabled = true))
    }
}
