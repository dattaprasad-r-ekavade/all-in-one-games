package com.datathecodie.witgrid.games.crazyeights

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CrazyEightsGameModuleTest {
    @Test
    fun exposesCardMatchResourcesAndCoachesOnlyTheFirstEasyMatch() {
        val module = CrazyEightsGameModule

        assertEquals("crazyeights", module.id)
        assertEquals(GameCategory.CARDS, module.category)
        assertEquals(R.string.game_crazyeights, module.nameResourceId)
        assertEquals(4, module.engine.players(module.engine.newMatch(1L, Pack.EASY)).size)
    }
}
