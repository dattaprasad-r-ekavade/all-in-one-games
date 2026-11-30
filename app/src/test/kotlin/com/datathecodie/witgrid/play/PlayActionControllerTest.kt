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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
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
        var throwOnSave: (() -> Throwable)? = null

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
            throwOnSave?.let { throw it() }
            val copy = progress.copy(stateBytes = progress.stateBytes.copyOf())
            saved[Triple(progress.gameId, progress.levelId, progress.attemptNumber)] = copy
            writes += copy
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