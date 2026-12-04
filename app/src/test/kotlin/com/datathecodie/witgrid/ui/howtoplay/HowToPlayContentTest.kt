package com.datathecodie.witgrid.ui.howtoplay

import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HowToPlayContentTest {
    @Test
    fun launchGamesHaveContentAndDistinctResources() {
        val launchGames = setOf(
            "crowns", "binary", "nonogram", "minisudoku", "sudoku", "skyscrapers", "futoshiki",
            "path", "killersudoku", "mosaic", "tactics", "coloursort", "arrows", "klondike",
        )
        assertEquals(launchGames, HowToPlayContent.gameIds)
        val allResourceIds = HowToPlayContent.gameIds.flatMap { gameId ->
            val item = assertNotNullContent(gameId)
            assertTrue(item.steps.size in 2..5)
            listOf(item.goal) + item.steps
        }
        assertEquals(allResourceIds.size, allResourceIds.toSet().size)
    }

    @Test
    fun everyContentGameIsRegistered() {
        val registered = (GameRegistry.games.map { it.id } + PlayRegistry.games.map { it.id } + MatchRegistry.games.map { it.id }).toSet()
        assertTrue(registered.containsAll(HowToPlayContent.gameIds))
    }

    private fun assertNotNullContent(gameId: String): HowToPlay =
        requireNotNull(HowToPlayContent.forGame(gameId)) { "Missing content for $gameId" }
}
