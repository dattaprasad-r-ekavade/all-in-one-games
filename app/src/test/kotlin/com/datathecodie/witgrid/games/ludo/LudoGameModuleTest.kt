package com.datathecodie.witgrid.games.ludo

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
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

    @Test
    fun exposesBoardMatchResourcesAndTheHomeMotif() {
        assertEquals(GameCategory.BOARD, LudoGameModule.category)
        assertEquals(R.string.game_ludo, LudoGameModule.nameResourceId)
        assertEquals(R.string.play_rules_ludo, LudoGameModule.rulesResourceId)
        assertEquals(R.string.intro_coach_ludo, LudoGameModule.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_ludo, LudoGameModule.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(LudoGameModule.levelRef(Pack.EASY, 2L).introCoachLineResourceId)
        val motif: DrawScope.(WitgridColors) -> Unit = { colors -> drawLudoMotif(colors) }
        assertNotNull(motif)
    }

    private companion object {
        const val DECISION_LIMIT = 5_000
    }
}
