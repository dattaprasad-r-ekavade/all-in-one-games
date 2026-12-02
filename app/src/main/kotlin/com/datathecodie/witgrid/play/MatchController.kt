package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class MatchSnapshot<S : Any, A : Any>(
    val state: S,
    val revision: Long,
    val outcome: MatchOutcome,
    val humanTurn: Boolean,
    val elapsedTimeMillis: Long,
    val completionEligible: Boolean,
    val lastComputerAction: A?,
)

internal sealed interface MatchHint<out A : Any> {
    data class Available<A : Any>(val action: A) : MatchHint<A>
    data object Unavailable : MatchHint<Nothing>
    data object NotAllowed : MatchHint<Nothing>
}

internal class MatchController<P : Any, S : Any, A : Any> private constructor(
    private val module: MatchGameModule<P, S, A>,
    private val ref: LevelRef,
    private val match: P,
    private val repository: ProgressRepository,
    private val clock: MonotonicClock,
    private val computerThinkingPauseMillis: Long,
    private val saveGate: Mutex,
    private var position: MatchPosition<S>,
    private var elapsed: Long,
    private var hints: Int,
    private var pendingContinue: String?,
) {
    private val engine = module.engine
    private val mutex = Mutex()
    private var runningSince: Long? = null
    private var lastComputerAction: A? = null
    private var revision = 0L
    private val mutableSnapshot = MutableStateFlow<MatchSnapshot<S, A>>(snapshotAt(clock.nowMillis()))
    val snapshot = mutableSnapshot.asStateFlow()

    suspend fun playHumanAction(action: A, expectedRevision: Long): Boolean = mutex.withLock {
        val state = position.state
        if (revision != expectedRevision || engine.outcome(state) != MatchOutcome.ONGOING ||
            engine.sideToMove(state)?.isHuman != true
        ) return@withLock false
        val legal = engine.legalActions(state)
        if (action !in legal) return@withLock false
        applyAction(action, turnStart = continueCheckpoint(state, position.turnStart, legal.size))
        true
    }

    suspend fun playComputerAction(expectedRevision: Long): Boolean {
        val state = mutex.withLock {
            val current = position.state
            if (!isComputerTurn(current, expectedRevision)) return false
            current
        }
        // Pause outside the lock, so the timer, pause and save are not held up while the computer "thinks".
        if (computerThinkingPauseMillis > 0L) delay(computerThinkingPauseMillis)
        return mutex.withLock {
            if (position.state !== state || !isComputerTurn(state, expectedRevision)) return@withLock false
            val action = withContext(Dispatchers.Default) { engine.computerAction(state, ref.pack) }
            check(action != null && action in engine.legalActions(state)) { "Computer must select a legal action" }
            applyAction(action, turnStart = position.turnStart, computerMove = true)
            true
        }
    }

    private fun isComputerTurn(state: S, expectedRevision: Long): Boolean =
        revision == expectedRevision && engine.outcome(state) == MatchOutcome.ONGOING &&
            engine.sideToMove(state)?.isHuman == false

    suspend fun requestHint(expectedRevision: Long, allowance: Allowance): MatchHint<A> = mutex.withLock {
        val state = position.state
        if (revision != expectedRevision || engine.outcome(state) != MatchOutcome.ONGOING ||
            engine.sideToMove(state)?.isHuman != true
        ) return@withLock MatchHint.Unavailable

        val action = withContext(Dispatchers.Default) { engine.hintAction(state) }
        if (action == null || action !in engine.legalActions(state)) return@withLock MatchHint.Unavailable
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(engine.encodeState(state))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        when (allowance.allowHint("${ref.gameId}:${ref.levelId}:$fingerprint")) {
            HintAllowanceDecision.Denied -> MatchHint.NotAllowed
            HintAllowanceDecision.AlreadyCharged -> MatchHint.Available(action)
            HintAllowanceDecision.Allowed -> {
                val nextHints = Math.addExact(hints, 1)
                persist(position, elapsedAt(clock.nowMillis()), nextHints, pendingContinue)
                hints = nextHints
                MatchHint.Available(action)
            }
        }
    }

    /** Persist the request on the lost position before charging. Its ID can be retried after a crash. */
    suspend fun continueAfterFailure(
        requestId: String?,
        consume: suspend (String) -> Boolean,
    ): Boolean = mutex.withLock {
        val transactionId = pendingContinue ?: requestId ?: return@withLock false
        if (engine.outcome(position.state) != MatchOutcome.LOSS) return@withLock false
        if (pendingContinue == null) {
            require(transactionId.isNotBlank()) { "Continue transaction ID must not be blank" }
            persist(position, elapsed, hints, transactionId)
            pendingContinue = transactionId
        }
        val granted = consume(transactionId)
        val next = if (granted) {
            position.copy(state = requireNotNull(position.turnStart), turnStart = null)
        } else {
            position
        }
        persist(next, elapsed, hints, pending = null)
        pendingContinue = null
        position = next
        if (granted) revision++
        publish(clock.nowMillis())
        granted
    }

    suspend fun restart() = mutex.withLock {
        if (engine.outcome(position.state).isCompletedMatch) return@withLock
        val next = MatchPosition(engine.initialState(match), losses = position.losses)
        persist(next, 0L, 0, pending = null)
        position = next
        elapsed = 0L
        hints = 0
        pendingContinue = null
        lastComputerAction = null
        revision++
        val now = clock.nowMillis()
        runningSince = now.takeIf { runningSince != null }
        publish(now)
    }

    suspend fun pause() = mutex.withLock {
        if (runningSince == null) return@withLock
        val now = clock.nowMillis()
        val pausedElapsed = elapsedAt(now)
        persist(position, pausedElapsed, hints, pendingContinue)
        elapsed = pausedElapsed
        runningSince = null
        publish(now)
    }

    suspend fun resume() = mutex.withLock {
        if (runningSince != null || engine.outcome(position.state) != MatchOutcome.ONGOING) return@withLock
        runningSince = clock.nowMillis()
        publish(requireNotNull(runningSince))
    }

    suspend fun refreshTimer() = mutex.withLock { publish(clock.nowMillis()) }

    suspend fun clearComputerMove(expectedRevision: Long) = mutex.withLock {
        if (revision == expectedRevision && lastComputerAction != null) {
            lastComputerAction = null
            publish(clock.nowMillis())
        }
    }

    private suspend fun applyAction(action: A, turnStart: S?, computerMove: Boolean = false) {
        val state = engine.applyAction(position.state, action)
        val outcome = engine.outcome(state)
        val losses = if (outcome == MatchOutcome.LOSS) {
            checkNotNull(turnStart) { "A match cannot be lost before a human decision" }
            Math.addExact(position.losses, 1)
        } else {
            position.losses
        }
        val next = MatchPosition(state, turnStart, losses, completionEligible = outcome.isCompletedMatch)
        val now = clock.nowMillis()
        val nextElapsed = elapsedAt(now)
        saveGate.withLock {
            // A lifecycle cancellation must not leave the controller behind its committed save.
            withContext(NonCancellable) {
                persist(next, nextElapsed, hints, pending = null)
                position = next
                elapsed = nextElapsed
                runningSince = now.takeIf { runningSince != null && outcome == MatchOutcome.ONGOING }
                lastComputerAction = action.takeIf { computerMove }
                revision++
                publish(now)
            }
        }
    }

    private suspend fun persist(next: MatchPosition<S>, time: Long, hints: Int, pending: String?) {
        val outcome = engine.outcome(next.state)
        repository.saveLevelProgress(
            LevelProgress(
                gameId = ref.gameId,
                levelId = ref.levelId,
                stateBytes = MatchProgressCodec.encode(engine, next),
                elapsedTimeMillis = time,
                hintsUsed = hints,
                completed = outcome.isCompletedMatch,
                bestTimeMillis = time.takeIf { outcome == MatchOutcome.WIN },
                pendingContinueTransactionId = pending,
                attemptNumber = requireNotNull(ref.levelNumber),
            ),
        )
    }

    private fun elapsedAt(now: Long): Long =
        elapsed + (runningSince?.let { (now - it).coerceAtLeast(0L) } ?: 0L)

    private fun snapshotAt(now: Long): MatchSnapshot<S, A> = MatchSnapshot(
        state = position.state,
        revision = revision,
        outcome = engine.outcome(position.state),
        humanTurn = engine.sideToMove(position.state)?.isHuman == true,
        elapsedTimeMillis = elapsedAt(now),
        completionEligible = position.completionEligible,
        lastComputerAction = lastComputerAction,
    )

    private fun publish(now: Long) {
        mutableSnapshot.value = snapshotAt(now)
    }

    companion object {
        suspend fun <P : Any, S : Any, A : Any> open(
            module: MatchGameModule<P, S, A>,
            ref: LevelRef,
            repository: ProgressRepository,
            clock: MonotonicClock = SystemMonotonicClock,
            computerThinkingPauseMillis: Long = COMPUTER_THINKING_PAUSE_MILLIS,
            saveGate: Mutex = Mutex(),
        ): MatchController<P, S, A> = saveGate.withLock {
            val match = module.matchFor(ref)
            val saved = repository.getAttemptProgress(ref.gameId, ref.levelId, requireNotNull(ref.levelNumber))
            val restored = saved?.let { module.restoreMatch(ref, it, match) }
            val progress = saved.takeIf { restored != null }
            MatchController(
                module, ref, match, repository, clock, computerThinkingPauseMillis, saveGate,
                position = restored ?: MatchPosition(module.engine.initialState(match)),
                elapsed = progress?.elapsedTimeMillis ?: 0L,
                hints = progress?.hintsUsed ?: 0,
                pendingContinue = progress?.pendingContinueTransactionId,
            )
        }
    }
}

internal const val COMPUTER_THINKING_PAUSE_MILLIS = 700L

private val MatchOutcome.isCompletedMatch: Boolean
    get() = this == MatchOutcome.WIN || this == MatchOutcome.DRAW
