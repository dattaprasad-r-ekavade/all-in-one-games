package com.datathecodie.witgrid.games.reversi

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReversiGameModuleTest {
    @Test
    fun openingFixtureCanBePlayedToItsTerminalResult() {
        var state = ReversiEngine.initialState(ReversiEngine.newMatch(seed = 7L, strength = Pack.EASY))
        var turns = 0
        while (ReversiEngine.outcome(state) == MatchOutcome.ONGOING && turns < 200) {
            val actions = ReversiEngine.legalActions(state)
            assertTrue(actions.isNotEmpty())
            val action = actions.firstOrNull { it is ReversiAction.Place } ?: ReversiAction.Pass
            state = ReversiEngine.applyAction(state, action)
            turns += 1
        }

        assertTrue(turns < 200)
        assertNotEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(state))
    }

    @Test
    fun forcedPassAndSquareContentsProvideTheBoardAccessibilityState() {
        val board = MutableList(64) { ReversiDisc.EMPTY }
        board[0] = ReversiDisc.WHITE
        board[1] = ReversiDisc.BLACK
        val state = ReversiState(
            match = ReversiEngine.newMatch(seed = 9L, strength = Pack.MEDIUM),
            board = board,
            currentPlayerId = 0,
        )

        assertTrue(isReversiForcedPass(state))
        assertTrue(shouldShowReversiPass(state))
        assertFalse(shouldShowReversiPass(state.copy(currentPlayerId = 1)))
        assertTrue(isReversiPassHinted(forcedPass = true, suggestedAction = ReversiAction.Pass))
        assertFalse(isReversiPassHinted(forcedPass = false, suggestedAction = ReversiAction.Pass))
        assertEquals(ReversiSquareContent.WHITE, reversiSquareContent(ReversiDisc.WHITE, legal = false))
        assertEquals(ReversiSquareContent.BLACK, reversiSquareContent(ReversiDisc.BLACK, legal = false))
        assertEquals(ReversiSquareContent.LEGAL_MOVE, reversiSquareContent(ReversiDisc.EMPTY, legal = true))
        assertEquals(ReversiSquareContent.EMPTY, reversiSquareContent(ReversiDisc.EMPTY, legal = false))
    }
}
