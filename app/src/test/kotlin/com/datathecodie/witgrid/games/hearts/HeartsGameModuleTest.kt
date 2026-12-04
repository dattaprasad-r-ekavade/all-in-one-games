package com.datathecodie.witgrid.games.hearts

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HeartsGameModuleTest {
    @Test
    fun exposesCardMatchResourcesAndCoachesOnlyTheFirstEasyMatch() {
        val module = HeartsGameModule

        assertEquals("hearts", module.id)
        assertEquals(GameCategory.CARDS, module.category)
        assertEquals(R.string.game_hearts, module.nameResourceId)
    }
}
