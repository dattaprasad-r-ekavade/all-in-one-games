package com.datathecodie.witgrid.ui.screens.home

import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.nextGameLevel
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeGameProgress(
    val gameId: String,
    val nextLevelRef: LevelRef?,
)

internal data class HomeGameSection(
    val category: GameCategory,
    val games: List<HomeGameProgress>,
)

data class HomeUiState(
    val games: List<HomeGameProgress> = emptyList(),
    val isLoading: Boolean = true,
) {
    // Games against the computer have no daily puzzle (plan 17.2).
    internal val dailyGames: List<HomeGameProgress> = games.filter { MatchRegistry.find(it.gameId) == null }

    internal val sections: List<HomeGameSection> = run {
        val gamesByCategory = games.groupBy { game ->
            GameRegistry.find(game.gameId)?.category
                ?: PlayRegistry.find(game.gameId)?.category
                ?: MatchRegistry.find(game.gameId)?.category
                ?: GameCategory.LOGIC
        }
        GameCategory.entries.mapNotNull { category ->
            gamesByCategory[category]?.let { HomeGameSection(category, it) }
        }
    }
}

class HomeViewModel(
    private val gameIds: List<String>,
    private val levelRefsByGame: Map<String, List<LevelRef>>,
    private val progressRepository: GameProgressSummaryRepository,
) {
    private val mutableState = MutableStateFlow(HomeUiState())

    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    suspend fun refresh() {
        val games = gameIds.map { gameId ->
            val progress = progressRepository.getProgressForGame(gameId)
            HomeGameProgress(
                gameId = gameId,
                // Match levels are endless and have no bank list, so they resume from saved progress.
                nextLevelRef = MatchRegistry.find(gameId)?.nextGameLevel(progress)
                    ?: nextGameLevel(levelRefsByGame[gameId].orEmpty(), progress),
            )
        }
        mutableState.value = HomeUiState(games = games, isLoading = false)
    }
}
