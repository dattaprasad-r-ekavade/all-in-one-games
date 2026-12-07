package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.repeatOnLifecycle
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.audio.MoveCues
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.play.Allowance
import com.datathecodie.witgrid.play.MatchController
import com.datathecodie.witgrid.play.MatchHint
import com.datathecodie.witgrid.ui.board.BoardViewportMode
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.components.WholeWordText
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
    val gameAudio = (LocalContext.current.applicationContext as? WitgridApp)?.gameAudio
    var controller by remember(levelRef, module) { mutableStateOf<MatchController<P, S, A>?>(null) }
    var loadFailed by remember(levelRef) { mutableStateOf(false) }
    val consumeContinue by rememberUpdatedState(onConsumeContinueTransaction)
    LaunchedEffect(levelRef, module, progressRepository) {
        try {
            val opened = withContext(Dispatchers.IO) {
                MatchController.open(module, levelRef, progressRepository, saveGate = persistence.matchSaveGate).also {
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
            MatchOutcome.WIN, MatchOutcome.DRAW -> latestOnCompleted(snapshot.completionEligible)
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
        perform {
            if (opened.playHumanAction(action, revision)) gameAudio?.playCue(MoveCues.forGame(levelRef.gameId))
        }
    }
    PlayScreenLayout(
        levelRef = levelRef,
        elapsedTimeMillis = snapshot.elapsedTimeMillis,
        canUndo = false,
        canRedo = false,
        saveFailed = saveFailed || computerTurnFailed,
        firstLevelTip = null,
        statusMessage = null,
        transientMessage = when (hint) {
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
                    val movedLabel = snapshot.lastComputerAction?.let { action ->
                        stringResource(R.string.match_computer_moved, module.HintDescription(state, action))
                    }
                    module.TurnDetails(state)
                    movedLabel?.let {
                        if (module.keepsComputerMoveMark) {
                            // The board mark shows the move; the words stay for screen readers only.
                            Box(Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = it
                            })
                        } else {
                            Text(text = it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                }
            }
        },
        matchHeaderContent = {
            if (snapshot.outcome == MatchOutcome.ONGOING) {
                val colors = com.datathecodie.witgrid.ui.theme.WitgridTheme.colors
                MatchScorePill(
                    humanTurn = snapshot.humanTurn,
                    scores = module.scores(state),
                    humanColor = module.humanSideColor(colors),
                    computerColor = module.computerSideColor(colors),
                )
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
        onHowToPlayVisibilityChanged = { visible ->
            persistence.scope.launch { if (visible) opened.pause() else opened.resume() }
        },
        onRestart = { hint = null; perform { opened.restart() } },
        matchModule = module,
    )
    if (hintedAction != null) {
        val description = module.HintDescription(state, hintedAction)
        AlertDialog(
            onDismissRequest = { hint = null },
            title = { Text(stringResource(R.string.hint_action_title)) },
            text = { Text(description, Modifier.verticalScroll(rememberScrollState())) },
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

internal fun matchScorePillContentDescription(
    humanTurn: Boolean,
    yourTurnLabel: String,
    computersTurnLabel: String,
): String = if (humanTurn) yourTurnLabel else computersTurnLabel

internal fun matchScorePillSideLabel(name: String, score: Int?): String =
    if (score == null) name else "$name $score"

@Composable
private fun MatchScorePill(
    humanTurn: Boolean,
    scores: Pair<Int, Int>?,
    humanColor: Color,
    computerColor: Color,
) {
    val yourTurnLabel = stringResource(R.string.match_your_turn)
    val computersTurnLabel = stringResource(R.string.match_computers_turn)
    val yourLabel = stringResource(R.string.match_pill_you)
    val computerLabel = stringResource(R.string.match_pill_computer)
    val vsLabel = stringResource(R.string.match_pill_vs)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = matchScorePillContentDescription(
                    humanTurn,
                    yourTurnLabel,
                    computersTurnLabel,
                )
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MatchScoreSide(
            Modifier.weight(1f),
            matchScorePillSideLabel(yourLabel, scores?.first),
            humanColor,
            humanTurn,
            Alignment.Start,
        )
        Text(vsLabel, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelMedium)
        MatchScoreSide(
            Modifier.weight(1f),
            matchScorePillSideLabel(computerLabel, scores?.second),
            computerColor,
            !humanTurn,
            Alignment.End,
        )
    }
}

@Composable
private fun MatchScoreSide(
    modifier: Modifier,
    label: String,
    color: Color,
    active: Boolean,
    alignment: Alignment.Horizontal,
) {
    // Each side keeps its place; only the underline moves with the turn.
    Column(modifier, horizontalAlignment = alignment) {
        WholeWordText(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            textAlign = if (alignment == Alignment.End) TextAlign.End else TextAlign.Start,
        )
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (active) color else Color.Transparent))
    }
}

private const val COMPUTER_MOVE_HIGHLIGHT_MILLIS = 1_000L
