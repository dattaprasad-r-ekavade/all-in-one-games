package com.datathecodie.witgrid.games.crazyeights

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CrazyEightsGameModuleTest {
    @Test
    fun describesCrazyEightsAsAnUnregisteredCardMatchModule() {
        val module = CrazyEightsGameModule

        assertEquals("crazyeights", module.id)
        assertEquals(GameCategory.CARDS, module.category)
        assertEquals(R.string.game_crazyeights, module.nameResourceId)
        assertEquals(R.string.play_rules_crazyeights, module.rulesResourceId)
        assertEquals(4, module.engine.players(module.engine.newMatch(1L, Pack.EASY)).size)
        assertEquals(null, MatchRegistry.find(module.id))
    }
}
