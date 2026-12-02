package com.datathecodie.witgrid.ui.screens.home

import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.nextGameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeGameProgress(
    val gameId: String,
    val nextLevelRef: LevelRef?,
)

data class HomeUiState(
    val games: List<HomeGameProgress> = emptyList(),
    val isLoading: Boolean = true,
) {
    // Games against the computer have no daily puzzle (plan 17.2).
    internal val dailyGames: List<HomeGameProgress> = games.filter { MatchRegistry.find(it.gameId) == null }
}

internal fun isHomeStartupReady(dataReady: Boolean, timeoutElapsed: Boolean): Boolean =
    dataReady || timeoutElapsed

class HomeViewModel(
    private val gameIds: List<String>,
    private val levelRefsByGame: Map<String, List<LevelRef>>,
    private val progressRepository: GameProgressSummaryRepository,
) {
    private val mutableState = MutableStateFlow(HomeUiState())

    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    suspend fun refresh() {
        val orderById = HOME_GAME_IDS.withIndex().associate { (index, id) -> id to index }
        val orderedGameIds = gameIds.distinct().sortedBy { orderById[it] ?: Int.MAX_VALUE }
        val games = orderedGameIds.map { gameId ->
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

/** Home order: launch catalog, then Wave 1, Wave 2 and Wave 3 registry order. */
internal val HOME_GAME_IDS = listOf(
    // Launch catalog, in its existing Home order.
    "crowns",
    "binary",
    "nonogram",
    "minisudoku",
    "sudoku",
    "skyscrapers",
    "futoshiki",
    "path",
    "killersudoku",
    "mosaic",
    "tactics",
    "coloursort",
    "arrows",
    "klondike",
    // Wave 1, preserving each registry's order.
    "shikaku",
    "spider",
    "freecell",
    "nutsbolts",
    "minesweeper",
    "mazepaint",
    "blockescape",
    "numbermerge",
    "yatzy",
    "sliding",
    "memory",
    // Wave 2 (Family C registry order).
    "tictactoe",
    "fourinrow",
    "mancala",
    "reversi",
    "dotsboxes",
    "seabattle",
    "checkers",
    "chainburst",
    "hearts",
    "spades",
    "crazyeights",
    "dominoes",
    "ludo",
    "chess",
    // Wave 3: listed now so the order is fixed when WSC and HMC register them.
    "wordsearch",
    "hangman",
)
