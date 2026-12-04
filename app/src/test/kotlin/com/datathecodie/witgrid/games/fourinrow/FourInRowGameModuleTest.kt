package com.datathecodie.witgrid.games.fourinrow

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class FourInRowGameModuleTest {
    @Test
    fun scoreIsNotShownForFourInARow() {
        val state = FourInRowEngine.initialState(FourInRowEngine.newMatch(1L, Pack.EASY))
        assertNull(FourInRowGameModule.scores(state))
    }

    @Test
    fun exposesBoardCategoryAndMatchResources() {
        val module = FourInRowGameModule

        assertSame(FourInRowEngine, module.engine)
        assertEquals("fourinrow", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_fourinrow, module.nameResourceId)

        val opening = module.levelRef(Pack.EASY, 1L)
        for (pack in Pack.entries - Pack.EASY) {
        }
    }
}
