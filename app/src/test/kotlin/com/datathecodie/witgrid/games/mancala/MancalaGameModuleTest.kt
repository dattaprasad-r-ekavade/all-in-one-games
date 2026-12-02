package com.datathecodie.witgrid.games.mancala

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mancala.MancalaEngine
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class MancalaGameModuleTest {
    @Test
    fun scoreUsesTheTwoStores() {
        val state = MancalaEngine.initialState(MancalaEngine.newMatch(1L, Pack.EASY))
        assertEquals(0 to 0, MancalaGameModule.scores(state))
    }

    @Test
    fun exposesBoardCategoryAndMatchResources() {
        val module = MancalaGameModule

        assertSame(MancalaEngine, module.engine)
        assertEquals("mancala", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_mancala, module.nameResourceId)
        assertEquals(R.string.play_rules_mancala, module.rulesResourceId)
        assertEquals(R.string.intro_coach_mancala, module.introCoachLineResourceId)

        val opening = module.levelRef(Pack.EASY, 1L)
        assertEquals(R.string.intro_coach_mancala, opening.introCoachLineResourceId)
        assertNull(module.nextLevelRef(opening).introCoachLineResourceId)
        for (pack in Pack.entries - Pack.EASY) {
            assertNull(module.levelRef(pack, 1L).introCoachLineResourceId)
        }
    }
}
