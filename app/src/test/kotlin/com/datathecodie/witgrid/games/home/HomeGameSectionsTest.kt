package com.datathecodie.witgrid.games.home

import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import com.datathecodie.witgrid.ui.screens.home.HOME_GAME_IDS
import com.datathecodie.witgrid.ui.screens.home.HomeGameProgress
import com.datathecodie.witgrid.ui.screens.home.HomeUiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeGameOrderTest {
    @Test
    fun fixedOrderListsEveryRegisteredGameOnce() {
        val launchPlayIds = setOf("coloursort", "arrows", "klondike")
        val launchIds = GameRegistry.games.filter { it.id != "shikaku" }.map { it.id } +
            PlayRegistry.games.filter { it.id in launchPlayIds }.map { it.id }
        val waveOneIds = GameRegistry.games.filter { it.id == "shikaku" }.map { it.id } +
            PlayRegistry.games.filter { it.id !in launchPlayIds }.map { it.id }
        val expectedOrder = launchIds + waveOneIds + MatchRegistry.games.map { it.id }
        val registeredIds = GameRegistry.games.map { it.id } +
            PlayRegistry.games.map { it.id } + MatchRegistry.games.map { it.id }

        // Word Search and Secret Word are listed before WSC and HMC register them; skip ids not registered yet.
        val registeredOrder = HOME_GAME_IDS.filter { it in registeredIds }
        assertEquals(expectedOrder, registeredOrder)
        assertEquals(registeredIds.toSet(), registeredOrder.toSet())
        assertEquals(listOf("wordsearch", "hangman"), HOME_GAME_IDS.filter { it !in registeredIds })
        assertEquals(HOME_GAME_IDS.size, HOME_GAME_IDS.toSet().size)
    }

    @Test
    fun dailyRowKeepsEveryGameThatIsNotAMatchGame() {
        val games = (GameRegistry.games.map { it.id } + PlayRegistry.games.map { it.id })
            .map { HomeGameProgress(it, nextLevelRef = null) }
        val state = HomeUiState(games = games, isLoading = false)

        assertEquals(games, state.dailyGames)
        assertTrue(state.dailyGames.none { MatchRegistry.find(it.gameId) != null })
    }

    @Test
    fun homeStateKeepsOneFlatGameList() {
        val games = listOf("crowns", "tactics", "coloursort")
            .map { HomeGameProgress(it, nextLevelRef = null) }
        val state = HomeUiState(games = games, isLoading = false)

        assertEquals(games, state.games)
        assertTrue(state.dailyGames.all { MatchRegistry.find(it.gameId) == null })
    }
}
