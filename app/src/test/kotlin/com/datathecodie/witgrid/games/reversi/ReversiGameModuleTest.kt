package com.datathecodie.witgrid.games.reversi

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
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
}
