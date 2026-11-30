package com.datathecodie.witgrid.games.dominoes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesGameModuleTest {
    @Test
    fun legalActionsPlaySeededFixtureToAnOutcome() {
        var state: DominoesState = DominoesEngine.initialState(DominoesEngine.newMatch(FIXTURE_SEED, Pack.EASY))
        var decisions = 0

        while (DominoesEngine.outcome(state) == MatchOutcome.ONGOING && decisions < MAX_DECISIONS) {
            val action = DominoesEngine.legalActions(state).first()
            state = DominoesEngine.applyAction(state, action)
            decisions += 1
        }

        assertTrue(decisions > 0)
        assertTrue(decisions < MAX_DECISIONS, "Fixture should reach a result")
        assertTrue(DominoesEngine.outcome(state) != MatchOutcome.ONGOING)
    }

    private companion object {
        const val FIXTURE_SEED = 1L
        const val MAX_DECISIONS = 80
    }
}
