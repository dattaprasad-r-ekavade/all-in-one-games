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
        assertEquals(R.string.play_rules_hearts, module.rulesResourceId)
        assertEquals(R.string.intro_coach_hearts, module.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_hearts, module.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.EASY, 2L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.MEDIUM, 1L).introCoachLineResourceId)
    }
}
