package com.datathecodie.witgrid.engine.fourinrow.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowMatch
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Win, loss, draw and perspective rules from plan 17.4. Every column list is a hand-checked game. */
class FourInRowSpecOutcomeTest {
    /** A full 42-move draw; see [aFullBoardWithoutFourIsADraw] for why it never makes four. */
    private val drawColumns = listOf(
        0, 2, 1, 3, 4, 0, 5,
        6, 0, 1, 2, 4, 3, 5,
        6, 0, 1, 2, 4, 3, 5,
        6, 0, 1, 2, 4, 3, 5,
        6, 0, 1, 2, 4, 3, 5,
        6, 6, 1, 2, 4, 3, 5,
    )

    @Test
    fun fourInARowHorizontallyWinsForTheHuman() {
        // Expected WIN: human owns row one of columns 0 to 3; no other line of four exists.
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(0, 6, 1, 6, 2, 5, 3)))
    }

    @Test
    fun fourInAColumnWinsVertically() {
        // Expected WIN: human stacks column 0 rows one to four; computer only has three in column 1.
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(0, 1, 0, 1, 0, 1, 0)))
    }

    @Test
    fun fourInARowOnTheUpRightDiagonalWinsForTheHuman() {
        // Expected WIN on move 11: human holds (col,row) (0,0), (1,1), (2,2), (3,3).
        // Before move 11 the computer holds only three cells on its diagonal (1,0), (2,1), (3,2), so it has no four.
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(0, 1, 1, 3, 2, 2, 3, 3, 2, 6, 3)))
    }

    @Test
    fun fourInARowOnTheUpLeftDiagonalWinsForTheHuman() {
        // Expected WIN on move 11: the mirror image of the up-right game (column c becomes 6 minus c).
        // Human holds (6,0), (5,1), (4,2), (3,3).
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(6, 5, 5, 3, 4, 4, 3, 3, 4, 0, 3)))
    }

    @Test
    fun fourInARowForTheComputerIsALossForTheHuman() {
        // Expected LOSS on move 8: computer completes row one of columns 0 to 3. Human has three in row one
        // of columns 4 to 6 only if column 3 were already human, which it is not.
        assertEquals(MatchOutcome.LOSS, outcomeAfter(listOf(4, 0, 5, 1, 6, 2, 4, 3)))
    }

    @Test
    fun fourInAColumnForTheComputerIsALossForTheHuman() {
        // Expected LOSS on move 8: computer stacks column 0 rows one to four; human holds only column 6 and (5,0).
        assertEquals(MatchOutcome.LOSS, outcomeAfter(listOf(6, 0, 6, 0, 6, 0, 5, 0)))
    }

    @Test
    fun threeInARowDoesNotWin() {
        // Expected ONGOING: human has three in row one (columns 0 to 2) with column 3 still empty.
        assertEquals(MatchOutcome.ONGOING, outcomeAfter(listOf(0, 6, 1, 6, 2, 5)))
        // Expected ONGOING: human has three in a column (rows one to three).
        assertEquals(MatchOutcome.ONGOING, outcomeAfter(listOf(0, 1, 0, 1, 0, 1)))
        // Expected ONGOING after nine moves: human has three on the diagonal (0,0), (1,1), (2,2),
        // and computer has three on (1,0), (2,1), (3,2). Neither side has four.
        assertEquals(MatchOutcome.ONGOING, outcomeAfter(listOf(0, 1, 1, 3, 2, 2, 3, 3, 2)))
    }

    @Test
    fun aFullBoardWithoutFourIsADraw() {
        // Expected DRAW after 42 moves. The sequence fills each column with the pattern
        // X O X O X O (columns 0, 1, 4, 5) or O X O X O X (columns 2, 3, 6), so every row, column and
        // diagonal reads 0,0,1,1 repeating, which never holds four equal tokens. Human moves first, so
        // the human owns the even-numbered moves and the 42 tokens split 21 to 21.
        assertEquals(42, drawColumns.size)
        var state: FourInRowState = FourInRowEngine.initialState(FourInRowMatch(11L, Pack.HARD))
        drawColumns.forEachIndexed { index, column ->
            // Every move before the last must leave the match running; a four earlier would end it.
            assertEquals(MatchOutcome.ONGOING, FourInRowEngine.outcome(state), "move $index")
            state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column))
        }
        assertEquals(MatchOutcome.DRAW, FourInRowEngine.outcome(state))
        assertNull(FourInRowEngine.sideToMove(state))
        assertTrue(FourInRowEngine.legalActions(state).isEmpty())
    }

    @Test
    fun aLossCanOnlyFollowAHumanDecision() {
        // Expected: the match is ONGOING before any move and after every human decision that
        // does not finish it. The computer's winning move (move 8) is the first time LOSS appears.
        val columns = listOf(4, 0, 5, 1, 6, 2, 4, 3)
        val opening = FourInRowEngine.initialState(FourInRowMatch(12L, Pack.MEDIUM))
        assertEquals(MatchOutcome.ONGOING, FourInRowEngine.outcome(opening))
        for (length in 0 until columns.size - 1) {
            assertEquals(MatchOutcome.ONGOING, outcomeAfter(columns.take(length)), "after $length moves")
        }
        assertEquals(MatchOutcome.LOSS, outcomeAfter(columns))
    }

    @Test
    fun endedMatchesHaveNoSideToMoveNoLegalActionsAndNoComputerOrHint() {
        val winning = stateAfter(listOf(0, 6, 1, 6, 2, 5, 3))
        val losing = stateAfter(listOf(4, 0, 5, 1, 6, 2, 4, 3))
        val drawn = stateAfter(drawColumns)
        for (state in listOf(winning, losing, drawn)) {
            assertNull(FourInRowEngine.sideToMove(state))
            assertTrue(FourInRowEngine.legalActions(state).isEmpty())
            assertNull(FourInRowEngine.computerAction(state, Pack.EXPERT))
            assertNull(FourInRowEngine.hintAction(state))
        }
        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(winning))
        assertEquals(MatchOutcome.LOSS, FourInRowEngine.outcome(losing))
        assertEquals(MatchOutcome.DRAW, FourInRowEngine.outcome(drawn))
    }

    @Test
    fun legalActionsAreListedInAscendingColumnOrder() {
        val state = stateAfter(listOf(3, 3))
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5, 6).map { FourInRowAction.Drop(it) },
            FourInRowEngine.legalActions(state),
        )
    }

    private fun outcomeAfter(columns: List<Int>): MatchOutcome =
        FourInRowEngine.outcome(stateAfter(columns))

    private fun stateAfter(columns: List<Int>): FourInRowState {
        var state: FourInRowState = FourInRowEngine.initialState(FourInRowMatch(7L, Pack.MEDIUM))
        columns.forEach { column ->
            state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column))
        }
        return state
    }
}
