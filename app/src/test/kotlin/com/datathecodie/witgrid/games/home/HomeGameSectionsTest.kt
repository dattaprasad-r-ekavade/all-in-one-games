package com.datathecodie.witgrid.games.home

import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import com.datathecodie.witgrid.ui.screens.home.HomeGameProgress
import com.datathecodie.witgrid.ui.screens.home.HomeUiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeGameSectionsTest {
    @Test
    fun sectionsShowEachRegisteredGameOnceInRegistryOrder() {
        val registeredGames = GameRegistry.games.map { it.id to it.category } +
            PlayRegistry.games.map { it.id to it.category }
        val state = HomeUiState(
            games = registeredGames.map { (id, _) -> HomeGameProgress(id, nextLevelRef = null) },
            isLoading = false,
        )

        val registeredGamesByCategory = registeredGames.groupBy({ it.second }, { it.first })
        val expectedSections = GameCategory.entries.mapNotNull { category ->
            registeredGamesByCategory[category]?.let { category to it }
        }
        assertEquals(expectedSections, state.sections.map { it.category to it.games.map { game -> game.gameId } })
        assertEquals(
            registeredGames.associate { (id, _) -> id to 1 },
            state.sections.flatMap { it.games }.groupingBy { it.gameId }.eachCount(),
        )
    }

    @Test
    fun launchCategoriesAreUsedAndEmptySectionsAreHidden() {
        val state = HomeUiState(
            games = listOf("crowns", "tactics", "coloursort", "arrows", "klondike")
                .map { HomeGameProgress(it, nextLevelRef = null) },
            isLoading = false,
        )

        assertEquals(
            listOf(
                GameCategory.LOGIC to listOf("crowns", "tactics"),
                GameCategory.SORT_AND_MOVE to listOf("coloursort", "arrows"),
                GameCategory.CARDS to listOf("klondike"),
            ),
            state.sections.map { it.category to it.games.map { game -> game.gameId } },
        )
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
    fun noGamesProducesNoSections() {
        assertTrue(HomeUiState(isLoading = false).sections.isEmpty())
    }
}
