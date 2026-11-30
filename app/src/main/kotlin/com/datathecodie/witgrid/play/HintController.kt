package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.HintStep
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface HintUi {
    val cells: List<Cell>

    data class Mistake(override val cells: List<Cell>) : HintUi

    data class Step(val hintStep: HintStep) : HintUi {
        override val cells: List<Cell> = hintStep.cells
    }
}

sealed interface CheckUi {
    data class Mistakes(val cells: List<Cell>) : CheckUi

    data object Clear : CheckUi

    data object NotAllowed : CheckUi
}

sealed interface HintRequest {
    data class Available(val hint: HintUi) : HintRequest

    data object NoStep : HintRequest

    data object NotAllowed : HintRequest

    data object Stale : HintRequest
}

interface Allowance {
    suspend fun allowHint(hintKey: String): HintAllowanceDecision

    suspend fun allowCheck(): Boolean
}

sealed interface HintAllowanceDecision {
    data object Allowed : HintAllowanceDecision

    data object AlreadyCharged : HintAllowanceDecision

    data object Denied : HintAllowanceDecision
}

object AlwaysAllow : Allowance {
    override suspend fun allowHint(hintKey: String): HintAllowanceDecision = HintAllowanceDecision.Allowed

    override suspend fun allowCheck(): Boolean = true
}

class HintController(
    private val currentMistakes: () -> List<Cell>,
    private val nextStep: () -> HintStep?,
    private val applyStep: suspend (HintStep) -> Boolean,
    private val recordHintUse: suspend (String) -> Unit,
    private val allowance: Allowance = AlwaysAllow,
    private val boardKey: () -> String = { "" },
    private val hintDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private var revealedBoardKey: String? = null
    private var revealedStep: HintStep? = null

    suspend fun requestHint(): HintRequest {
        val capturedBoardKey = boardKey()
        val mistakes = currentMistakes().distinct()
        val hint = if (mistakes.isNotEmpty()) {
            HintUi.Mistake(mistakes)
        } else {
            val step = withContext(hintDispatcher) { nextStep() }
            coroutineContext.ensureActive()
            if (boardKey() != capturedBoardKey) {
                return HintRequest.Stale
            }
            step?.let(HintUi::Step) ?: return HintRequest.NoStep
        }
        if (boardKey() != capturedBoardKey) {
            return HintRequest.Stale
        }

        val hintKey = stableStepHintKey(capturedBoardKey, hint)
        val request = authorizeHint(
            hintKey = hintKey,
            allowance = allowance,
            onAllowed = { recordHintUse(hintKey) },
            available = { HintRequest.Available(hint) },
            notAllowed = HintRequest.NotAllowed,
        )
        if (request is HintRequest.Available && hint is HintUi.Step) {
            revealedBoardKey = capturedBoardKey
            revealedStep = hint.hintStep
        }
        return request
    }

    suspend fun apply(step: HintUi.Step): Boolean {
        val expectedKey = revealedBoardKey
        if (revealedStep == step.hintStep && expectedKey != null && boardKey() != expectedKey) {
            return false
        }
        return applyStep(step.hintStep)
    }

    suspend fun check(): CheckUi {
        if (!allowance.allowCheck()) return CheckUi.NotAllowed

        val mistakes = currentMistakes().distinct()
        return if (mistakes.isEmpty()) CheckUi.Clear else CheckUi.Mistakes(mistakes)
    }
}

internal sealed interface HintSessionResult<out H : Any, out S : Any> {
    data class Available<H : Any, S : Any>(
        val hint: H,
        val state: S,
        val highlightedCells: Set<Cell>,
    ) : HintSessionResult<H, S>

    data object NoStep : HintSessionResult<Nothing, Nothing>

    data object NotAllowed : HintSessionResult<Nothing, Nothing>

    data object Stale : HintSessionResult<Nothing, Nothing>
}

internal sealed interface HintDialogState<out H : Any, out S : Any> {
    data class Available<H : Any, S : Any>(
        val hint: H,
        val state: S,
        val highlightedCells: Set<Cell>,
    ) : HintDialogState<H, S>

