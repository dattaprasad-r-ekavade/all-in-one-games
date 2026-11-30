package com.datathecodie.witgrid.games.seabattle

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SeaBattleGameModuleTest {
    @Test
    fun exposesBoardMatchResourcesAndTheHomeMotif() {
        assertEquals(GameCategory.BOARD, SeaBattleGameModule.category)
        assertEquals(R.string.game_seabattle, SeaBattleGameModule.nameResourceId)
        assertEquals(R.string.play_rules_seabattle, SeaBattleGameModule.rulesResourceId)
        assertEquals(R.string.intro_coach_seabattle, SeaBattleGameModule.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_seabattle, SeaBattleGameModule.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(SeaBattleGameModule.levelRef(Pack.EASY, 2L).introCoachLineResourceId)
        val motif: DrawScope.(WitgridColors) -> Unit = { colors -> drawSeaBattleMotif(colors) }
        assertNotNull(motif)
    }
}
