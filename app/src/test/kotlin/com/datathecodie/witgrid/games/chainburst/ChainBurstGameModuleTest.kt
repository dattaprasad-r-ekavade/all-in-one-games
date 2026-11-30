package com.datathecodie.witgrid.games.chainburst

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ChainBurstGameModuleTest {
    @Test
    fun exposesBoardMatchResourcesAndTheHomeMotif() {
        assertEquals(GameCategory.BOARD, ChainBurstGameModule.category)
        assertEquals(R.string.game_chainburst, ChainBurstGameModule.nameResourceId)
        assertEquals(R.string.play_rules_chainburst, ChainBurstGameModule.rulesResourceId)
        assertEquals(R.string.intro_coach_chainburst, ChainBurstGameModule.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_chainburst, ChainBurstGameModule.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(ChainBurstGameModule.levelRef(Pack.EXPERT, 1L).introCoachLineResourceId)
        val motif: DrawScope.(WitgridColors) -> Unit = { colors -> drawChainBurstMotif(colors) }
        assertNotNull(motif)
    }
}
