package com.datathecodie.witgrid.games.match

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.domain.stats.MatchStatistics
import com.datathecodie.witgrid.domain.stats.StatisticsCalculator
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.play.Allowance
import com.datathecodie.witgrid.play.HintAllowanceDecision
import com.datathecodie.witgrid.play.MatchController
import com.datathecodie.witgrid.play.MatchHint
import com.datathecodie.witgrid.play.MonotonicClock
import com.datathecodie.witgrid.ui.screens.play.matchTurnStatusResource
import com.datathecodie.witgrid.ui.screens.result.loadMatchFinish
import com.datathecodie.witgrid.ui.screens.result.matchOutcomeResource
import com.datathecodie.witgrid.ui.screens.result.nextResultLevel
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MatchGameModuleTest {
    private val module = FakeMatchModule
    private val repository = MatchTestRepository()
    private val first = module.levelRef(Pack.EASY, 1)
    private var now = 0L
    private val clock = MonotonicClock { now }

    @Test
    fun seedsAreStableAndEachStrengthHasItsOwnNumberedMatches() {
        assertEquals(first, module.nextGameLevel(emptyList()))
        assertEquals(1L, first.levelNumber)
        assertTrue(first.isIntro)
        assertFalse(first.daily)
        assertNull(first.bankIndex)
        assertNull(MatchRegistry.find(module.id))

        val next = nextResultLevel(first, emptyList(), module)!!
        assertEquals(2L, next.levelNumber)
        assertFalse(next.isIntro)
        assertNotEquals(first.levelId, next.levelId)
        assertEquals(module.matchFor(first), module.matchFor(first.copy()))
        assertNotEquals(module.matchFor(first).seed, module.matchFor(next).seed)
        val hard = module.levelRef(Pack.HARD, 1)
        assertNotEquals(first.levelId, hard.levelId)
        assertEquals(Pack.HARD, module.matchFor(hard).strength)
        assertThrows(IllegalArgumentException::class.java) {
            module.matchFor(first.copy(levelId = next.levelId))
        }
    }

    @Test
    fun openingComputerAndOpponentResponsesResumeFromTheLastSavedAction() = runBlocking {
        val ref = module.levelRef(Pack.HARD, 1)
        val controller = MatchController.open(module, ref, repository, clock)
        assertFalse(controller.snapshot.value.humanTurn)
        computerTurn(controller)
        assertEquals(0, controller.snapshot.value.state.step)
        controller.resume()
        now = 1_000
        assertTrue(controller.playHumanAction(FakeAction.PASS, controller.snapshot.value.revision))
        assertEquals(ref, module.nextGameLevel(repository.progress))
        now = 2_000
        computerTurn(controller)
        controller.pause()

        val restored = MatchController.open(module, ref, repository, clock)
        assertEquals(2, restored.snapshot.value.state.step)
        assertEquals(2_000L, restored.snapshot.value.elapsedTimeMillis)
        assertFalse(restored.snapshot.value.humanTurn)
        computerTurn(restored)
        assertTrue(restored.snapshot.value.humanTurn)
        assertEquals(3, restored.snapshot.value.state.step)
    }

    @Test
    fun computerPauseCanBeCancelledAndResumedWithoutSkippingOrRepeatingAMove() = runBlocking {
        val hardMatch = module.levelRef(Pack.HARD, 1)
        val controller = MatchController.open(module, hardMatch, repository, clock, computerThinkingPauseMillis = 700L)
        val initialRevision = controller.snapshot.value.revision
        val pendingMove = launch { controller.playComputerAction(initialRevision) }
        delay(30)
        pendingMove.cancelAndJoin()
        assertEquals(-1, controller.snapshot.value.state.step)
        assertEquals(initialRevision, controller.snapshot.value.revision)

        assertTrue(controller.playComputerAction(initialRevision))
        assertEquals(0, controller.snapshot.value.state.step)
        assertEquals(FakeAction.PASS, controller.snapshot.value.lastComputerAction)
        assertFalse(controller.playComputerAction(initialRevision))
        assertEquals(0, controller.snapshot.value.state.step)
    }

    @Test
    fun cancellationAfterTheComputerSaveDoesNotRollBackTheMove() = runBlocking {
        val saved = CompletableDeferred<Unit>()
        val returnFromSave = CompletableDeferred<Unit>()
        val blockingRepository = object : ProgressRepository by repository {
            override suspend fun saveLevelProgress(progress: LevelProgress) {
                repository.saveLevelProgress(progress)
                if (saved.complete(Unit)) returnFromSave.await()
            }
        }
        val ref = module.levelRef(Pack.HARD, 1)
        val controller = MatchController.open(module, ref, blockingRepository, clock, computerThinkingPauseMillis = 0L)
        controller.resume()
        val computer = launch { controller.playComputerAction(0L) }
        withTimeout(5_000) { saved.await() }
        computer.cancel()
        returnFromSave.complete(Unit)
        computer.join()
        controller.pause()

        assertEquals(0, controller.snapshot.value.state.step)
        assertEquals(0, MatchController.open(module, ref, repository, clock).snapshot.value.state.step)
    }

    @Test
    fun computerChainPublishesEachMoveSeparately() = runBlocking {
        val controller = open()
        assertTrue(controller.playHumanAction(FakeAction.PASS, controller.snapshot.value.revision))
        assertTrue(controller.playComputerAction(controller.snapshot.value.revision))
        assertEquals(2, controller.snapshot.value.state.step)
        assertTrue(controller.playComputerAction(controller.snapshot.value.revision))
        assertEquals(3, controller.snapshot.value.state.step)
        assertTrue(controller.snapshot.value.humanTurn)
    }

    @Test
    fun turnBarUsesThePlayerAndComputerLabels() {
        assertEquals(R.string.match_your_turn, matchTurnStatusResource(humanTurn = true))
        assertEquals(R.string.match_computers_turn, matchTurnStatusResource(humanTurn = false))
    }

    @Test
    fun continueAfterReopenRewindsOneHumanDecisionAndAllItsOpponents() = runBlocking {
        val controller = open()
        playOpening(controller)
        val turnStart = controller.snapshot.value.state
        finish(controller, FakeAction.LOSE)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)
        assertFalse(repository.progress.single().completed)
        assertEquals(first, module.nextPackLevel(Pack.EASY, repository.progress))

        val restored = open()
        assertFalse(restored.continueAfterFailure("denied") { false })
        assertEquals(MatchOutcome.LOSS, restored.snapshot.value.outcome)
        assertNull(repository.progress.single().pendingContinueTransactionId)
        assertTrue(restored.continueAfterFailure("one-credit") { it == "one-credit" })

        val reopened = open()
        assertEquals(turnStart, reopened.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, reopened.snapshot.value.outcome)
        assertTrue(reopened.snapshot.value.humanTurn)
        assertFalse(reopened.continueAfterFailure("duplicate") { error("Ongoing matches cannot spend a credit") })
    }

    @Test
    fun interruptedContinueRetriesTheOriginalRewardTransaction() = runBlocking {
        val controller = open()
        playOpening(controller)
        finish(controller, FakeAction.LOSE)
        val consumed = mutableSetOf<String>()
        val failure = runCatching {
            controller.continueAfterFailure("original") {
                assertTrue(consumed.add(it))
                repository.failNextWrite = true
                true
            }
        }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertEquals("original", repository.progress.single().pendingContinueTransactionId)

        val restored = open()
        assertTrue(restored.continueAfterFailure(null) { it in consumed })
        assertEquals(setOf("original"), consumed)
        assertNull(repository.progress.single().pendingContinueTransactionId)
        assertEquals(3, restored.snapshot.value.state.step)
    }

    @Test
    fun restartIsFreeAndStatisticsCountLossesWinsAndDraws() = runBlocking {
        val controller = open()
        playOpening(controller)
        finish(controller, FakeAction.LOSE)
        val loss = module.loadMatchFinish(first, repository.progress.single())!!
        assertEquals(R.string.match_lost, matchOutcomeResource(loss.outcome))

        controller.restart()
        assertEquals(module.engine.initialState(module.matchFor(first)), controller.snapshot.value.state)
        assertEquals(0L, controller.snapshot.value.elapsedTimeMillis)
        assertEquals(first, module.nextGameLevel(repository.progress))

        playOpening(controller)
        finish(controller, FakeAction.WIN)
        val win = module.loadMatchFinish(first, repository.progress.single())!!
        assertEquals(R.string.match_won, matchOutcomeResource(win.outcome))
        val next = module.nextPackLevel(Pack.EASY, repository.progress)
        assertEquals(2L, next.levelNumber)

        val second = MatchController.open(module, next, repository, clock)
        playOpening(second)
        finish(second, FakeAction.DRAW)
        assertTrue(second.snapshot.value.completionEligible)
        assertTrue(MatchController.open(module, next, repository, clock).snapshot.value.completionEligible)
        assertTrue(repository.progress.last().completed)
        assertNull(repository.progress.last().bestTimeMillis)
        val draw = module.loadMatchFinish(next, repository.progress.last())!!
        assertEquals(R.string.match_draw, matchOutcomeResource(draw.outcome))
        assertEquals(3L, module.nextGameLevel(repository.progress).levelNumber)
        assertEquals(MatchStatistics(1, 1L, 1), StatisticsCalculator().calculateMatch(module, repository.progress).matchStatistics)
    }

    @Test
    fun expertHintIsChargedOnceAndIllegalOrStaleActionsLeaveTheSaveAlone() = runBlocking {
        val controller = open()
        val openingRevision = controller.snapshot.value.revision
        assertFalse(controller.playHumanAction(FakeAction.WIN, openingRevision))
        assertTrue(repository.progress.isEmpty())
        playOpening(controller)
        val revision = controller.snapshot.value.revision
        val keys = mutableSetOf<String>()
        val allowance = object : Allowance {
            override suspend fun allowHint(hintKey: String) =
                if (keys.add(hintKey)) HintAllowanceDecision.Allowed else HintAllowanceDecision.AlreadyCharged

            override suspend fun allowCheck() = error("Matches do not offer checks")
        }
        assertEquals(MatchHint.Unavailable, controller.requestHint(openingRevision, allowance))
        assertEquals(MatchHint.Available(FakeAction.WIN), controller.requestHint(revision, allowance))
        assertEquals(MatchHint.Available(FakeAction.WIN), controller.requestHint(revision, allowance))
        assertEquals(1, repository.progress.single().hintsUsed)
        assertEquals(1, keys.size)
        assertFalse(controller.playHumanAction(FakeAction.WIN, openingRevision))
        assertEquals(3, controller.snapshot.value.state.step)
    }

    @Test
    fun failedSaveLeavesTheLiveBoardUnchangedAndCanBeRetried() = runBlocking {
        val controller = open()
        val initial = controller.snapshot.value
        repository.failNextWrite = true
        val error = runCatching { controller.playHumanAction(FakeAction.PASS, initial.revision) }.exceptionOrNull()
        assertTrue(error is IOException)
        assertEquals(initial, controller.snapshot.value)
        assertTrue(repository.progress.isEmpty())
        assertTrue(controller.playHumanAction(FakeAction.PASS, initial.revision))
    }

    @Test
    fun progressFromAnotherMatchCannotBeRestoredOrCounted() = runBlocking {
        val original = open()
        playOpening(original)
        finish(original, FakeAction.WIN)
        val saved = repository.progress.single()
        val next = module.nextLevelRef(first)
        val misfiled = saved.copy(levelId = next.levelId, attemptNumber = next.levelNumber!!)
        repository.saveLevelProgress(misfiled)

        val reopened = MatchController.open(module, next, repository, clock)
        assertEquals(module.engine.initialState(module.matchFor(next)), reopened.snapshot.value.state)
        assertNull(module.loadMatchFinish(next, misfiled))
        assertEquals(MatchStatistics(1, 0L, 0), StatisticsCalculator().calculateMatch(module, repository.progress).matchStatistics)
    }

    private suspend fun open() = MatchController.open(module, first, repository, clock, computerThinkingPauseMillis = 0L)

    private suspend fun playOpening(controller: MatchController<FakeMatch, FakePosition, FakeAction>) {
        assertTrue(controller.playHumanAction(FakeAction.PASS, controller.snapshot.value.revision))
        repeat(2) { computerTurn(controller) }
    }

    private suspend fun finish(controller: MatchController<FakeMatch, FakePosition, FakeAction>, action: FakeAction) {
        assertTrue(controller.playHumanAction(action, controller.snapshot.value.revision))
        repeat(2) { computerTurn(controller) }
    }

    private suspend fun computerTurn(controller: MatchController<FakeMatch, FakePosition, FakeAction>) {
        assertTrue(controller.playComputerAction(controller.snapshot.value.revision))
    }
}
