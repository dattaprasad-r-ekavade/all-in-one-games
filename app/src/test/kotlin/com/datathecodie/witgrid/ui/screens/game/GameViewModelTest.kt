package com.datathecodie.witgrid.ui.screens.game

import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.BankLine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.LevelRef
import java.io.ByteArrayInputStream
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GameViewModelTest {
    @Test
    fun defaultPackUsesContinuePackAndFallsBackToEasy() {
        assertEquals(Pack.HARD, defaultGamePack(Pack.entries, LevelRef("binary", "hard", Pack.HARD)))
        assertEquals(Pack.EASY, defaultGamePack(Pack.entries, null))
        assertEquals(Pack.MEDIUM, defaultGamePack(
            listOf(Pack.MEDIUM, Pack.EXPERT), LevelRef("binary", "easy", Pack.EASY),
        ))
    }

    @Test
    fun defaultPackFollowsInProgressLevelAfterHigherEasyLevelWasCompleted() = runBlocking {
        val easyForty = LevelRef("binary", "easy-forty", Pack.EASY)
        val hardOne = LevelRef("binary", "hard-one", Pack.HARD)
        val hardTwo = LevelRef("binary", "hard-two", Pack.HARD)
        val refsByPack = mapOf(Pack.EASY to listOf(easyForty), Pack.HARD to listOf(hardOne, hardTwo))
        val state = refresh(
            listOf(
                progress(easyForty, completed = true, number = 40),
                progress(hardTwo, completed = false, number = 2),
            ),
            refsByPack,
        )

        assertEquals(Pack.HARD, state.continueLevelRef?.pack)
        assertEquals(2L, state.continueLevelRef?.levelNumber)
        assertEquals(Pack.HARD, state.defaultPack)
    }

    @Test
    fun playDecisionResumesWhenSelectedLevelIsTheContinueLevel() {
        assertEquals(true, shouldResumeLevel(medium, medium))
        assertEquals(false, shouldResumeLevel(easy, medium))
        assertEquals(false, shouldResumeLevel(easy, null))
    }

    @Test
    fun colourSortPackLabelUsesTubeCount() {
        val label = packLabel("coloursort", 4..4)
        assertEquals(com.datathecodie.witgrid.R.string.game_tube_count, label?.resourceId)
        assertEquals(listOf(4), label?.arguments)
        assertNotEquals(com.datathecodie.witgrid.R.string.game_board_size, label?.resourceId)
    }

    @Test
    fun klondikePackLabelUsesDrawDeal() {
        val label = packLabel("klondike", 52..52)
        assertEquals(com.datathecodie.witgrid.R.string.game_klondike_deal, label?.resourceId)
        assertEquals(emptyList<Int>(), label?.arguments)
        assertNotEquals(com.datathecodie.witgrid.R.string.game_board_size, label?.resourceId)
    }

    @Test
    fun minesweeperAndMazePaintPackLabelsAreRemoved() {
        assertNull(packLabel("minesweeper", 64..64))
        assertNull(packLabel("mazepaint", 20..25))
        assertNull(packLabel("wordsearch", 64..64))
    }

    @Test
    fun hangmanPackLabelUsesLetterCountRange() {
        val label = requireNotNull(packLabel("hangman", 3..4))
        assertEquals(com.datathecodie.witgrid.R.string.game_letter_count_range, label.resourceId)
        assertEquals(listOf(3, 4), label.arguments)
    }

    private val easy = LevelRef("binary", "easy", Pack.EASY)
    private val easyTwo = LevelRef("binary", "easy-two", Pack.EASY)
    private val easyThree = LevelRef("binary", "easy-three", Pack.EASY)
    private val medium = LevelRef("binary", "medium", Pack.MEDIUM)
    private val catalog = mapOf(
        Pack.EASY to listOf(easy, easyTwo, easyThree),
        Pack.MEDIUM to listOf(medium),
    )

    @Test
    fun newGameStartsAtEasyLevelOne() = runBlocking {
        val state = refresh(emptyList())
        assertEquals(LevelRef.forLevel(1, catalog.getValue(Pack.EASY)), state.continueLevelRef)
        assertEquals(listOf(1L, 1L, null, null), state.packs.map { it.nextLevelRef?.levelNumber })
        assertEquals(false, state.isLoading)
    }

    @Test
    fun orphanLegacyIntroProgressDoesNotChangeTheNextLevel() = runBlocking {
        val orphan = LevelRef("binary", "BI-INTRO-001", Pack.EASY)
        val state = refresh(listOf(progress(orphan, completed = false)))
        assertEquals(LevelRef.forLevel(1, catalog.getValue(Pack.EASY)), state.continueLevelRef)
    }

    @Test
    fun legacySaveAtBankIndexOneResumesLevelTwo() = runBlocking {
        val state = refresh(listOf(progress(easyTwo, false)))
        assertEquals(LevelRef.forLevel(2, catalog.getValue(Pack.EASY)), state.continueLevelRef)
    }

    @Test
    fun completingLastLegacyPuzzleLoopsWithoutResettingLevelNumber() = runBlocking {
        val state = refresh(listOf(progress(easyThree, true)))
        assertEquals(LevelRef.forLevel(4, catalog.getValue(Pack.EASY)), state.continueLevelRef)
        assertEquals(state.continueLevelRef, state.packs.first().nextLevelRef)
    }

    @Test
    fun numberedProgressKeepsAdvancingAcrossLoopsAndIgnoresOldUnfinishedAttempts() = runBlocking {
        val state = refresh(listOf(progress(easyTwo, true, 8)))
        assertEquals(LevelRef.forLevel(9, catalog.getValue(Pack.EASY)), state.continueLevelRef)
    }

    @Test
    fun activeAttemptInAnotherPackTakesContinuePriorityAndPacksAdvanceIndependently() = runBlocking {
        val state = refresh(listOf(progress(easyThree, true, 6), progress(medium, false, 12)))
        assertEquals(LevelRef.forLevel(12, catalog.getValue(Pack.MEDIUM)), state.continueLevelRef)
        assertEquals(listOf(7L, 12L, null, null), state.packs.map { it.nextLevelRef?.levelNumber })
    }

    @Test
    fun continueStatusUsesCurrentAttemptAndNeverEarlierLoop() = runBlocking {
        val active = progress(easyTwo, false, 8).copy(elapsedTimeMillis = 102_000)
        assertEquals(active, refresh(listOf(active)).continueProgress)
        assertEquals(null, refresh(listOf(progress(easyTwo, true, 8))).continueProgress)
        assertEquals(null, refresh(listOf(progress(easyTwo, false, 2), progress(easyThree, true, 6))).continueProgress)
    }

    @Test
    fun continueStatusRecognizesExistingUnnumberedSave() = runBlocking {
        val legacy = progress(easyTwo, false).copy(elapsedTimeMillis = 23_000)
        assertEquals(legacy, refresh(listOf(legacy)).continueProgress)
    }

    @Test
    fun packSizeRangesComeFromBankEnvelopesWithoutDecodingPuzzles() = runBlocking {
        val lines = mapOf(
            "bank/binary-easy.txt.gz" to listOf(
                bankLine("easy", 6, Pack.EASY),
                bankLine("easy-large", 8, Pack.EASY),
            ),
            "bank/binary-medium.txt.gz" to listOf(bankLine("medium", 7, Pack.MEDIUM)),
        )
        val bank = object : BankSource {
            override fun open(path: String) = ByteArrayInputStream(
                lines.getValue(path).joinToString("\n").toByteArray(),
            )
        }
        val viewModel = GameViewModel(
            "binary",
            catalog,
            object : GameProgressSummaryRepository {
                override suspend fun getProgressForGame(gameId: String) = emptyList<LevelProgress>()
            },
            bank,
        )

        viewModel.refresh()

        assertEquals(6..8, viewModel.state.value.packs.first().boardSizes)
        assertEquals(7..7, viewModel.state.value.packs[1].boardSizes)
    }

    @Test
    fun refreshWithEmptyCatalogDoesNotThrow() = runBlocking {
        val state = refresh(emptyList(), emptyMap())

        assertEquals(Pack.EASY, state.defaultPack)
        assertNull(state.continueLevelRef)
        assertEquals(false, state.isLoading)
    }

    private suspend fun refresh(
        progress: List<LevelProgress>,
        refsByPack: Map<Pack, List<LevelRef>> = catalog,
    ): GameUiState {
        val viewModel = GameViewModel("binary", refsByPack, object : GameProgressSummaryRepository {
            override suspend fun getProgressForGame(gameId: String) = progress
        })
        viewModel.refresh()
        return viewModel.state.value
    }

    private fun progress(ref: LevelRef, completed: Boolean, number: Long = 0) = LevelProgress(
        gameId = ref.gameId,
        levelId = ref.levelId,
        stateBytes = byteArrayOf(),
        elapsedTimeMillis = 0,
        hintsUsed = 0,
        completed = completed,
        bestTimeMillis = null,
        attemptNumber = number,
    )

    private fun bankLine(id: String, size: Int, pack: Pack) =
        BankLine(id, size, "payload", "solution", pack, "grade").encode()
}
