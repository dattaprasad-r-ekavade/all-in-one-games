package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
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
}
