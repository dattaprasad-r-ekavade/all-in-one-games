package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.History
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.GameModule
import com.datathecodie.witgrid.games.LevelRef
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * What the play screen shows. [mistakesMade] counts new wrong entries in this attempt.
 */
data class PlaySnapshot<S : Any>(
    val state: S,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val elapsedTimeMillis: Long,
    val hintsUsed: Int,
    val mistakes: List<Cell>,
    val mistakesMade: Int,
    val mistakesAllowed: Int,
    val mistakeLimitEnabled: Boolean,
    val failed: Boolean,
    val pendingContinueTransactionId: String?,
    val solved: Boolean,
    val completed: Boolean,
    val bestTimeMillis: Long?,
)

data class LevelSolvedEvent(
    val levelRef: LevelRef,
    val elapsedTimeMillis: Long,
    val hintsUsed: Int,
    val bestTimeMillis: Long,
    val mistakesMade: Int,
)

sealed interface PlayHintResult<out S : Any> {
    data class Available<S : Any>(val hint: HintUi, val state: S) : PlayHintResult<S>

    data object NoStep : PlayHintResult<Nothing>

    data object NotAllowed : PlayHintResult<Nothing>

    data object Stale : PlayHintResult<Nothing>
}

fun interface MonotonicClock {
    fun nowMillis(): Long
}

object SystemMonotonicClock : MonotonicClock {
    override fun nowMillis(): Long = System.nanoTime() / NANOS_PER_MILLISECOND

    private const val NANOS_PER_MILLISECOND = 1_000_000L
}

