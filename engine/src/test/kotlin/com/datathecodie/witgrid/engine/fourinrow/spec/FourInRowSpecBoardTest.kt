package com.datathecodie.witgrid.engine.fourinrow.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowMatch
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Board rules from plan 17.4: seven columns, six rows, drops fall to the lowest empty cell. */
class FourInRowSpecBoardTest {
    @Test
    fun boardHasSevenColumnsSixRowsAndAllColumnsOpenAtTheStart() {
        assertEquals(7, FourInRowEngine.COLUMNS)
        assertEquals(6, FourInRowEngine.ROWS)
        val state = FourInRowEngine.initialState(FourInRowMatch(1L, Pack.EASY))
        assertEquals(42, state.cells.size)
        assertEquals((0..6).map { FourInRowAction.Drop(it) }, FourInRowEngine.legalActions(state))
    }

    @Test
    fun aDropStacksOnTheLowestEmptyCellSoFourStackedTokensWin() {
        // Human tokens in column 0 win vertically only if each drop lands directly above the last one.
        // Expected WIN: human holds rows one to four of column 0; computer holds three cells of column 1.
        val state = stateAfter(listOf(0, 1, 0, 1, 0, 1, 0))
        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(state))
    }

    @Test
    fun bottomRowTokensFormAHorizontalFourOnlyIfTheyLandOnRowOne() {
        // Expected WIN: human fills columns 0 to 3 of row one; computer tokens sit on row one of columns 6 and 5.
        val state = stateAfter(listOf(0, 6, 1, 6, 2, 5, 3))
        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(state))
    }

    @Test
    fun twoDropsInOneColumnLeaveTheColumnOpen() {
        // Expected: one human and one computer token in column 0 leave rows three to six free,
        // so Drop(0) is still legal.
        val state = stateAfter(listOf(0, 0))
        assertTrue(FourInRowAction.Drop(0) in FourInRowEngine.legalActions(state))
    }

    @Test
    fun aFullColumnIsNotALegalAction() {
        // Expected: six alternating drops fill column 0 with no four (one column of alternating colours
        // cannot hold four equal tokens), so the match goes on and column 0 is removed from the legal list.
        val state = stateAfter(listOf(0, 0, 0, 0, 0, 0))
        assertEquals(MatchOutcome.ONGOING, FourInRowEngine.outcome(state))
        assertEquals((1..6).map { FourInRowAction.Drop(it) }, FourInRowEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(state, FourInRowAction.Drop(0))
        }
    }

    @Test
    fun edgeColumnsZeroAndSixAcceptDropsUntilFull() {
        // Expected: column 6 full, column 0 still open, so the legal list is columns 0 to 5.
        val state = stateAfter(listOf(6, 6, 6, 6, 6, 6))
        assertEquals((0..5).map { FourInRowAction.Drop(it) }, FourInRowEngine.legalActions(state))
    }

    @Test
    fun sidesAlternateStartingWithTheHuman() {
        val human = humanSeat()
        val computer = computerSeat()
        val opening = FourInRowEngine.initialState(FourInRowMatch(2L, Pack.HARD))
        val afterHuman = FourInRowEngine.applyAction(opening, FourInRowAction.Drop(4))
        val afterComputer = FourInRowEngine.applyAction(afterHuman, FourInRowAction.Drop(4))
        val afterHumanAgain = FourInRowEngine.applyAction(afterComputer, FourInRowAction.Drop(2))

        assertEquals(human, FourInRowEngine.sideToMove(opening))
        assertEquals(computer, FourInRowEngine.sideToMove(afterHuman))
        assertEquals(human, FourInRowEngine.sideToMove(afterComputer))
        assertEquals(computer, FourInRowEngine.sideToMove(afterHumanAgain))
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val opening = FourInRowEngine.initialState(FourInRowMatch(1L, Pack.EASY))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(opening, FourInRowAction.Drop(7))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(opening, FourInRowAction.Drop(-1))
        }
        val fullColumn = stateAfter(listOf(0, 0, 0, 0, 0, 0))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(fullColumn, FourInRowAction.Drop(0))
        }
        val finished = stateAfter(listOf(0, 6, 1, 6, 2, 5, 3))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(finished, FourInRowAction.Drop(4))
        }
    }

    @Test
    fun matchHasTwoSeatsWithExactlyOneHumanAndStableIds() {
        val match = FourInRowMatch(9L, Pack.HARD)
        val seats = FourInRowEngine.players(match)
        assertEquals(2, seats.size)
        assertEquals(1, seats.count { it.isHuman })
        assertEquals(2, seats.map { it.id }.toSet().size)
        assertEquals(seats, FourInRowEngine.players(FourInRowEngine.newMatch(9L, Pack.HARD)))

        val state = stateAfter(listOf(3, 3, 4), match)
        assertEquals(match, FourInRowEngine.matchOf(state))
        assertTrue(seats.any { it == FourInRowEngine.sideToMove(state) })
    }

    private fun humanSeat(): MatchPlayer =
        FourInRowEngine.players(FourInRowMatch(7L, Pack.MEDIUM)).single { it.isHuman }

    private fun computerSeat(): MatchPlayer =
        FourInRowEngine.players(FourInRowMatch(7L, Pack.MEDIUM)).single { !it.isHuman }

    private fun stateAfter(
        columns: List<Int>,
        match: FourInRowMatch = FourInRowMatch(7L, Pack.MEDIUM),
    ): FourInRowState {
        var state: FourInRowState = FourInRowEngine.initialState(match)
        columns.forEach { column ->
            state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column))
        }
        return state
    }
}
