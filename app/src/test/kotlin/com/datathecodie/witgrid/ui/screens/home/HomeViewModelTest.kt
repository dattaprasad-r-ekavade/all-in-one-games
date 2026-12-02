package com.datathecodie.witgrid.ui.screens.home

import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeViewModelTest {
    @Test
    fun startupIsReadyWhenHomeDataIsPresent() {
        assertEquals(true, isHomeStartupReady(dataReady = true, timeoutElapsed = false))
    }

    @Test
    fun startupIsReadyAfterSafetyTimeout() {
        assertEquals(true, isHomeStartupReady(dataReady = false, timeoutElapsed = true))
    }

    @Test
    fun refreshListsEveryRegisteredGameOnceInFixedHomeOrder() = runBlocking {
        val registeredIds = GameRegistry.games.map { it.id } +
            PlayRegistry.games.map { it.id } + MatchRegistry.games.map { it.id }
        val viewModel = HomeViewModel(
            gameIds = registeredIds,
            levelRefsByGame = emptyMap(),
            progressRepository = FakeProgressSummaryRepository(emptyMap()),
        )

        viewModel.refresh()

        // Every registered game has a place in the fixed order; ids listed ahead of registration are skipped.
        assertEquals(emptyList<String>(), registeredIds.filter { it !in HOME_GAME_IDS })
        assertEquals(HOME_GAME_IDS.filter { it in registeredIds }, viewModel.state.value.games.map { it.gameId })
        assertEquals(registeredIds.size, viewModel.state.value.games.map { it.gameId }.toSet().size)
    }

    @Test
    fun repeatedPuzzleShowsItsAttemptNumberAndPackOnHome() = runBlocking {
        val easy = LevelRef("crowns", "easy-001", Pack.EASY)
        val hard = LevelRef("crowns", "hard-001", Pack.HARD)
        val viewModel = HomeViewModel(
            gameIds = listOf("crowns"),
            levelRefsByGame = mapOf("crowns" to listOf(easy, hard)),
            progressRepository = FakeProgressSummaryRepository(mapOf("crowns" to listOf(
                progress("crowns", easy.levelId, true).copy(attemptNumber = 8),
                progress("crowns", hard.levelId, false).copy(attemptNumber = 12),
            ))),
        )
        viewModel.refresh()
        assertEquals(hard.copy(levelNumber = 12, bankIndex = 0), viewModel.state.value.games.single().nextLevelRef)
    }

    @Test
    fun refreshShowsNextNumberAndPackForEachGame() = runBlocking {
        val repository = FakeProgressSummaryRepository(
            mapOf(
                "crowns" to listOf(
                    progress("crowns", "easy-001", completed = true),
                    progress("crowns", "easy-002", completed = false),
                    progress("crowns", "easy-003", completed = true),
                    progress("crowns", "daily-001", completed = true),
                    progress("crowns", "removed-level", completed = true),
                ),
            ),
        )
        val viewModel = HomeViewModel(
            gameIds = listOf("crowns", "binary"),
            levelRefsByGame = mapOf(
                "crowns" to (1..3).map { LevelRef("crowns", "easy-00$it", Pack.EASY) },
                "binary" to listOf(LevelRef("binary", "easy-001", Pack.EASY)),
            ),
            progressRepository = repository,
        )

        viewModel.refresh()

        assertEquals(
            listOf(
                HomeGameProgress("crowns", LevelRef("crowns", "easy-001", Pack.EASY, levelNumber = 4, bankIndex = 0)),
                HomeGameProgress("binary", LevelRef("binary", "easy-001", Pack.EASY, levelNumber = 1, bankIndex = 0)),
            ),
            viewModel.state.value.games,
        )
        assertEquals(false, viewModel.state.value.isLoading)
    }

    private class FakeProgressSummaryRepository(
        private val progressByGame: Map<String, List<LevelProgress>>,
    ) : GameProgressSummaryRepository {
        override suspend fun getProgressForGame(gameId: String): List<LevelProgress> =
            progressByGame[gameId].orEmpty()
    }

    private companion object {
        fun progress(gameId: String, levelId: String, completed: Boolean) = LevelProgress(
            gameId = gameId,
            levelId = levelId,
            stateBytes = byteArrayOf(),
            elapsedTimeMillis = 0,
            hintsUsed = 0,
            completed = completed,
            bestTimeMillis = null,
        )
    }
}
