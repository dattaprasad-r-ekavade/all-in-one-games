package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FirstLevelTipTest {
    private val tipGames = listOf(
        "crowns", "binary", "nonogram", "futoshiki", "killersudoku", "mosaic", "shikaku",
        "skyscrapers", "path",
    )

    @Test
    fun eachTipGameGetsTipOnlyOnEasyLevelOne() {
        tipGames.forEach { gameId ->
            assertNotNull(firstLevelTipResource(ref(gameId, Pack.EASY, 1L)), gameId)
            if (gameId == "crowns") {
                assertNotNull(firstLevelTipResource(LevelRef(gameId, "first", Pack.EASY, bankIndex = 0)))
            }
            assertNull(firstLevelTipResource(ref(gameId, Pack.EASY, 2L)), gameId)
            assertNull(firstLevelTipResource(ref(gameId, Pack.MEDIUM, 1L)), gameId)
            assertNull(firstLevelTipResource(ref(gameId, Pack.EASY, 1L, daily = true)), gameId)
        }
    }

    @Test
    fun otherGamesNeverGetATip() {
        assertNull(firstLevelTipResource(ref("minisudoku", Pack.EASY, 1L)))
        assertNull(firstLevelTipResource(ref("tictactoe", Pack.EASY, 1L)))
    }

    private fun ref(gameId: String, pack: Pack, number: Long, daily: Boolean = false) =
        LevelRef(gameId, "$gameId-$number", pack, daily = daily, levelNumber = if (daily) null else number)
}