class PlayController<P : Any, S : Any> private constructor(
    private val gameModule: GameModule<P, S>,
    private val level: GameLevel<P>,
    private val progressRepository: ProgressRepository,
    private val clock: MonotonicClock,
    private val mistakeLimitEnabled: Boolean,
    private val hintDispatcher: CoroutineDispatcher,
    initialState: S,
    restoredProgress: LevelProgress?,
    bankBestTimeMillis: Long?,
) {
    private data class TimerState(
        val elapsedMillis: Long,
        // Null while the timer is stopped: paused in background or frozen on a solved board.
        val resumedAtMillis: Long?,
    )

    private val mutationMutex = Mutex()
    @Volatile
    private var hintCommitInProgress = false
    private var history = History(initialState)
    private var stateVersion = 0L
    private var backgroundPaused = false
    private var hintsUsed = restoredProgress?.hintsUsed ?: 0
    private var mistakesMade = restoredProgress?.mistakesMade ?: 0
    private var extraMistakesGranted = restoredProgress?.extraMistakesGranted ?: 0
    private var pendingContinueTransactionId = restoredProgress?.pendingContinueTransactionId
    private var completed = restoredProgress?.completed ?: false
    private var bestTimeMillis = bankBestTimeMillis
    private var solvedEventSent = completed
    @Volatile
    private var timerState = TimerState(
        elapsedMillis = restoredProgress?.elapsedTimeMillis ?: 0L,
        resumedAtMillis = if (isFrozen(initialState)) null else clock.nowMillis(),
    )

    private val mutableSnapshot = MutableStateFlow(createSnapshot())
    private val solvedEventChannel = Channel<LevelSolvedEvent>(Channel.BUFFERED)

    val snapshot: StateFlow<PlaySnapshot<S>> = mutableSnapshot.asStateFlow()
    val solvedEvents: Flow<LevelSolvedEvent> = solvedEventChannel.receiveAsFlow()

    val levelRef: LevelRef
        get() = level.ref

    val elapsedTimeMillis: Long
        get() = currentElapsedTimeMillis()

    fun refreshTimer() {
        mutableSnapshot.update { it.copy(elapsedTimeMillis = currentElapsedTimeMillis()) }
    }

    suspend fun nextHint(state: S = snapshot.value.state): HintStep? =
        withContext(hintDispatcher) {
            gameModule.nextHint(level, state)
        }

    fun currentBoardFingerprint(): String = boardFingerprintFor(snapshot.value.state)

    private fun boardFingerprintFor(state: S): String {
        val encodedState = gameModule.encodeState(state)
        return "${level.ref.gameId}:${level.ref.levelId}:${level.ref.levelNumber ?: 0}:${sha256Hex(encodedState)}"
    }

    /** Searches off-lock on [hintDispatcher] and charges only if the board did not change. */
    suspend fun requestHint(
        allowance: Allowance,
        beginCommit: () -> Boolean = { true },
    ): PlayHintResult<S> {
        if (hintCommitInProgress) return PlayHintResult.Stale
        val captured = mutationMutex.withLock {
            if (isFrozen(history.present) || hasPendingContinueTransaction()) {
                null
            } else {
                Triple(history.present, stateVersion, mutableSnapshot.value.mistakes.distinct())
            }
        } ?: return PlayHintResult.NoStep
        val (capturedState, capturedVersion, mistakes) = captured

        val hint = if (mistakes.isNotEmpty()) {
            HintUi.Mistake(mistakes)
        } else {
            val step = withContext(hintDispatcher) {
                gameModule.nextHint(level, capturedState)
            }
            coroutineContext.ensureActive()
            step?.let(HintUi::Step)
        }

        return mutationMutex.withLock {
            coroutineContext.ensureActive()
            if (
                isFrozen(history.present) ||
                hasPendingContinueTransaction() ||
                stateVersion != capturedVersion ||
                history.present != capturedState
            ) {
                return@withLock PlayHintResult.Stale
            }
            if (hint == null) {
                return@withLock PlayHintResult.NoStep
            }
            if (!beginCommit()) {
                return@withLock PlayHintResult.Stale
            }
            hintCommitInProgress = true
            try {
                val hintKey = stableStepHintKey(boardFingerprintFor(capturedState), hint)
                authorizeHint(
                    hintKey = hintKey,
                    allowance = allowance,
                    onAllowed = {
                        val nextHintsUsed = hintsUsed + 1
                        persistCurrentState(nextHintsUsed)
                        hintsUsed = nextHintsUsed
                        publishSnapshot()
                    },
                    available = { PlayHintResult.Available(hint, capturedState) },
                    notAllowed = PlayHintResult.NotAllowed,
                )
            } finally {
                hintCommitInProgress = false
            }
        }
    }

    suspend fun applyMove(move: Move): Boolean = applyGesture(listOf(move))

    suspend fun applyGesture(moves: List<Move>): Boolean {
        if (hintCommitInProgress) return false
        return mutationMutex.withLock {
            if (isFailed() || hasPendingContinueTransaction()) return@withLock false
            if (moves.isEmpty()) return@withLock false
            var nextState = history.present
            var newMistakes = 0
            for (move in moves) {
                val stateBeforeMove = nextState
                val movedState = gameModule.applyMove(stateBeforeMove, move)
                val stateChanged = !gameModule.encodeState(stateBeforeMove)
                    .contentEquals(gameModule.encodeState(movedState))
                val changedEntryIsWrong = move !is Move.SetNotes && stateChanged &&
                    move.cell in gameModule.findMistakes(level, movedState)
                if (changedEntryIsWrong) newMistakes += 1
                nextState = movedState
                if (mistakeLimitEnabled && MistakeLimit.hasFailed(
                        enabled = true,
                        mistakesMade = mistakesMade + newMistakes,
                        extraMistakesGranted = extraMistakesGranted,
                    )
                ) {
                    break
                }
            }
            saveHistory(history.record(nextState), hintsUsed, newMistakes)
        }
    }

    suspend fun applyHint(hint: HintStep): Boolean =
        applyVerifiedHint(hint, countUsage = true)

    /** Applies an already revealed hint; usage is recorded when the advice is first shown. */
    suspend fun applyRevealedHint(hint: HintStep): Boolean =
        applyVerifiedHint(hint, countUsage = false)

    /** Applies a previously revealed [hint] when the board is still at [expectedState]. */
    suspend fun applyRevealedHint(hint: HintStep, expectedState: S): Boolean {
        if (hintCommitInProgress) return false
        return mutationMutex.withLock {
            if (isFrozen(history.present) || hasPendingContinueTransaction()) return@withLock false
            if (history.present != expectedState) return@withLock false
            val nextState = gameModule.applyMoves(history.present, hint.moves)
            saveHistory(history.record(nextState), hintsUsed)
        }
    }

    private suspend fun applyVerifiedHint(hint: HintStep, countUsage: Boolean): Boolean {
        if (hintCommitInProgress) return false
        val captured = mutationMutex.withLock {
            if (isFrozen(history.present) || hasPendingContinueTransaction()) {
                null
            } else {
                history.present to stateVersion
            }
        } ?: return false
        val (capturedState, capturedVersion) = captured
        val verifiedHint = withContext(hintDispatcher) {
            gameModule.nextHint(level, capturedState)
        }
        coroutineContext.ensureActive()
        return mutationMutex.withLock {
            if (
                isFrozen(history.present) ||
                hasPendingContinueTransaction() ||
                stateVersion != capturedVersion ||
                history.present != capturedState ||
                verifiedHint != hint
            ) {
                return@withLock false
            }
            val nextState = gameModule.applyMoves(history.present, hint.moves)
            saveHistory(history.record(nextState), hintsUsed + if (countUsage) 1 else 0)
        }
    }

    /**
     * Counts a hint that is not a [HintStep], such as a mistake hint. The board does not change.
     */
    suspend fun recordHintUse(hintKey: String) = mutationMutex.withLock {
        if (isFailed() || hasPendingContinueTransaction()) return@withLock
        require(hintKey.isNotBlank()) { "Hint key must not be blank" }
        val nextHintsUsed = hintsUsed + 1
        persistCurrentState(nextHintsUsed)
        hintsUsed = nextHintsUsed
        publishSnapshot()
    }

    suspend fun undo(): Boolean {
        if (hintCommitInProgress) return false
        return mutationMutex.withLock {
            if (isFailed() || hasPendingContinueTransaction()) return@withLock false
            saveHistory(history.undo(), hintsUsed)
        }
    }

    suspend fun redo(): Boolean {
        if (hintCommitInProgress) return false
        return mutationMutex.withLock {
            if (isFailed() || hasPendingContinueTransaction()) return@withLock false
            saveHistory(history.redo(), hintsUsed)
        }
    }

    /** Adds exactly one mistake to the current attempt's limit and preserves its board. */
    suspend fun continueAfterFailure(transactionId: String): Boolean = mutationMutex.withLock {
        require(transactionId.isNotBlank()) { "Continue transaction ID must not be blank" }
        if (pendingContinueTransactionId == transactionId) return@withLock true
        if (pendingContinueTransactionId != null || !isFailed()) return@withLock false
        extraMistakesGranted += 1
        stateVersion += 1
        pendingContinueTransactionId = transactionId
        val now = clock.nowMillis()
        setTimerRunning(running = runningAt(now) != null, atMillis = now)
        persistCurrentState()
        publishSnapshot()
        true
    }

    /** Clears a durable Continue intent after its credit debit has committed. */
    suspend fun completeContinueTransaction(transactionId: String): Boolean = mutationMutex.withLock {
        if (pendingContinueTransactionId != transactionId) return@withLock false
        pendingContinueTransactionId = null
        persistCurrentState()
        publishSnapshot()
        true
    }

    /** Restores the failed attempt when a pending Continue cannot be authorized. */
    suspend fun rollbackContinueTransaction(transactionId: String): Boolean = mutationMutex.withLock {
        if (pendingContinueTransactionId != transactionId) return@withLock false
        pendingContinueTransactionId = null
        extraMistakesGranted = (extraMistakesGranted - 1).coerceAtLeast(0)
        stateVersion += 1
        val now = clock.nowMillis()
        setTimerRunning(running = runningAt(now) != null, atMillis = now)
        persistCurrentState()
        publishSnapshot()
        true
    }

    /**
     * Starts a new attempt at the level. Completion and best time are kept. A solve in the
     * new attempt sends a new solved event. A paused timer stays paused until resume.
     */
    suspend fun restart() {
        if (hintCommitInProgress) return
        mutationMutex.withLock {
            history = History(gameModule.newState(level))
            stateVersion += 1
            hintsUsed = 0
            mistakesMade = 0
            extraMistakesGranted = 0
            pendingContinueTransactionId = null
            val now = clock.nowMillis()
            timerState = TimerState(elapsedMillis = 0L, resumedAtMillis = runningAt(now))
            solvedEventSent = false
            persistCurrentState()
            publishSnapshot()
        }
    }

    suspend fun pauseForBackground() {
        val pauseRequestedAtMillis = clock.nowMillis()
        mutationMutex.withLock {
            backgroundPaused = true
            setTimerRunning(running = false, atMillis = pauseRequestedAtMillis)
            try {
                persistCurrentState()
            } finally {
                publishSnapshot()
            }
        }
    }

    suspend fun resumeFromBackground() = mutationMutex.withLock {
        backgroundPaused = false
        val now = clock.nowMillis()
        setTimerRunning(running = runningAt(now) != null, atMillis = now)
        publishSnapshot()
    }

    private suspend fun saveHistory(
        nextHistory: History<S>,
        nextHintsUsed: Int,
        newMistakes: Int = 0,
    ): Boolean {
        if (isFailed() || hasPendingContinueTransaction()) return false
        if (nextHistory === history) return false

        val now = clock.nowMillis()
        val nextState = nextHistory.present
        val nowSolved = gameModule.isSolved(level, nextState)
        val nextCompleted = completed || nowSolved
        val nextMistakesMade = mistakesMade + newMistakes
        val nextFailed = MistakeLimit.hasFailed(
            enabled = mistakeLimitEnabled,
            mistakesMade = nextMistakesMade,
            extraMistakesGranted = extraMistakesGranted,
        )
        val elapsed = elapsedAt(timerState, now)
        val nextBestTime = if (nowSolved) {
            bestTimeMillis?.let { minOf(it, elapsed) } ?: elapsed
        } else {
            bestTimeMillis
        }
        val save = LevelProgress(
            gameId = gameModule.id,
            levelId = level.ref.levelId,
            stateBytes = gameModule.encodeState(nextState),
            elapsedTimeMillis = elapsed,
            hintsUsed = nextHintsUsed,
            completed = nextCompleted,
            bestTimeMillis = nextBestTime,
            mistakesMade = nextMistakesMade,
            extraMistakesGranted = extraMistakesGranted,
            pendingContinueTransactionId = pendingContinueTransactionId,
            attemptNumber = level.ref.levelNumber ?: 0,
        )

        progressRepository.saveLevelProgress(save)
        history = nextHistory
        stateVersion += 1
        hintsUsed = nextHintsUsed
        mistakesMade = nextMistakesMade
        completed = nextCompleted
        bestTimeMillis = nextBestTime
        // A solved board stops the clock. Undo out of it restarts the clock unless the app is paused.
        setTimerRunning(running = !backgroundPaused && !nowSolved && !nextFailed, atMillis = now)
        publishSnapshot()

        if (nowSolved && !solvedEventSent) {
            solvedEventSent = true
            solvedEventChannel.send(
                LevelSolvedEvent(
                    levelRef = level.ref,
                    elapsedTimeMillis = elapsed,
                    hintsUsed = hintsUsed,
                    bestTimeMillis = requireNotNull(bestTimeMillis),
                    mistakesMade = mistakesMade,
                ),
            )
        }
        return true
    }

    private suspend fun persistCurrentState(nextHintsUsed: Int = hintsUsed) {
        val state = history.present
        progressRepository.saveLevelProgress(
            LevelProgress(
                gameId = gameModule.id,
                levelId = level.ref.levelId,
                stateBytes = gameModule.encodeState(state),
                elapsedTimeMillis = currentElapsedTimeMillis(),
                hintsUsed = nextHintsUsed,
                completed = completed,
                bestTimeMillis = bestTimeMillis,
                mistakesMade = mistakesMade,
                extraMistakesGranted = extraMistakesGranted,
                pendingContinueTransactionId = pendingContinueTransactionId,
                attemptNumber = level.ref.levelNumber ?: 0,
            ),
        )
    }

    /** Returns the start of a running timer at [atMillis], or null when the timer must stay stopped. */
    private fun runningAt(atMillis: Long): Long? =
        atMillis.takeUnless { backgroundPaused || isFrozen(history.present) }

    private fun isFrozen(state: S): Boolean = gameModule.isSolved(level, state) || isFailed()

    private fun isFailed(): Boolean = MistakeLimit.hasFailed(
        enabled = mistakeLimitEnabled,
        mistakesMade = mistakesMade,
        extraMistakesGranted = extraMistakesGranted,
    )

    private fun hasPendingContinueTransaction(): Boolean = pendingContinueTransactionId != null

    private fun setTimerRunning(running: Boolean, atMillis: Long) {
        val elapsed = elapsedAt(timerState, atMillis)
        timerState = TimerState(elapsedMillis = elapsed, resumedAtMillis = if (running) atMillis else null)
    }

    private fun elapsedAt(timer: TimerState, atMillis: Long): Long {
        val resumedAt = timer.resumedAtMillis ?: return timer.elapsedMillis
        return timer.elapsedMillis + (atMillis - resumedAt).coerceAtLeast(0L)
    }

    private fun currentElapsedTimeMillis(): Long = elapsedAt(timerState, clock.nowMillis())

    private fun createSnapshot(): PlaySnapshot<S> {
        val state = history.present
        return PlaySnapshot(
            state = state,
            canUndo = history.canUndo,
            canRedo = history.canRedo,
            elapsedTimeMillis = currentElapsedTimeMillis(),
            hintsUsed = hintsUsed,
            mistakes = gameModule.findMistakes(level, state),
            mistakesMade = mistakesMade,
            mistakesAllowed = MistakeLimit.mistakesAllowed(extraMistakesGranted),
            mistakeLimitEnabled = mistakeLimitEnabled,
            failed = isFailed(),
            pendingContinueTransactionId = pendingContinueTransactionId,
            solved = gameModule.isSolved(level, state),
            completed = completed,
            bestTimeMillis = bestTimeMillis,
        )
    }

    private fun publishSnapshot() {
        mutableSnapshot.value = createSnapshot()
    }

    companion object {
        suspend fun <P : Any, S : Any> open(
            gameModule: GameModule<P, S>,
            level: GameLevel<P>,
            progressRepository: ProgressRepository,
            clock: MonotonicClock = SystemMonotonicClock,
            mistakeLimitEnabled: Boolean = false,
            hintDispatcher: CoroutineDispatcher = Dispatchers.Default,
        ): PlayController<P, S> {
            require(level.ref.gameId == gameModule.id) { "Level belongs to another game" }
            val attemptNumber = level.ref.levelNumber ?: 0L
            val savedAttempt = progressRepository.getAttemptProgress(gameModule.id, level.ref.levelId, attemptNumber)
            val canRestoreLegacy = attemptNumber == 0L ||
                attemptNumber == level.ref.bankIndex?.plus(1L)
            val savedProgress = savedAttempt ?: if (canRestoreLegacy) {
                progressRepository.getAttemptProgress(gameModule.id, level.ref.levelId, 0L)
            } else {
                null
            }
            val bankBestTimeMillis = progressRepository.getBestTimeMillis(gameModule.id, level.ref.levelId)
            val restoredState = savedProgress?.let { restoreStateOrNull(gameModule, level, it.stateBytes) }
            // A save that cannot be used starts a fresh attempt. Completion and best time are kept.
            val restoredProgress = when {
                savedProgress == null || restoredState != null -> savedProgress
                else -> savedProgress.copy(
                    elapsedTimeMillis = 0L,
                    hintsUsed = 0,
                    mistakesMade = 0,
                    extraMistakesGranted = 0,
                    pendingContinueTransactionId = null,
                )
            }
            return PlayController(
                gameModule = gameModule,
                level = level,
                progressRepository = progressRepository,
                clock = clock,
                mistakeLimitEnabled = mistakeLimitEnabled,
                hintDispatcher = hintDispatcher,
                initialState = restoredState ?: gameModule.newState(level),
                restoredProgress = restoredProgress,
                bankBestTimeMillis = bankBestTimeMillis,
            )
        }

        /**
         * Returns the saved state, or null when the save is corrupt, from another version,
         * or holds a different puzzle than [level]. A bad save must not block play (plan rule 7).
         */
        private fun <P : Any, S : Any> restoreStateOrNull(
            gameModule: GameModule<P, S>,
            level: GameLevel<P>,
            stateBytes: ByteArray,
        ): S? = try {
            gameModule.decodeState(stateBytes).takeIf { state -> gameModule.stateMatchesLevel(level, state) }
        } catch (exception: Exception) {
            null
        }
    }
}