    data object NoStep : HintDialogState<Nothing, Nothing>

    data object NotAllowed : HintDialogState<Nothing, Nothing>
}

internal data class HintSessionState<out H : Any, out S : Any>(
    val request: HintDialogState<H, S>? = null,
    val highlightedCells: Set<Cell> = emptySet(),
    val pending: Boolean = false,
    val committing: Boolean = false,
)

/**
 * Coordinates hint search cancellation, generation checks, and pending state across a play screen.
 */
internal class HintSession<H : Any, S : Any>(
    private val searchScope: CoroutineScope,
    private val persistenceScope: CoroutineScope,
    private val interactionMutex: Mutex,
    private val onSaveError: () -> Unit,
    private val onSaveSuccess: () -> Unit,
    private val search: suspend (beginCommit: () -> Boolean) -> HintSessionResult<H, S>,
    private val apply: suspend (H, S) -> Boolean,
) {
    private val stateLock = Any()
    private var generation = 0L
    private var activeSearchJob: Job? = null
    private var committingGeneration: Long? = null
    private val mutableState = MutableStateFlow(HintSessionState<H, S>())

    val state: StateFlow<HintSessionState<H, S>> = mutableState.asStateFlow()

    /**
     * Clears hint feedback and cancels any pre-commit search, or returns `false` during commit
     * so conflicting board moves do not clear feedback or queue.
     */
    fun clearFeedback(): Boolean {
        val jobToCancel = synchronized(stateLock) {
            if (isCommittingLocked()) {
                return false
            }
            generation += 1
            val previousJob = activeSearchJob
            activeSearchJob = null
            mutableState.value = HintSessionState()
            previousJob
        }
        jobToCancel?.cancel()
        return true
    }

    fun dismiss() {
        synchronized(stateLock) {
            if (isCommittingLocked()) return
            mutableState.value = mutableState.value.copy(request = null)
        }
    }

    fun requestHint() {
        val (previousJob, requestGeneration) = synchronized(stateLock) {
            if (isCommittingLocked()) {
                return
            }
            generation += 1
            val priorJob = activeSearchJob
            activeSearchJob = null
            mutableState.value = HintSessionState(pending = true)
            priorJob to generation
        }
        previousJob?.cancel()

        val job = searchScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = coroutineContext[Job]
            val beginCommit: () -> Boolean = {
                synchronized(stateLock) {
                    if (
                        generation != requestGeneration ||
                        activeSearchJob !== currentJob ||
                        currentJob?.isActive != true
                    ) {
                        false
                    } else {
                        committingGeneration = requestGeneration
                        mutableState.value = mutableState.value.copy(committing = true)
                        true
                    }
                }
            }
            try {
                val result = search(beginCommit)
                synchronized(stateLock) {
                    endCommitLocked(requestGeneration)
                    if (generation == requestGeneration) {
                        activeSearchJob = null
                        mutableState.value = when (result) {
                            is HintSessionResult.Available -> HintSessionState(
                                request = HintDialogState.Available(
                                    hint = result.hint,
                                    state = result.state,
                                    highlightedCells = result.highlightedCells,
                                ),
                                highlightedCells = result.highlightedCells,
                                pending = false,
                                committing = false,
                            )
                            HintSessionResult.NoStep -> HintSessionState(
                                request = HintDialogState.NoStep,
                                highlightedCells = emptySet(),
                                pending = false,
                                committing = false,
                            )
                            HintSessionResult.NotAllowed -> HintSessionState(
                                request = HintDialogState.NotAllowed,
                                highlightedCells = emptySet(),
                                pending = false,
                                committing = false,
                            )
                            HintSessionResult.Stale -> HintSessionState(
                                pending = false,
                                committing = false,
                            )
                        }
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                val shouldReport = synchronized(stateLock) {
                    endCommitLocked(requestGeneration)
                    val active = generation == requestGeneration
                    if (active) {
                        activeSearchJob = null
                        mutableState.value = mutableState.value.copy(pending = false, committing = false)
                    }
                    active
                }
                if (shouldReport) {
                    onSaveError()
                }
            } finally {
                synchronized(stateLock) {
                    endCommitLocked(requestGeneration)
                    if (generation == requestGeneration) {
                        activeSearchJob = null
                        mutableState.value = mutableState.value.copy(pending = false, committing = false)
                    }
                }
            }
        }

        val shouldStart = synchronized(stateLock) {
            if (generation == requestGeneration) {
                activeSearchJob = job
                true
            } else {
                false
            }
        }
        if (shouldStart) {
            job.start()
        } else {
            job.cancel()
        }
    }

    fun applyHint(hint: H, forState: S) {
        val applyGeneration = synchronized(stateLock) {
            if (mutableState.value.pending || isCommittingLocked()) return
            mutableState.value = mutableState.value.copy(pending = true)
            generation
        }
        persistenceScope.launch {
            try {
                val applied = interactionMutex.withLock {
                    apply(hint, forState)
                }
                onSaveSuccess()
                val jobToCancel = synchronized(stateLock) {
                    if (generation == applyGeneration) {
                        if (applied) {
                            generation += 1
                            val job = activeSearchJob
                            activeSearchJob = null
                            mutableState.value = HintSessionState()
                            job
                        } else {
                            mutableState.value = HintSessionState(
                                request = HintDialogState.NoStep,
                                highlightedCells = emptySet(),
                                pending = false,
                            )
                            null
                        }
                    } else {
                        null
                    }
                }
                jobToCancel?.cancel()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                val shouldReport = synchronized(stateLock) {
                    val active = generation == applyGeneration
                    if (active) {
                        mutableState.value = mutableState.value.copy(pending = false)
                    }
                    active
                }
                if (shouldReport) {
                    onSaveError()
                }
            } finally {
                synchronized(stateLock) {
                    if (generation == applyGeneration) {
                        mutableState.value = mutableState.value.copy(pending = false)
                    }
                }
            }
        }
    }

    fun dispose() {
        val jobToCancel = synchronized(stateLock) {
            generation += 1
            committingGeneration = null
            val previousJob = activeSearchJob
            activeSearchJob = null
            mutableState.value = HintSessionState()
            previousJob
        }
        jobToCancel?.cancel()
    }

    private fun isCommittingLocked(): Boolean = committingGeneration != null

    private fun endCommitLocked(requestGeneration: Long) {
        if (committingGeneration == requestGeneration) {
            committingGeneration = null
        }
    }
}

internal suspend fun <R> authorizeHint(
    hintKey: String,
    allowance: Allowance,
    onAllowed: suspend () -> Unit,
    available: () -> R,
    notAllowed: R,
): R = withContext(NonCancellable) {
    when (allowance.allowHint(hintKey)) {
        HintAllowanceDecision.Denied -> notAllowed
        HintAllowanceDecision.AlreadyCharged -> available()
        HintAllowanceDecision.Allowed -> {
            onAllowed()
            available()
        }
    }
}

internal fun stableStepHintKey(boardFingerprint: String, hint: HintUi): String {
    val advice = when (hint) {
        is HintUi.Mistake -> "mistake:${hint.cells.sortedBy(Cell::index).joinToString { it.index.toString() }}"
        is HintUi.Step -> buildString {
            append("step:")
            append(hint.hintStep.technique.id)
            append(':')
            append(hint.cells.sortedBy(Cell::index).joinToString { it.index.toString() })
            append(':')
            append(hint.hintStep.moves.joinToString())
        }
    }
    return sha256Hex("$boardFingerprint|$advice")
}

internal fun stableActionHintKey(boardFingerprint: String, action: Any): String =
    sha256Hex("$boardFingerprint|action:$action")

internal fun sha256Hex(payload: String): String =
    sha256Hex(payload.toByteArray(Charsets.UTF_8))

internal fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { byte ->
        (byte.toInt() and 0xff).toString(16).padStart(2, '0')
    }
