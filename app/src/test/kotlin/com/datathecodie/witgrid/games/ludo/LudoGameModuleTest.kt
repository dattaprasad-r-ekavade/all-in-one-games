package com.datathecodie.witgrid.games.ludo

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LudoGameModuleTest {
    @Test
    fun seededMatchFinishesWhenEverySeatChoosesItsFirstLegalAction() {
        val reference = LudoGameModule.levelRef(Pack.EASY, 1L)
        val match = LudoGameModule.matchFor(reference)
        var state = LudoGameModule.engine.initialState(match)
        var decisions = 0

        while (LudoGameModule.engine.outcome(state) == MatchOutcome.ONGOING && decisions < DECISION_LIMIT) {
            val action = LudoGameModule.engine.legalActions(state).first()
            state = LudoGameModule.engine.applyAction(state, action)
            decisions++
        }

        assertNotEquals(MatchOutcome.ONGOING, LudoGameModule.engine.outcome(state))
        assertTrue(decisions < DECISION_LIMIT, "match did not finish within $DECISION_LIMIT decisions")
    }

    private companion object {
        const val DECISION_LIMIT = 5_000
    }
}
