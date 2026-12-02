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
    fun columnAccessibilityListsDiscsAndFullState() {
        val initial = FourInRowEngine.initialState(FourInRowEngine.newMatch(1L, Pack.EASY))
        val partialCells = initial.cells.toMutableList().apply {
            this[0] = 0
            this[FourInRowEngine.COLUMNS] = 1
        }
        val partial = fourInRowColumnAccessibility(initial.copy(cells = partialCells), column = 0)

        assertEquals(listOf(0, 1), partial.players)
        assertEquals(false, partial.isFull)
        val fullCells = initial.cells.toMutableList()
        repeat(FourInRowEngine.ROWS) { row -> fullCells[row * FourInRowEngine.COLUMNS] = row % 2 }
        val full = fourInRowColumnAccessibility(initial.copy(cells = fullCells), column = 0)
        assertEquals(true, full.isFull)
    }

    @Test
    fun columnActionsPlayAWinningFixtureToTheEnd() {
        var state = FourInRowEngine.initialState(FourInRowEngine.newMatch(1L, Pack.EASY))
        val fixtureColumns = listOf(0, 1, 0, 1, 0, 1, 0)

        fixtureColumns.forEach { column ->
            val action = dropActionForColumn(state, column, enabled = true)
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
