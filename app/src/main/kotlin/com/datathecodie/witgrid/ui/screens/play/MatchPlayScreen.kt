package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.repeatOnLifecycle
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.play.Allowance
import com.datathecodie.witgrid.play.MatchController
import com.datathecodie.witgrid.play.MatchHint
import com.datathecodie.witgrid.ui.board.BoardViewportMode
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun <P : Any, S : Any, A : Any> MatchPlayScreenRoute(
    levelRef: LevelRef,
    module: MatchGameModule<P, S, A>,
    progressRepository: ProgressRepository,
    persistence: PlayPersistenceScope,
    allowance: Allowance,
    hintCredits: String,
    restartRequestId: Long?,
    onRestartRequestConsumed: (Long) -> Unit,
    continueRequestId: String?,
    onContinueRequestConsumed: (String) -> Unit,
    onConsumeContinueTransaction: suspend (String) -> Boolean,
    onRegisterBackAction: ((suspend () -> Unit) -> Unit),
    onCompleted: (recordCompletion: Boolean) -> Unit,
    onLost: () -> Unit,
    onBack: () -> Unit,
) {
    var controller by remember(levelRef, module) { mutableStateOf<MatchController<P, S, A>?>(null) }
    var loadFailed by remember(levelRef) { mutableStateOf(false) }
    val consumeContinue by rememberUpdatedState(onConsumeContinueTransaction)
    LaunchedEffect(levelRef, module, progressRepository) {
        try {
            val opened = withContext(Dispatchers.IO) {
                MatchController.open(module, levelRef, progressRepository).also {
                    it.continueAfterFailure(continueRequestId, consumeContinue)
                    if (restartRequestId != null) it.restart()
                }
            }
            restartRequestId?.let(onRestartRequestConsumed)
            continueRequestId?.let(onContinueRequestConsumed)
            persistence.registerController(opened::pause)
            controller = opened
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            loadFailed = true
        }
    }

    val opened = controller
    if (opened == null) {
        PlayLoadingScreen(loadFailed, onBack)
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnCompleted by rememberUpdatedState(onCompleted)
    val latestOnLost by rememberUpdatedState(onLost)
    val latestOnBack by rememberUpdatedState(onBack)
    val snapshot by opened.snapshot.collectAsState()
    LaunchedEffect(opened, snapshot.revision, snapshot.lastComputerAction) {
        if (snapshot.lastComputerAction != null && !module.keepsComputerMoveMark) {
            delay(COMPUTER_MOVE_HIGHLIGHT_MILLIS)
            opened.clearComputerMove(snapshot.revision)
        }
    }
    var saveFailed by remember(opened) { mutableStateOf(false) }
    var computerTurnFailed by remember(opened) { mutableStateOf(false) }
    var retry by remember(opened) { mutableStateOf(0) }

    LaunchedEffect(opened, lifecycleOwner, retry) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                opened.resume()
                computerTurnFailed = false
                coroutineScope {
                    launch {
                        while (isActive) {
                            delay(TIMER_REFRESH_MILLIS)
                            opened.refreshTimer()
                        }
                    }
                    opened.snapshot.map { it.revision }.distinctUntilChanged().collect { revision ->
                        opened.playComputerAction(revision)
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                computerTurnFailed = true
            } finally {
                withContext(NonCancellable) {
                    try {
                        opened.pause()
                    } catch (_: Exception) {
                        saveFailed = true
                    }
                }
            }
        }
    }

    LaunchedEffect(opened, snapshot.outcome) {
        when (snapshot.outcome) {
            MatchOutcome.WIN, MatchOutcome.DRAW -> latestOnCompleted(snapshot.justCompleted)
            MatchOutcome.LOSS -> latestOnLost()
            MatchOutcome.ONGOING -> Unit
        }
    }

    fun perform(action: suspend () -> Unit) {
        persistence.scope.launch {
            try {
                action()
                saveFailed = false
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                saveFailed = true
            }
        }
    }
    val leave: suspend () -> Unit = {
        try {
            opened.pause()
            latestOnBack()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            saveFailed = true
        }
    }
    DisposableEffect(opened) {
        onRegisterBackAction(leave)
        onDispose { onRegisterBackAction { latestOnBack() } }
    }

    val state = snapshot.state
    val revision = snapshot.revision
    var hint by remember(opened, revision) { mutableStateOf<MatchHint<A>?>(null) }
    var hintPending by remember(opened, revision) { mutableStateOf(false) }
    val hintedAction = (hint as? MatchHint.Available<A>)?.action
    val canPlay = snapshot.humanTurn && snapshot.outcome == MatchOutcome.ONGOING
    var enlarged by remember(opened) { mutableStateOf(false) }
    val playAction: (A) -> Unit = { action ->
        hint = null
        perform { opened.playHumanAction(action, revision) }
    }
    PlayScreenLayout(
        levelRef = levelRef,
        elapsedTimeMillis = snapshot.elapsedTimeMillis,
        canUndo = false,
        canRedo = false,
        saveFailed = saveFailed || computerTurnFailed,
        introCoachLine = levelRef.introCoachLineResourceId?.let { stringResource(it) },
        statusMessage = when (hint) {
            MatchHint.Unavailable -> stringResource(R.string.hint_unavailable)
            MatchHint.NotAllowed -> stringResource(R.string.hint_allowance_unavailable)
            else -> null
        },
        // Hint ignores taps on the computer's turn; dimming it there made the toolbar blink on every move.
        hintOperationPending = hintPending,
        hintCredits = hintCredits,
        enlargedBoardMode = enlarged,
        onToggleEnlargedBoard = { enlarged = !enlarged },
        board = {
            CompositionLocalProvider(LocalBoardViewportMode provides BoardViewportMode(enlarged, embedded = true)) {
                module.BoardWithHighlight(state, canPlay, hintedAction, snapshot.lastComputerAction, playAction)
            }
        },
        gameControls = {
            // The layout slot is a Box; without this Column the status lines were drawn on top of each other.
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (computerTurnFailed) {
                    TextButton(onClick = { computerTurnFailed = false; retry++ }) {
                        Text(stringResource(R.string.match_retry))
                    }
                }
                if (snapshot.outcome == MatchOutcome.ONGOING) {
                    val turnLabel = stringResource(matchTurnStatusResource(snapshot.humanTurn))
                    val thinkingLabel = stringResource(R.string.match_computer_thinking)
                    val statusLabel = if (!snapshot.humanTurn && !computerTurnFailed) thinkingLabel else turnLabel
                    val movedLabel = snapshot.lastComputerAction?.let { action ->
                        stringResource(R.string.match_computer_moved, module.HintDescription(state, action))
                    }
                    if (module.keepsComputerMoveMark) {
                        // The board mark shows the move; the words are kept for screen readers only.
                        val spokenStatus = listOfNotNull(movedLabel, statusLabel).joinToString(". ")
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            modifier = Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = spokenStatus
                            },
                        )
                        module.TurnDetails(state)
                    } else {
                        Text(
                            text = statusLabel,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        module.TurnDetails(state)
                        movedLabel?.let {
                            Text(text = it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                }
            }
        },
        onUndo = {},
        onRedo = {},
        onRequestHint = {
            if (canPlay && !hintPending) {
                hintPending = true
                perform {
                    try {
                        hint = opened.requestHint(revision, allowance)
                    } finally {
                        hintPending = false
                    }
                }
            }
        },
        onBack = { persistence.scope.launch { leave() } },
        onRestart = { hint = null; perform { opened.restart() } },
        onSkipIntro = null,
        matchModule = module,
    )
    if (hintedAction != null) {
        val description = module.HintDescription(state, hintedAction)
        AlertDialog(
            onDismissRequest = { hint = null },
            title = { Text(stringResource(R.string.hint_action_title)) },
            text = { Text(description) },
            confirmButton = {
                Button(onClick = { playAction(hintedAction) }) { Text(stringResource(R.string.button_apply_hint)) }
            },
            dismissButton = {
                TextButton(onClick = { hint = null }) { Text(stringResource(R.string.button_dismiss_hint)) }
            },
        )
    }
}

internal fun matchTurnStatusResource(humanTurn: Boolean): Int =
    if (humanTurn) R.string.match_your_turn else R.string.match_computers_turn

private const val COMPUTER_MOVE_HIGHLIGHT_MILLIS = 1_000L
