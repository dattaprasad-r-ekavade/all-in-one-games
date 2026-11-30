package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlayActionControllerTest {
    @Test
    fun staleActionReturnsFalseWithoutChangingStateHistoryOrSaves() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayActionController.open(
            playModule = testModule(TestPlayEngine()),
            level = testLevel,
            progressRepository = repository,
            clock = FakeClock(1_000L),
        )

        assertTrue(controller.applyAction(TestAction.AdvanceFrom(expectedStep = 0)))
        val snapshotAfterFirst = controller.snapshot.value
        val writesAfterFirst = repository.writes.size
        assertEquals(1, snapshotAfterFirst.state.step)
        assertTrue(snapshotAfterFirst.canUndo)
        assertFalse(snapshotAfterFirst.canRedo)
        assertEquals(1, writesAfterFirst)

        // Repeating the action for step 0 hits IllegalArgumentException from the engine.
        assertFalse(controller.applyAction(TestAction.AdvanceFrom(expectedStep = 0)))

        val snapshotAfterStale = controller.snapshot.value
        assertEquals(snapshotAfterFirst.state, snapshotAfterStale.state)
        assertEquals(snapshotAfterFirst.canUndo, snapshotAfterStale.canUndo)
        assertEquals(snapshotAfterFirst.canRedo, snapshotAfterStale.canRedo)
        assertEquals(writesAfterFirst, repository.writes.size)
    }

    @Test
    fun saveEncodeWinLossAndNonIllegalArgumentErrorsStillThrow() = runBlocking {
        val saveFailureRepo = FakeProgressRepository().apply {
            throwOnSave = { IllegalStateException("disk full") }
        }
        val saveErrorController = PlayActionController.open(
            playModule = testModule(TestPlayEngine()),
            level = testLevel,
            progressRepository = saveFailureRepo,
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalStateException::class.java) {
            saveErrorController.applyAction(TestAction.AdvanceFrom(0))
        }
        assertEquals(0, saveErrorController.snapshot.value.state.step)
        assertFalse(saveErrorController.snapshot.value.canUndo)

        val saveIllegalArgRepo = FakeProgressRepository().apply {
            throwOnSave = { IllegalArgumentException("bad save payload") }
        }
        val saveIllegalArgController = PlayActionController.open(
            playModule = testModule(TestPlayEngine()),
            level = testLevel,
            progressRepository = saveIllegalArgRepo,
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalArgumentException::class.java) {
            saveIllegalArgController.applyAction(TestAction.AdvanceFrom(0))
        }

        val encodeErrorEngine = TestPlayEngine(onEncodeState = { state ->
            if (state.step > 0) throw IllegalArgumentException("encode failure")
        })
        val encodeErrorController = PlayActionController.open(
            playModule = testModule(encodeErrorEngine),
            level = testLevel,
            progressRepository = FakeProgressRepository(),
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalArgumentException::class.java) {
            encodeErrorController.applyAction(TestAction.AdvanceFrom(0))
        }

        val winCheckErrorEngine = TestPlayEngine(onIsWon = { state ->
            if (state.step > 0) throw IllegalArgumentException("win check failure")
        })
        val winCheckController = PlayActionController.open(
            playModule = testModule(winCheckErrorEngine),
            level = testLevel,
            progressRepository = FakeProgressRepository(),
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalArgumentException::class.java) {
            winCheckController.applyAction(TestAction.AdvanceFrom(0))
        }

        val lossCheckErrorEngine = TestPlayEngine(onIsLost = { state ->
            if (state.step > 0) throw IllegalArgumentException("loss check failure")
        })
        val lossCheckController = PlayActionController.open(
            playModule = testModule(lossCheckErrorEngine),
            level = testLevel,
            progressRepository = FakeProgressRepository(),
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalArgumentException::class.java) {
            lossCheckController.applyAction(TestAction.AdvanceFrom(0))
        }

        val nonIllegalArgEngine = TestPlayEngine(onApplyAction = {
            throw IllegalStateException("unexpected engine failure")
        })
        val nonIllegalArgController = PlayActionController.open(
            playModule = testModule(nonIllegalArgEngine),
            level = testLevel,
            progressRepository = FakeProgressRepository(),
            clock = FakeClock(1_000L),
        )
        assertThrowsSuspend(IllegalStateException::class.java) {
            nonIllegalArgController.applyAction(TestAction.AdvanceFrom(0))
        }
    }

    @Test
    fun hintRequestDoesNotRepeatTheLossCheckOfAnUnchangedBoard() = runBlocking {
        var lossChecks = 0
        val controller = PlayActionController.open(
            playModule = testModule(TestPlayEngine(onIsLost = { lossChecks++ })),
            level = testLevel,
            progressRepository = FakeProgressRepository(),
            clock = FakeClock(1_000L),
        )
        assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
        val checksBeforeHint = lossChecks

        assertTrue(controller.requestHint(RecordingAllowance()) is PlayActionHintResult.Available)
        assertEquals(checksBeforeHint, lossChecks)
    }

    @Test
    fun hintSearchRunsOnBackgroundDispatcherAndDoesNotBlockActionsUndoRestartOrPause() = runBlocking {
        val callerThread = Thread.currentThread()
        val background = NamedTestDispatcher("action-hint-bg")
        try {
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            var searchThread: Thread? = null
            var capturedStateBySearch: TestState? = null
            val engine = TestPlayEngine(
                onHintAction = { state ->
                    searchThread = Thread.currentThread()
                    capturedStateBySearch = state
                    searchStarted.countDown()
                    assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                },
            )
            val repository = FakeProgressRepository()
            val controller = PlayActionController.open(
                playModule = testModule(engine),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            var result: PlayActionHintResult<TestState, TestAction>? = null
            val hintJob = launch(start = CoroutineStart.UNDISPATCHED) { result = controller.requestHint(allowance) }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))

            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
            assertTrue(controller.undo())
            controller.pauseForBackground()
            controller.resumeFromBackground()
            controller.restart()

            releaseSearch.countDown()
            withTimeout(5_000) { hintJob.join() }

            assertNotEquals(callerThread, searchThread)
            assertEquals(0, capturedStateBySearch?.step)
            assertEquals(PlayActionHintResult.Stale, result)
            assertEquals(0, allowance.hintKeys.size)
            assertEquals(0, controller.snapshot.value.hintsUsed)
        } finally {
            background.close()
        }
    }

    @Test
    fun hintOnStateThatChangedDuringSearchIsNotShownAndNotCharged() = runBlocking {
        val background = NamedTestDispatcher("action-stale-hint-bg")
        try {
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            val engine = TestPlayEngine(
                onHintAction = {
                    searchStarted.countDown()
                    assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                },
            )
            val repository = FakeProgressRepository()
            val controller = PlayActionController.open(
                playModule = testModule(engine),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            var result: PlayActionHintResult<TestState, TestAction>? = null
            val hintJob = launch(start = CoroutineStart.UNDISPATCHED) { result = controller.requestHint(allowance) }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))

            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
            val writesBeforeRelease = repository.writes.size
            releaseSearch.countDown()
            withTimeout(5_000) { hintJob.join() }

            assertEquals(PlayActionHintResult.Stale, result)
            assertEquals(0, allowance.hintKeys.size)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertEquals(writesBeforeRelease, repository.writes.size)
        } finally {
            background.close()
        }
    }

    @Test
    fun applyRevealedHintActionFromOldStateReturnsFalseWithoutSearchingAndSameStateHasNoSecondSearch() = runBlocking {
        val background = NamedTestDispatcher("action-apply-hint-bg")
        try {
            val searchCount = AtomicInteger(0)
            val engine = TestPlayEngine(onHintAction = { searchCount.incrementAndGet() })
            val repository = FakeProgressRepository()
            val controller = PlayActionController.open(
                playModule = testModule(engine),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            val firstRevealed = controller.requestHint(allowance) as PlayActionHintResult.Available
            assertEquals(1, searchCount.get())
            assertEquals(1, controller.snapshot.value.hintsUsed)

            assertTrue(
                controller.applyRevealedHintAction(
                    action = firstRevealed.action,
                    expectedState = firstRevealed.state,
                ),
            )
            assertEquals(1, searchCount.get())
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(1, controller.snapshot.value.state.step)

            val secondRevealed = controller.requestHint(allowance) as PlayActionHintResult.Available
            assertEquals(2, searchCount.get())
            assertTrue(controller.applyAction(TestAction.AdvanceFrom(1)))
            val writesBeforeStaleApply = repository.writes.size

            assertFalse(
                controller.applyRevealedHintAction(
                    action = secondRevealed.action,
                    expectedState = secondRevealed.state,
                ),
            )
            assertEquals(2, searchCount.get())
            assertEquals(writesBeforeStaleApply, repository.writes.size)
            assertEquals(2, controller.snapshot.value.state.step)
        } finally {
            background.close()
        }
    }

    @Test
    fun hintActionSuspendRunsOnConfiguredDispatcherAgainstCapturedState() = runBlocking {
        val callerThread = Thread.currentThread()
        val background = NamedTestDispatcher("action-spotlight-bg")
        try {
            var searchThread: Thread? = null
            var searchedState: TestState? = null
            val engine = TestPlayEngine(
                onHintAction = { state ->
                    searchThread = Thread.currentThread()
                    searchedState = state
                },
            )
            val controller = PlayActionController.open(
                playModule = testModule(engine),
                level = testLevel,
                progressRepository = FakeProgressRepository(),
                clock = FakeClock(1_000L),
                hintDispatcher = background,
            )
            val captured = controller.snapshot.value.state
            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))

            val hinted = controller.hintAction(captured)

            assertNotEquals(callerThread, searchThread)
            assertEquals(captured, searchedState)
            assertEquals(TestAction.AdvanceFrom(0), hinted)
        } finally {
            background.close()
        }
    }

    @Test
    fun oneArgApplyRevealedHintActionSearchesOnBackgroundDispatcherOffLock() = runBlocking {
        val callerThread = Thread.currentThread()
        val background = NamedTestDispatcher("action-legacy-apply-bg")
        try {
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            var searchThread: Thread? = null
            val engine = TestPlayEngine(
                onHintAction = {
                    searchThread = Thread.currentThread()
                    searchStarted.countDown()
                    assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                },
            )
            val controller = PlayActionController.open(
                playModule = testModule(engine),
                level = testLevel,
                progressRepository = FakeProgressRepository(),
                clock = FakeClock(1_000L),
                hintDispatcher = background,
            )

            var applied: Boolean? = null
            val applyJob = launch(start = CoroutineStart.UNDISPATCHED) {
                applied = controller.applyRevealedHintAction(TestAction.AdvanceFrom(0))
            }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))
            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
            releaseSearch.countDown()
            withTimeout(5_000) { applyJob.join() }

            assertNotEquals(callerThread, searchThread)
            assertEquals(false, applied)
            assertEquals(1, controller.snapshot.value.state.step)
        } finally {
            background.close()
        }
    }

    @Test
    fun suspendingSaveAfterApprovalIgnoresActionsAndShowsHintWithUsageSaved() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val saveStarted = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val repository = FakeProgressRepository().apply {
                var suspendNextSave = true
                suspendOnSave = {
                    if (suspendNextSave) {
                        suspendNextSave = false
                        saveStarted.complete(Unit)
                        releaseSave.await()
                    }
                }
            }
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
            )
            val interactionMutex = Mutex()
            val hintSession = createActionHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = interactionMutex,
                controller = controller,
                allowance = allowance,
            )
            var queuedInteraction = false
            fun performBoardInteraction(action: suspend () -> Unit) {
                if (hintSession.clearFeedback()) {
                    queuedInteraction = true
                    persistenceScope.launch { interactionMutex.withLock { action() } }
                }
            }

            hintSession.requestHint()
            withTimeout(5_000) { saveStarted.await() }

            assertEquals(1, allowance.chargedHintKeys.size)
            assertTrue(hintSession.state.value.pending)
            assertTrue(hintSession.state.value.committing)

            performBoardInteraction { controller.applyAction(TestAction.AdvanceFrom(0)) }
            performBoardInteraction { controller.undo() }
            performBoardInteraction { controller.redo() }
            performBoardInteraction { controller.restart() }
            hintSession.requestHint()
            assertFalse(queuedInteraction)
            assertFalse(controller.applyAction(TestAction.AdvanceFrom(0)))

            releaseSave.complete(Unit)
            val settled = withTimeout(5_000) { hintSession.state.first { !it.pending } }

            assertFalse(settled.pending)
            assertFalse(settled.committing)
            assertEquals(
                HintDialogState.Available(
                    hint = TestAction.AdvanceFrom(0),
                    state = TestState(TestPuzzle(4), step = 0),
                    highlightedCells = emptySet(),
                ),
                settled.request,
            )
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(0, controller.snapshot.value.state.step)
            assertFalse(controller.snapshot.value.canUndo)
            assertEquals(1, repository.writes.size)
            assertEquals(1, repository.writes.last().hintsUsed)
            assertFalse(queuedInteraction)

            assertTrue(hintSession.clearFeedback())
            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
            assertEquals(1, controller.snapshot.value.state.step)
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun invalidatingBeforeCommitPhaseChargesNothing() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val directRepository = FakeProgressRepository()
            val directAllowance = SuspendableTrackingAllowance()
            val directController = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = directRepository,
                clock = FakeClock(1_000L),
            )
            assertEquals(
                PlayActionHintResult.Stale,
                directController.requestHint(directAllowance) { false },
            )
            assertTrue(directAllowance.requestedHintKeys.isEmpty())
            assertTrue(directAllowance.chargedHintKeys.isEmpty())
            assertEquals(0, directController.snapshot.value.hintsUsed)
            assertTrue(directRepository.writes.isEmpty())

            val repository = FakeProgressRepository()
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
            )
            lateinit var hintSession: HintSession<TestAction, TestState>
            var sessionResult: PlayActionHintResult<TestState, TestAction>? = null
            val resultRecorded = CompletableDeferred<Unit>()
            hintSession = HintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { beginCommit ->
                    val result = controller.requestHint(allowance) {
                        assertTrue(hintSession.clearFeedback())
                        beginCommit()
                    }
                    sessionResult = result
                    resultRecorded.complete(Unit)
                    when (result) {
                        is PlayActionHintResult.Available -> HintSessionResult.Available(
                            hint = result.action,
                            state = result.state,
                            highlightedCells = emptySet(),
                        )
                        PlayActionHintResult.NoStep -> HintSessionResult.NoStep
                        PlayActionHintResult.NotAllowed -> HintSessionResult.NotAllowed
                        PlayActionHintResult.Stale -> HintSessionResult.Stale
                    }
                },
                apply = { _, _ -> false },
            )

            hintSession.requestHint()
            withTimeout(5_000) { resultRecorded.await() }
            val settled = withTimeout(5_000) { hintSession.state.first { !it.pending } }

            assertEquals(PlayActionHintResult.Stale, sessionResult)
            assertFalse(settled.committing)
            assertNull(settled.request)
            assertTrue(allowance.requestedHintKeys.isEmpty())
            assertTrue(allowance.chargedHintKeys.isEmpty())
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(repository.writes.isEmpty())
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun disposeDuringCommitPhaseFinishesNonCancellableChargeAndSaveAndSameBoardIsAlreadyCharged() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val allowStarted = CompletableDeferred<Unit>()
            val releaseAllow = CompletableDeferred<Unit>()
            val saveStarted = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val saveFinished = CompletableDeferred<Unit>()
            val allowance = SuspendableTrackingAllowance(
                suspendOnAllow = {
                    allowStarted.complete(Unit)
                    releaseAllow.await()
                },
            )
            val repository = FakeProgressRepository().apply {
                var suspendFirstSave = true
                suspendOnSave = {
                    if (suspendFirstSave) {
                        suspendFirstSave = false
                        saveStarted.complete(Unit)
                        releaseSave.await()
                    }
                }
                onSaveCompleted = { saveFinished.complete(Unit) }
            }
            val controller = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
            )
            val hintSession = createActionHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                controller = controller,
                allowance = allowance,
            )

            hintSession.requestHint()
            withTimeout(5_000) { allowStarted.await() }
            hintSession.dispose()
            searchScope.cancel()
            assertFalse(hintSession.state.value.pending)
            assertFalse(hintSession.state.value.committing)

            releaseAllow.complete(Unit)
            withTimeout(5_000) { saveStarted.await() }
            releaseSave.complete(Unit)
            withTimeout(5_000) { saveFinished.await() }
            withTimeout(5_000) { controller.snapshot.first { it.hintsUsed == 1 } }
            controller.pauseForBackground()

            assertEquals(1, allowance.chargedHintKeys.size)
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(1, repository.writes.last().hintsUsed)

            val reopened = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(2_000L),
            )
            val repeatResult = reopened.requestHint(allowance)
            assertTrue(repeatResult is PlayActionHintResult.Available)
            assertEquals(1, allowance.chargedHintKeys.size)
            assertEquals(1, reopened.snapshot.value.hintsUsed)
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun errorInAllowHintOrSaveEndsPendingAndCommitPhaseWithoutIncrementingHintsUsed() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val repository = FakeProgressRepository().apply {
                throwOnSave = { IllegalStateException("disk full") }
            }
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayActionController.open(
                playModule = testModule(TestPlayEngine()),
                level = testLevel,
                progressRepository = repository,
                clock = FakeClock(1_000L),
            )
            var saveErrors = 0
            val hintSession = createActionHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                controller = controller,
                allowance = allowance,
                onSaveError = { saveErrors += 1 },
            )

            hintSession.requestHint()
            val afterSaveError = withTimeout(5_000) { hintSession.state.first { !it.pending } }
            assertFalse(afterSaveError.pending)
            assertFalse(afterSaveError.committing)
            assertNull(afterSaveError.request)
            assertEquals(1, saveErrors)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(hintSession.clearFeedback())

            repository.throwOnSave = null
            allowance.chargedHintKeys.clear()
            allowance.throwOnAllow = { IllegalStateException("allowance failure") }
            hintSession.requestHint()
            val afterAllowError = withTimeout(5_000) { hintSession.state.first { !it.pending } }
            assertFalse(afterAllowError.pending)
            assertFalse(afterAllowError.committing)
            assertNull(afterAllowError.request)
            assertEquals(2, saveErrors)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(hintSession.clearFeedback())

            allowance.throwOnAllow = null
            assertTrue(controller.applyAction(TestAction.AdvanceFrom(0)))
            assertEquals(1, controller.snapshot.value.state.step)
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    private fun createActionHintSession(
        searchScope: CoroutineScope,
        persistenceScope: CoroutineScope,
        interactionMutex: Mutex,
        controller: PlayActionController<TestPuzzle, TestState, TestAction>,
        allowance: Allowance,
        onSaveError: () -> Unit = {},
    ): HintSession<TestAction, TestState> = HintSession(
        searchScope = searchScope,
        persistenceScope = persistenceScope,
        interactionMutex = interactionMutex,
        onSaveError = onSaveError,
        onSaveSuccess = {},
        search = { beginCommit ->
            when (val result = controller.requestHint(allowance, beginCommit)) {
                is PlayActionHintResult.Available -> HintSessionResult.Available(
                    hint = result.action,
                    state = result.state,
                    highlightedCells = emptySet(),
                )
                PlayActionHintResult.NoStep -> HintSessionResult.NoStep
                PlayActionHintResult.NotAllowed -> HintSessionResult.NotAllowed
                PlayActionHintResult.Stale -> HintSessionResult.Stale
            }
        },
        apply = controller::applyRevealedHintAction,
    )

    private suspend fun <T : Throwable> assertThrowsSuspend(
        exceptionClass: Class<T>,
        block: suspend () -> Unit,
    ) {
        var threwExpected = false
        try {
            block()
        } catch (thrown: Throwable) {
            if (!exceptionClass.isInstance(thrown)) {
                throw thrown
            }
            threwExpected = true
        }
        assertTrue(threwExpected) { "Expected ${exceptionClass.simpleName} to be thrown" }
    }

    private fun testModule(engine: TestPlayEngine) = EnginePlayGameModule(
        engine = engine,
        puzzleOf = TestState::puzzle,
        interstitialRule = { 1 },
    )

    private data class TestPuzzle(val targetSteps: Int)

    private data class TestState(val puzzle: TestPuzzle, val step: Int, val lost: Boolean = false)

    private sealed interface TestAction {
        data class AdvanceFrom(val expectedStep: Int) : TestAction
    }

    private class TestPlayEngine(
        private val onApplyAction: (TestState) -> Unit = {},
        private val onHintAction: (TestState) -> Unit = {},
        private val onEncodeState: (TestState) -> Unit = {},
        private val onIsWon: (TestState) -> Unit = {},
        private val onIsLost: (TestState) -> Unit = {},
    ) : PlayEngine<TestPuzzle, TestState, TestAction> {
        override val id: String = "action-test"

        override fun decodePuzzle(line: String): TestPuzzle = TestPuzzle(targetSteps = 4)

        override fun encodePuzzle(puzzle: TestPuzzle): String = "action-test|${puzzle.targetSteps}"

        override fun initialState(puzzle: TestPuzzle): TestState = TestState(puzzle, step = 0)

        override fun applyAction(state: TestState, action: TestAction): TestState {
            onApplyAction(state)
            return when (action) {
                is TestAction.AdvanceFrom -> {
                    require(state.step == action.expectedStep) {
                        "Stale action for step ${action.expectedStep} at ${state.step}"
                    }
                    state.copy(step = state.step + 1)
                }
            }
        }

        override fun isWon(puzzle: TestPuzzle, state: TestState): Boolean {
            onIsWon(state)
            return !state.lost && state.step >= puzzle.targetSteps
        }

        override fun isLost(puzzle: TestPuzzle, state: TestState): Boolean {
            onIsLost(state)
            return state.lost
        }

        override fun hintAction(puzzle: TestPuzzle, state: TestState): TestAction? {
            onHintAction(state)
            if (state.lost || state.step >= puzzle.targetSteps) return null
            return TestAction.AdvanceFrom(state.step)
        }

        override fun generate(rng: SplitMix64, pack: Pack): TestPuzzle = TestPuzzle(targetSteps = 4)

        override fun encodeState(state: TestState): ByteArray {
            onEncodeState(state)
            return byteArrayOf(
                state.puzzle.targetSteps.toByte(),
                state.step.toByte(),
                if (state.lost) 1 else 0,
            )
        }

        override fun decodeState(bytes: ByteArray): TestState {
            require(bytes.size == 3)
            return TestState(
                puzzle = TestPuzzle(bytes[0].toInt()),
                step = bytes[1].toInt(),
                lost = bytes[2].toInt() == 1,
            )
        }

        override fun applyContinue(state: TestState): TestState {
            require(state.lost)
            return state.copy(lost = false)
        }
    }

    private class FakeProgressRepository : ProgressRepository {
        private val saved = mutableMapOf<Triple<String, String, Long>, LevelProgress>()
        val writes = mutableListOf<LevelProgress>()
        var suspendOnSave: (suspend () -> Unit)? = null
        var throwOnSave: (() -> Throwable)? = null
        var onSaveCompleted: (() -> Unit)? = null

        override fun observeLevelProgress(gameId: String, levelId: String): Flow<LevelProgress?> =
            flowOf(latest(gameId, levelId))

        private fun latest(gameId: String, levelId: String): LevelProgress? =
            saved.values.filter { it.gameId == gameId && it.levelId == levelId }.maxByOrNull { it.attemptNumber }

        override suspend fun getLevelProgress(gameId: String, levelId: String): LevelProgress? =
            latest(gameId, levelId)

        override suspend fun getAttemptProgress(gameId: String, levelId: String, attemptNumber: Long): LevelProgress? =
            saved[Triple(gameId, levelId, attemptNumber)]

        override suspend fun getBestTimeMillis(gameId: String, levelId: String): Long? =
            saved.values.filter { it.gameId == gameId && it.levelId == levelId }.mapNotNull { it.bestTimeMillis }.minOrNull()

        override suspend fun saveLevelProgress(progress: LevelProgress) {
            suspendOnSave?.invoke()
            throwOnSave?.let { throw it() }
            val copy = progress.copy(stateBytes = progress.stateBytes.copyOf())
            saved[Triple(progress.gameId, progress.levelId, progress.attemptNumber)] = copy
            writes += copy
            onSaveCompleted?.invoke()
        }

        override suspend fun deleteLevelProgress(gameId: String, levelId: String) {
            saved.keys.removeAll { it.first == gameId && it.second == levelId }
        }
    }

    private class FakeClock(var currentMillis: Long) : MonotonicClock {
        override fun nowMillis(): Long = currentMillis
    }

    private class RecordingAllowance : Allowance {
        val hintKeys = mutableListOf<String>()

        override suspend fun allowHint(hintKey: String): HintAllowanceDecision {
            hintKeys += hintKey
            return HintAllowanceDecision.Allowed
        }

        override suspend fun allowCheck(): Boolean = true
    }

    private class SuspendableTrackingAllowance(
        var suspendOnAllow: (suspend () -> Unit)? = null,
        var throwOnAllow: (() -> Throwable)? = null,
    ) : Allowance {
        val chargedHintKeys = linkedSetOf<String>()
        val requestedHintKeys = mutableListOf<String>()

        override suspend fun allowHint(hintKey: String): HintAllowanceDecision {
            requestedHintKeys += hintKey
            if (hintKey in chargedHintKeys) {
                return HintAllowanceDecision.AlreadyCharged
            }
            suspendOnAllow?.invoke()
            throwOnAllow?.let { throw it() }
            chargedHintKeys += hintKey
            return HintAllowanceDecision.Allowed
        }

        override suspend fun allowCheck(): Boolean = true
    }

    private class NamedTestDispatcher(namePrefix: String) : CoroutineDispatcher() {
        private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, namePrefix).apply { isDaemon = true }
        }

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            executor.execute(block)
        }

        fun close() {
            executor.shutdownNow()
        }
    }

    private companion object {
        val testLevel = GameLevel(
            ref = LevelRef("action-test", "action-easy-001", Pack.EASY),
            size = 4,
            puzzle = TestPuzzle(targetSteps = 4),
        )
    }
}