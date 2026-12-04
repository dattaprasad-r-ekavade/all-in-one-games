package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.Mark
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.RawEnglish
import com.datathecodie.witgrid.engine.core.Technique
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HintControllerTest {
    @Test
    fun mistakeHintTakesPriorityAndHasNoTechnique() = runBlocking {
        val mistakeCell = Cell(2)
        var nextStepCalls = 0
        var recordedMistakes = 0
        val controller = controller(
            mistakes = listOf(mistakeCell, mistakeCell),
            nextStep = { nextStepCalls += 1; sampleStep() },
            recordHintUse = { recordedMistakes += 1 },
        )

        val hint = controller.requestHint()

        assertEquals(HintRequest.Available(HintUi.Mistake(listOf(mistakeCell))), hint)
        assertEquals(0, nextStepCalls)
        assertEquals(1, recordedMistakes)
    }

    @Test
    fun logicalHintReturnsEvidenceAndCanBeApplied() = runBlocking {
        val step = sampleStep()
        var applied: HintStep? = null
        val controller = controller(
            nextStep = { step },
            applyStep = { applied = it; true },
        )

        val hint = controller.requestHint()

        assertEquals(HintRequest.Available(HintUi.Step(step)), hint)
        assertTrue(controller.apply((hint as HintRequest.Available).hint as HintUi.Step))
        assertEquals(step, applied)
    }

    @Test
    fun requestReturnsNullWhenNoStepRemains() = runBlocking {
        val controller = controller(nextStep = { null })

        assertEquals(HintRequest.NoStep, controller.requestHint())
    }

    @Test
    fun checkReportsMistakesOrClearBoard() = runBlocking {
        var mistakes = listOf(Cell(4))
        val controller = controller(mistakes = { mistakes })

        assertEquals(CheckUi.Mistakes(listOf(Cell(4))), controller.check())
        mistakes = emptyList()
        assertEquals(CheckUi.Clear, controller.check())
    }

    @Test
    fun deniedAllowanceDoesNotRevealOrRecordUsefulAdvice() = runBlocking {
        var readCount = 0
        var recordedUses = 0
        val controller = controller(
            mistakes = { readCount += 1; emptyList() },
            nextStep = { sampleStep() },
            recordHintUse = { recordedUses += 1 },
            allowance = DenyAll,
        )

        assertEquals(HintRequest.NotAllowed, controller.requestHint())
        assertEquals(CheckUi.NotAllowed, controller.check())
        assertEquals(1, readCount)
        assertEquals(0, recordedUses)
    }

    @Test
    fun repeatedSameHintOnUnchangedBoardIsAlreadyCharged() = runBlocking {
        var recordedUses = 0
        val controller = controller(
            nextStep = { sampleStep() },
            recordHintUse = { recordedUses += 1 },
            allowance = AlreadyChargedHint,
        )

        assertEquals(HintRequest.Available(HintUi.Step(sampleStep())), controller.requestHint())
        assertEquals(0, recordedUses)
    }

    @Test
    fun unavailableHintDoesNotAskForOrSpendAnAllowance() = runBlocking {
        var allowanceCalls = 0
        val allowance = object : Allowance {
            override suspend fun allowHint(hintKey: String): HintAllowanceDecision {
                allowanceCalls += 1
                return HintAllowanceDecision.Denied
            }

            override suspend fun allowCheck(): Boolean = false
        }
        val controller = controller(allowance = allowance)

        assertEquals(HintRequest.NoStep, controller.requestHint())
        assertEquals(0, allowanceCalls)
    }

    @Test
    fun hintKeyChangesWhenBoardChanges() = runBlocking {
        val allowance = RecordingAllowance()
        var board = "first-board"
        val controller = HintController(
            currentMistakes = { emptyList() },
            nextStep = ::sampleStep,
            applyStep = { true },
            recordHintUse = {},
            allowance = allowance,
            boardKey = { board },
        )

        controller.requestHint()
        board = "changed-board"
        controller.requestHint()

        assertEquals(2, allowance.hintKeys.size)
        assertNotEquals(allowance.hintKeys.first(), allowance.hintKeys.last())
    }

    @Test
    fun hintSearchRunsOnConfiguredDispatcher() = runBlocking {
        val callerThread = Thread.currentThread()
        val background = NamedTestDispatcher("hint-controller-bg")
        try {
            var searchThread: Thread? = null
            val controller = HintController(
                currentMistakes = { emptyList() },
                nextStep = {
                    searchThread = Thread.currentThread()
                    sampleStep()
                },
                applyStep = { true },
                recordHintUse = {},
                hintDispatcher = background,
            )

            val request = controller.requestHint()

            assertTrue(request is HintRequest.Available)
            assertNotEquals(callerThread, searchThread)
            assertTrue(searchThread?.name?.startsWith("hint-controller-bg") == true)
        } finally {
            background.close()
        }
    }

    @Test
    fun boardChangingDuringSearchReturnsStaleAndDoesNotChargeOrRecord() = runBlocking {
        val background = NamedTestDispatcher("hint-stale-bg")
        try {
            var board = "first-board"
            var recordedUses = 0
            val allowance = RecordingAllowance()
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            val controller = HintController(
                currentMistakes = { emptyList() },
                nextStep = {
                    searchStarted.countDown()
                    assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                    sampleStep()
                },
                applyStep = { true },
                recordHintUse = { recordedUses += 1 },
                allowance = allowance,
                boardKey = { board },
                hintDispatcher = background,
            )

            var request: HintRequest? = null
            val job = launch(start = CoroutineStart.UNDISPATCHED) { request = controller.requestHint() }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))
            board = "changed-board"
            releaseSearch.countDown()
            withTimeout(5_000) { job.join() }

            assertEquals(HintRequest.Stale, request)
            assertEquals(0, allowance.hintKeys.size)
            assertEquals(0, recordedUses)
        } finally {
            background.close()
        }
    }

    @Test
    fun applyOfStepFromOldBoardStateReturnsFalseWithoutApplying() = runBlocking {
        var board = "first-board"
        var applyCalls = 0
        val controller = HintController(
            currentMistakes = { emptyList() },
            nextStep = ::sampleStep,
            applyStep = { applyCalls += 1; true },
            recordHintUse = {},
            boardKey = { board },
        )

        val request = controller.requestHint() as HintRequest.Available
        val step = request.hint as HintUi.Step
        board = "changed-board"

        assertFalse(controller.apply(step))
        assertEquals(0, applyCalls)
    }

    @Test
    fun hintSessionCancelsPreviousSearchAndClearsPendingOnNewRequest() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            var attempt = 0
            val firstStarted = CompletableDeferred<Unit>()
            val firstCancelled = CompletableDeferred<Unit>()
            val releaseSecond = CompletableDeferred<Unit>()
            val stepTwo = sampleStep().copy(message = HintText(RawEnglish("Second hint.")))
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { _ ->
                    attempt += 1
                    if (attempt == 1) {
                        firstStarted.complete(Unit)
                        try {
                            CompletableDeferred<Unit>().await()
                            HintSessionResult.NoStep
                        } catch (exception: CancellationException) {
                            firstCancelled.complete(Unit)
                            throw exception
                        }
                    } else {
                        releaseSecond.await()
                        HintSessionResult.Available(
                            hint = HintUi.Step(stepTwo),
                            state = "state-2",
                            highlightedCells = stepTwo.cells.toSet(),
                        )
                    }
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            withTimeout(5_000) { firstStarted.await() }
            assertTrue(session.state.value.pending)

            session.requestHint()
            withTimeout(5_000) { firstCancelled.await() }
            assertTrue(session.state.value.pending)

            releaseSecond.complete(Unit)
            val settled = withTimeout(5_000) { session.state.first { !it.pending } }

            assertFalse(settled.pending)
            assertEquals(
                HintDialogState.Available(
                    hint = HintUi.Step(stepTwo),
                    state = "state-2",
                    highlightedCells = stepTwo.cells.toSet(),
                ),
                settled.request,
            )
            assertEquals(stepTwo.cells.toSet(), settled.highlightedCells)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionDisposeCancelsSearchAndClearsPending() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val started = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { _ ->
                    started.complete(Unit)
                    try {
                        CompletableDeferred<Unit>().await()
                        HintSessionResult.NoStep
                    } catch (exception: CancellationException) {
                        cancelled.complete(Unit)
                        throw exception
                    }
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            withTimeout(5_000) { started.await() }
            assertTrue(session.state.value.pending)

            session.dispose()
            withTimeout(5_000) { cancelled.await() }

            assertFalse(session.state.value.pending)
            assertNull(session.state.value.request)
            assertEquals(emptySet<Cell>(), session.state.value.highlightedCells)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionClearsPendingWhenSearchOrApplyThrowsAndHandlesStaleApply() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            var saveErrors = 0
            var shouldThrowOnSearch = true
            var shouldThrowOnApply = false
            var applyReturnValue = false
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = { saveErrors += 1 },
                onSaveSuccess = {},
                search = { _ ->
                    if (shouldThrowOnSearch) {
                        throw IllegalStateException("search failure")
                    }
                    HintSessionResult.Available(
                        hint = HintUi.Step(sampleStep()),
                        state = "state-1",
                        highlightedCells = setOf(Cell(0)),
                    )
                },
                apply = { _, _ ->
                    if (shouldThrowOnApply) {
                        throw IllegalStateException("save failure")
                    }
                    applyReturnValue
                },
            )

            session.requestHint()
            val afterError = withTimeout(5_000) { session.state.first { !it.pending } }
            assertFalse(afterError.pending)
            assertEquals(1, saveErrors)

            shouldThrowOnSearch = false
            session.requestHint()
            val revealed = withTimeout(5_000) { session.state.first { !it.pending && it.request != null } }
            val available = revealed.request as HintDialogState.Available

            shouldThrowOnApply = true
            session.applyHint(available.hint, available.state)
            val afterApplyError = withTimeout(5_000) { session.state.first { !it.pending } }
            assertFalse(afterApplyError.pending)
            assertEquals(2, saveErrors)

            shouldThrowOnApply = false
            applyReturnValue = false
            session.applyHint(available.hint, available.state)
            val afterStaleApply = withTimeout(5_000) { session.state.first { !it.pending && it.request == HintDialogState.NoStep } }
            assertFalse(afterStaleApply.pending)
            assertEquals(HintDialogState.NoStep, afterStaleApply.request)
            assertEquals(emptySet<Cell>(), afterStaleApply.highlightedCells)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionIgnoresClearFeedbackAndNewRequestsDuringCommitPhaseUntilPublished() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            var searchAttempts = 0
            val commitStarted = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val step = sampleStep()
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { beginCommit ->
                    searchAttempts += 1
                    assertTrue(beginCommit())
                    commitStarted.complete(Unit)
                    withContext(NonCancellable) { releaseSave.await() }
                    HintSessionResult.Available(
                        hint = HintUi.Step(step),
                        state = "state-1",
                        highlightedCells = step.cells.toSet(),
                    )
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            withTimeout(5_000) { commitStarted.await() }
            assertTrue(session.state.value.pending)
            assertTrue(session.state.value.committing)

            assertFalse(session.clearFeedback())
            session.requestHint()
            assertEquals(1, searchAttempts)
            assertTrue(session.state.value.pending)
            assertTrue(session.state.value.committing)

            releaseSave.complete(Unit)
            val settled = withTimeout(5_000) { session.state.first { !it.pending } }
            assertFalse(settled.pending)
            assertFalse(settled.committing)
            assertEquals(
                HintDialogState.Available(
                    hint = HintUi.Step(step),
                    state = "state-1",
                    highlightedCells = step.cells.toSet(),
                ),
                settled.request,
            )
            assertEquals(step.cells.toSet(), settled.highlightedCells)
            assertTrue(session.clearFeedback())
            assertNull(session.state.value.request)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionInvalidationBeforeCommitPhaseRejectsCommitAndChargesNothing() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val readyToCommit = CompletableDeferred<Unit>()
            val proceedToCommit = CompletableDeferred<Unit>()
            val searchFinished = CompletableDeferred<Unit>()
            var commitAccepted: Boolean? = null
            var chargedCount = 0
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { beginCommit ->
                    try {
                        readyToCommit.complete(Unit)
                        withContext(NonCancellable) {
                            proceedToCommit.await()
                            val accepted = beginCommit()
                            commitAccepted = accepted
                            if (!accepted) {
                                HintSessionResult.Stale
                            } else {
                                chargedCount += 1
                                HintSessionResult.Available(
                                    hint = HintUi.Step(sampleStep()),
                                    state = "state-1",
                                    highlightedCells = setOf(Cell(0)),
                                )
                            }
                        }
                    } finally {
                        searchFinished.complete(Unit)
                    }
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            withTimeout(5_000) { readyToCommit.await() }
            assertFalse(session.state.value.committing)

            assertTrue(session.clearFeedback())
            proceedToCommit.complete(Unit)
            withTimeout(5_000) { searchFinished.await() }

            assertEquals(false, commitAccepted)
            assertEquals(0, chargedCount)
            assertFalse(session.state.value.pending)
            assertFalse(session.state.value.committing)
            assertNull(session.state.value.request)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionDisposeDuringCommitPhaseAllowsNonCancellableWorkToFinish() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val commitStarted = CompletableDeferred<Unit>()
            val releaseAllow = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val workFinished = CompletableDeferred<Unit>()
            var charged = false
            var saved = false
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { beginCommit ->
                    assertTrue(beginCommit())
                    commitStarted.complete(Unit)
                    withContext(NonCancellable) {
                        releaseAllow.await()
                        charged = true
                        releaseSave.await()
                        saved = true
                        workFinished.complete(Unit)
                    }
                    HintSessionResult.Available(
                        hint = HintUi.Step(sampleStep()),
                        state = "state-1",
                        highlightedCells = setOf(Cell(0)),
                    )
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            withTimeout(5_000) { commitStarted.await() }
            session.dispose()
            assertFalse(session.state.value.pending)
            assertFalse(session.state.value.committing)

            releaseAllow.complete(Unit)
            releaseSave.complete(Unit)
            withTimeout(5_000) { workFinished.await() }

            assertTrue(charged)
            assertTrue(saved)
            assertFalse(session.state.value.pending)
            assertFalse(session.state.value.committing)
            assertNull(session.state.value.request)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun hintSessionEndsPendingAndCommitPhaseWhenCommitThrows() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            var saveErrors = 0
            var shouldThrow = true
            val step = sampleStep()
            val session = HintSession<HintUi, String>(
                searchScope = scope,
                persistenceScope = scope,
                interactionMutex = Mutex(),
                onSaveError = { saveErrors += 1 },
                onSaveSuccess = {},
                search = { beginCommit ->
                    assertTrue(beginCommit())
                    if (shouldThrow) {
                        throw IllegalStateException("save failed")
                    }
                    HintSessionResult.Available(
                        hint = HintUi.Step(step),
                        state = "state-1",
                        highlightedCells = step.cells.toSet(),
                    )
                },
                apply = { _, _ -> true },
            )

            session.requestHint()
            val afterError = withTimeout(5_000) { session.state.first { !it.pending } }
            assertFalse(afterError.pending)
            assertFalse(afterError.committing)
            assertNull(afterError.request)
            assertEquals(1, saveErrors)
            assertTrue(session.clearFeedback())

            shouldThrow = false
            session.requestHint()
            val recovered = withTimeout(5_000) { session.state.first { !it.pending && it.request != null } }
            assertFalse(recovered.pending)
            assertFalse(recovered.committing)
            assertEquals(
                HintDialogState.Available(
                    hint = HintUi.Step(step),
                    state = "state-1",
                    highlightedCells = step.cells.toSet(),
                ),
                recovered.request,
            )
        } finally {
            scope.cancel()
        }
    }

    private fun controller(
        mistakes: List<Cell> = emptyList(),
        nextStep: () -> HintStep? = { null },
        applyStep: suspend (HintStep) -> Boolean = { false },
        recordHintUse: suspend (String) -> Unit = {},
        allowance: Allowance = AlwaysAllow,
    ) = controller(
        mistakes = { mistakes },
        nextStep = nextStep,
        applyStep = applyStep,
        recordHintUse = recordHintUse,
        allowance = allowance,
    )

    private fun controller(
        mistakes: () -> List<Cell>,
        nextStep: () -> HintStep? = { null },
        applyStep: suspend (HintStep) -> Boolean = { false },
        recordHintUse: suspend (String) -> Unit = {},
        allowance: Allowance = AlwaysAllow,
    ) = HintController(mistakes, nextStep, applyStep, recordHintUse, allowance)

    private fun sampleStep() = HintStep(
        technique = Technique("test", "Single cell", 0),
        cells = listOf(Cell(0)),
        explanation = "Only one value fits this cell.",
        moves = listOf(Move.SetMark(Cell(0), Mark.FILLED)),
    )

    private object DenyAll : Allowance {
        override suspend fun allowHint(hintKey: String): HintAllowanceDecision = HintAllowanceDecision.Denied

        override suspend fun allowCheck(): Boolean = false
    }

    private object AlreadyChargedHint : Allowance {
        override suspend fun allowHint(hintKey: String): HintAllowanceDecision =
            HintAllowanceDecision.AlreadyCharged

        override suspend fun allowCheck(): Boolean = true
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
}
