package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CheckersBoardInputTest {
    @Test
    fun forcedCaptureFixtureCanBePlayedToTheEnd() {
        val board = MutableList<CheckersPiece?>(64) { null }
        board[17] = CheckersPiece.HUMAN_MAN
        board[10] = CheckersPiece.COMPUTER_MAN
        val state = CheckersPosition(
            match = CheckersMatch(seed = 7L, strength = Pack.EASY),
            board = board,
            turn = MatchPlayer(id = 0, isHuman = true),
        )

        assertEquals(listOf(17), CheckersEngine.legalActions(state).map { it.path.first() }.distinct())
        val startTap = CheckersBoardInput.tap(state, emptyList(), 17)
        assertEquals(listOf(17), startTap.selection)
        assertEquals(null, startTap.action)

        val landingTap = CheckersBoardInput.tap(state, startTap.selection, 3)
        assertEquals(emptyList<Int>(), landingTap.selection)
        val next = CheckersEngine.applyAction(state, requireNotNull(landingTap.action))

        assertEquals(MatchOutcome.WIN, CheckersEngine.outcome(next))
        assertEquals(CheckersPiece.HUMAN_KING, next.board[3])
        assertEquals(null, next.board[10])
    }

    @Test
    fun fourJumpKingCycleCompletesWhenItReturnsToItsStartingSquare() {
        val board = MutableList<CheckersPiece?>(64) { null }
        board[42] = CheckersPiece.HUMAN_KING
        listOf(35, 19, 17, 33).forEach { board[it] = CheckersPiece.COMPUTER_MAN }
        val state = CheckersPosition(
            match = CheckersMatch(seed = 11L, strength = Pack.HARD),
            board = board,
            turn = MatchPlayer(id = 0, isHuman = true),
        )
        val pathBeforeFinalJump = listOf(42, 28, 10, 24)

        val result = CheckersBoardInput.tap(state, pathBeforeFinalJump, 42)

        assertEquals(emptyList<Int>(), result.selection)
        assertEquals(listOf(42, 28, 10, 24, 42), result.action?.path)

        var selectedPath = emptyList<Int>()
        var completedMove: CheckersMove? = null
        for (square in listOf(42, 28, 10, 24, 42)) {
            val step = CheckersBoardInput.tap(state, selectedPath, square)
            selectedPath = step.selection
            if (step.action != null) completedMove = step.action
        }
        assertEquals(emptyList<Int>(), selectedPath)
        assertEquals(listOf(42, 28, 10, 24, 42), completedMove?.path)
        val afterCycle = CheckersEngine.applyAction(state, requireNotNull(completedMove))
        assertEquals(CheckersPiece.HUMAN_KING, afterCycle.board[42])
        assertEquals(MatchOutcome.WIN, CheckersEngine.outcome(afterCycle))
    }

    @Test
    fun tappingAnotherLegalStartSwitchesSelectionAndRetappingDeselects() {
        val state = CheckersEngine.initialState(CheckersMatch(seed = 23L, strength = Pack.EASY))

        val first = CheckersBoardInput.tap(state, emptyList(), 40)
        assertEquals(listOf(40), first.selection)
        assertEquals(null, first.action)

        val switched = CheckersBoardInput.tap(state, first.selection, 42)
        assertEquals(listOf(42), switched.selection)
        assertEquals(null, switched.action)

        val deselected = CheckersBoardInput.tap(state, switched.selection, 42)
        assertEquals(CheckersTapResult(), deselected)
    }

    @Test
    fun tapsCannotSelectPiecesDuringTheComputerTurn() {
        val state = CheckersEngine.initialState(CheckersMatch(seed = 19L, strength = Pack.EASY))
        val computerTurn = CheckersPosition(state.match, state.board, MatchPlayer(id = 1, isHuman = false))

        assertEquals(CheckersTapResult(), CheckersBoardInput.tap(computerTurn, emptyList(), 17))
    }
}
