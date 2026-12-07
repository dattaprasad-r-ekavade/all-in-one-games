package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.analytics.AnalyticsEvent
import com.datathecodie.witgrid.audio.MoveCues
import com.datathecodie.witgrid.audio.SoundCue
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.arrows.ArrowsAction
import com.datathecodie.witgrid.engine.arrows.ArrowsState
import com.datathecodie.witgrid.engine.coloursort.ColourSortAction
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.futoshiki.FutoshikiState
import com.datathecodie.witgrid.engine.killersudoku.KillerSudokuState
import com.datathecodie.witgrid.engine.klondike.CardMove
import com.datathecodie.witgrid.engine.klondike.KlondikeState
import com.datathecodie.witgrid.engine.klondike.Rank
import com.datathecodie.witgrid.engine.klondike.Suit
import com.datathecodie.witgrid.engine.minisudoku.MiniSudokuState
import com.datathecodie.witgrid.engine.mosaic.MosaicState
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.engine.nonogram.NonogramState
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersState
import com.datathecodie.witgrid.engine.sudoku.SudokuState
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameModule
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.PlayGameModule
import com.datathecodie.witgrid.hints.AndroidHintTextResources
import com.datathecodie.witgrid.hints.HintTextResolver
import com.datathecodie.witgrid.games.arrows.ArrowsBoard
import com.datathecodie.witgrid.games.futoshiki.FutoshikiBoard
import com.datathecodie.witgrid.games.gameNameResourceId
import com.datathecodie.witgrid.games.killersudoku.KillerSudokuBoard
import com.datathecodie.witgrid.games.minisudoku.MiniSudokuBoard
import com.datathecodie.witgrid.games.mosaic.MosaicBoard
import com.datathecodie.witgrid.games.minesweeper.MinesweeperBoard
import com.datathecodie.witgrid.games.nonogram.NonogramBoard
import com.datathecodie.witgrid.games.skyscrapers.SkyscrapersBoard
import com.datathecodie.witgrid.games.sudoku.SudokuBoard
import com.datathecodie.witgrid.play.Allowance
import com.datathecodie.witgrid.play.HintDialogState
import com.datathecodie.witgrid.play.HintSession
import com.datathecodie.witgrid.play.HintSessionResult
import com.datathecodie.witgrid.play.HintUi
import com.datathecodie.witgrid.play.LevelSolvedEvent
import com.datathecodie.witgrid.play.PlayActionController
import com.datathecodie.witgrid.play.PlayActionHintResult
import com.datathecodie.witgrid.play.PlayController
import com.datathecodie.witgrid.play.PlayHintResult
import com.datathecodie.witgrid.ui.board.BoardViewportMode
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Composable
internal fun <P : Any, S : Any> PlayScreenRoute(
    levelRef: LevelRef,
    gameModule: GameModule<P, S>,
    bankSource: BankSource,
    progressRepository: ProgressRepository,
    persistence: PlayPersistenceScope,
    allowance: Allowance,
    restartRequestId: Long?,
    onRestartRequestConsumed: (Long) -> Unit,
    onSolved: (LevelSolvedEvent) -> Unit,
    onBack: () -> Unit,
    onRegisterBackAction: ((suspend () -> Unit) -> Unit) = {},
    mistakeLimitEnabled: Boolean = false,
    continueRequestId: String? = null,
    onContinueRequestConsumed: (String) -> Unit = {},
    onConsumeContinueTransaction: suspend (String) -> Boolean = { false },
    onFailed: () -> Unit = {},
    hintCredits: String? = null,
    hintDispatcher: CoroutineDispatcher = Dispatchers.Default,
    autoShowHowToPlay: Boolean = true,
) {
    val firstLevelTip = firstLevelTipResource(levelRef)?.let { stringResource(it) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = LocalContext.current.applicationContext as? WitgridApp
    val gameAudio = app?.gameAudio
    val controllerState = remember(levelRef) { mutableStateOf<PlayController<P, S>?>(null) }
    var loadFailed by remember(levelRef) { mutableStateOf(false) }
    var saveFailed by remember(levelRef) { mutableStateOf(false) }
    val latestOnSolved by rememberUpdatedState(onSolved)
    val latestOnFailed by rememberUpdatedState(onFailed)
    val latestConsumeContinueTransaction by rememberUpdatedState(onConsumeContinueTransaction)
    val scope = persistence.scope
    val interactionMutex = remember(levelRef) { Mutex() }

    LaunchedEffect(levelRef, gameModule, bankSource, progressRepository, restartRequestId, continueRequestId) {
        try {
            val existingController = controllerState.value
            if (existingController != null) {
                when {
                    restartRequestId != null -> {
                        existingController.restart()
                        existingController.resumeFromBackground()
                        onRestartRequestConsumed(restartRequestId)
                    }

                    continueRequestId != null -> {
                        check(existingController.continueAfterFailure(continueRequestId)) {
                            "Level is no longer waiting for Continue"
                        }
                        finalizePendingContinue(existingController, latestConsumeContinueTransaction)
                        existingController.resumeFromBackground()
                        onContinueRequestConsumed(continueRequestId)
                    }

                    else -> finalizePendingContinue(existingController, latestConsumeContinueTransaction)
                }
                return@LaunchedEffect
            }

            loadFailed = false
            val controller = withContext(Dispatchers.IO) {
                val level = gameModule.loadLevel(levelRef, bankSource)
                PlayController.open(
                    gameModule = gameModule,
                    level = level,
                    progressRepository = progressRepository,
                    mistakeLimitEnabled = mistakeLimitEnabled,
                    hintDispatcher = hintDispatcher,
                ).also { openedController ->
                    when {
                        restartRequestId != null || openedController.snapshot.value.solved -> openedController.restart()
                        continueRequestId != null -> check(openedController.continueAfterFailure(continueRequestId)) {
                            "Level is no longer waiting for Continue"
                        }
                    }
                    finalizePendingContinue(openedController, latestConsumeContinueTransaction)
                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        openedController.pauseForBackground()
                    }
                }
            }
            if (restartRequestId != null) onRestartRequestConsumed(restartRequestId)
            if (continueRequestId != null) onContinueRequestConsumed(continueRequestId)
            persistence.registerController(controller::pauseForBackground)
            controllerState.value = controller
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            loadFailed = true
        }
    }

    val controller = controllerState.value
    LaunchedEffect(controller) {
        if (controller != null) {
            app?.analytics?.log(
                AnalyticsEvent.LevelStart(
                    game = levelRef.gameId,
                    pack = levelRef.pack.name.lowercase(),
                    levelId = levelRef.levelId,
                    timeSec = 0,
                    hintsUsed = controller.snapshot.value.hintsUsed,
                    mistakes = controller.snapshot.value.mistakesMade,
                ),
            )
            controller.solvedEvents.collect { latestOnSolved(it) }
        }
    }
    LaunchedEffect(controller) {
        if (controller != null) {
            var previousFailed = controller.snapshot.value.failed
            controller.snapshot.collect { state ->
                if (state.failed && !previousFailed) {
                    app?.analytics?.log(
                        AnalyticsEvent.LevelFail(
                            game = levelRef.gameId,
                            pack = levelRef.pack.name.lowercase(),
                            levelId = levelRef.levelId,
                            timeSec = state.elapsedTimeMillis / 1000,
                            hintsUsed = state.hintsUsed,
                            mistakes = state.mistakesMade,
                        ),
                    )
                }
                previousFailed = state.failed
            }
        }
    }
    LaunchedEffect(controller) {
        if (controller != null) {
            while (isActive) {
                delay(TIMER_REFRESH_MILLIS)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    controller.refreshTimer()
                }
            }
        }
    }

    fun perform(action: suspend () -> Unit) {
        scope.launch {
            try {
                interactionMutex.withLock { action() }
                saveFailed = false
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                saveFailed = true
            }
        }
    }

    if (controller == null) {
        PlayLoadingScreen(loadFailed, onBack)
    } else {
        val snapshot by controller.snapshot.collectAsState()
        val hintScope = rememberCoroutineScope()
        val latestAllowance by rememberUpdatedState(allowance)
        val hintSession = remember(controller, hintScope, scope, interactionMutex) {
            HintSession<HintUi, S>(
                searchScope = hintScope,
                persistenceScope = scope,
                interactionMutex = interactionMutex,
                onSaveError = { saveFailed = true },
                onSaveSuccess = { saveFailed = false },
                search = { beginCommit ->
                    when (val result = controller.requestHint(latestAllowance, beginCommit)) {
                        is PlayHintResult.Available -> HintSessionResult.Available(
                            hint = result.hint,
                            state = result.state,
                            highlightedCells = result.hint.cells.toSet(),
                        )
                        PlayHintResult.NoStep -> HintSessionResult.NoStep
                        PlayHintResult.NotAllowed -> HintSessionResult.NotAllowed
                        PlayHintResult.Stale -> HintSessionResult.Stale
                    }
                },
                apply = { hint, state ->
                    val step = hint as? HintUi.Step ?: return@HintSession false
                    controller.applyRevealedHint(step.hintStep, state)
                },
            )
        }
        DisposableEffect(hintSession) {
            onDispose { hintSession.dispose() }
        }
        val leave: () -> Unit = {
            hintSession.dispose()
            perform {
                controller.pauseForBackground()
                onBack()
            }
        }
        DisposableEffect(controller) {
            onRegisterBackAction {
                hintSession.dispose()
                try {
                    interactionMutex.withLock {
                        controller.pauseForBackground()
                        onBack()
                    }
                    saveFailed = false
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    saveFailed = true
                }
            }
            onDispose { onRegisterBackAction { onBack() } }
        }
        DisposableEffect(lifecycleOwner, controller) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> perform { controller.pauseForBackground() }
                    Lifecycle.Event.ON_RESUME -> perform { controller.resumeFromBackground() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                perform { controller.pauseForBackground() }
            }
        }
        LaunchedEffect(controller, snapshot.failed) {
            if (snapshot.failed) {
                hintSession.dispose()
                try {
                    interactionMutex.withLock { controller.pauseForBackground() }
                    latestOnFailed()
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    saveFailed = true
                }
            }
        }
        val hintUiState by hintSession.state.collectAsState()
        var enlargedBoardMode by remember(controller) { mutableStateOf(false) }
        var firstLevelMoves by remember(controller) { mutableStateOf(0) }
        var firstLevelCells by remember(controller) { mutableStateOf(emptySet<Cell>()) }
        val needsFirstLevelSpotlight = firstLevelTipResource(levelRef) != null && firstLevelMoves < FIRST_LEVEL_SPOTLIGHT_FREE_AFTER_MOVES
        LaunchedEffect(controller, snapshot.state, needsFirstLevelSpotlight) {
            firstLevelCells = emptySet()
            if (needsFirstLevelSpotlight) {
                val capturedState = snapshot.state
                val cells = controller.nextHint(capturedState)?.cells?.toSet().orEmpty()
                if (controller.snapshot.value.state == capturedState) {
                    firstLevelCells = cells
                }
            }
        }

        fun performBoardInteraction(action: suspend () -> Unit) {
            if (hintSession.clearFeedback()) {
                perform(action)
            }
        }
        val onMoves: (List<Move>) -> Unit = { moves ->
            performBoardInteraction {
                if (controller.applyGesture(moves)) {
                    gameAudio?.playCue(SoundCue.PLACE)
                    firstLevelMoves += 1
                }
            }
        }
        val onUndo: () -> Unit = {
            performBoardInteraction {
                if (controller.undo()) gameAudio?.playCue(SoundCue.UNDO)
            }
        }
        val onRedo: () -> Unit = { performBoardInteraction { controller.redo() } }
        val statusMessage = when (hintUiState.request) {
            HintDialogState.NoStep -> stringResource(R.string.hint_unavailable)
            HintDialogState.NotAllowed -> stringResource(R.string.hint_allowance_unavailable)
            else -> null
        }
        val puzzleStatus = playPuzzleStatus(snapshot.state)
        val visibleStatusMessage = if (snapshot.mistakeLimitEnabled) {
            val mistakes = stringResource(R.string.play_mistake_count, snapshot.mistakesMade, snapshot.mistakesAllowed)
            // Most games no longer have a puzzle status (UX5), so the mistakes count stands alone.
            if (puzzleStatus == null) mistakes else stringResource(R.string.play_status_with_mistakes, puzzleStatus, mistakes)
        } else {
            puzzleStatus
        }
        val layout: @Composable (@Composable () -> Unit, @Composable () -> Unit, (@Composable () -> Unit)?) -> Unit = { board, controls, modeTools ->
            PlayScreenLayout(
                levelRef = levelRef,
                elapsedTimeMillis = snapshot.elapsedTimeMillis,
                canUndo = snapshot.canUndo,
                canRedo = snapshot.canRedo,
                hintCredits = hintCredits,
                onRestart = { performBoardInteraction { controller.restart() } },
                saveFailed = saveFailed,
                firstLevelTip = firstLevelTip,
                statusMessage = visibleStatusMessage,
                transientMessage = statusMessage,
                hintOperationPending = hintUiState.pending,
                enlargedBoardMode = enlargedBoardMode,
                onToggleEnlargedBoard = { enlargedBoardMode = !enlargedBoardMode },
                board = board,
                gameControls = controls,
                modeTools = modeTools,
                onUndo = onUndo,
                onRedo = onRedo,
                onRequestHint = hintSession::requestHint,
                onBack = leave,
                onHowToPlayVisibilityChanged = { visible ->
                    scope.launch { if (visible) controller.pauseForBackground() else controller.resumeFromBackground() }
                },
                autoShowHowToPlay = autoShowHowToPlay,
            )
        }
        val flaggedCells = if (snapshot.mistakeLimitEnabled) snapshot.mistakes.toSet() else emptySet()
        val ruleConflictCells = RuleConflicts.cells(snapshot.state)
        CompositionLocalProvider(
            LocalBoardHighlightCells provides (hintUiState.highlightedCells + flaggedCells + ruleConflictCells + firstLevelSpotlightCells(firstLevelTipResource(levelRef) != null, firstLevelMoves, firstLevelCells)),
            LocalBoardViewportMode provides BoardViewportMode(enlargedBoardMode, embedded = true),
        ) {
            when (val state = snapshot.state) {
                is MiniSudokuState -> MiniSudokuBoard(state, onMoves, onUndo, playLayout = { board, actions ->
                    layout(board, { PlaySudokuDigits(state, actions) }, { PlaySudokuTools(actions) })
                })
                is SudokuState -> SudokuBoard(state, onMoves, onUndo, playLayout = { board, actions ->
                    layout(board, { PlaySudokuDigits(state.puzzle.size, state.digits, actions) }, { PlaySudokuTools(actions) })
                })
                is KillerSudokuState -> KillerSudokuBoard(state, onMoves, onUndo, playLayout = { board, actions ->
                    layout(board, { PlaySudokuDigits(state.puzzle.size, state.digits, actions) }, { PlaySudokuTools(actions) })
                })
                is FutoshikiState -> FutoshikiBoard(state, onMoves, onUndo, playLayout = { board, actions ->
                    layout(board, { PlaySudokuDigits(state.puzzle.size, state.digits, actions) }, { PlaySudokuTools(actions) })
                })
                is MosaicState -> MosaicBoard(state, onMoves, onUndo, playLayout = { board, controls ->
                    layout(board, controls, null)
                })
                is NonogramState -> NonogramBoard(state, onMoves, onUndo, layout = { board, controls -> layout(board, controls, null) })
                is SkyscrapersState -> SkyscrapersBoard(state, onMoves, onUndo, layout = { board, controls -> layout(board, controls, null) })
                else -> layout({ gameModule.Board(snapshot.state, onMoves, onUndo) }, {}, null)
            }
        }
        when (val request = hintUiState.request) {
            is HintDialogState.Available -> HintDialog(
                hint = request.hint,
                applyPending = hintUiState.pending,
                onDismiss = hintSession::dismiss,
                onApply = { gameAudio?.playCue(SoundCue.HINT); hintSession.applyHint(request.hint, request.state) },
            )
            else -> Unit
        }
    }
}

private suspend fun <P : Any, S : Any> finalizePendingContinue(
    controller: PlayController<P, S>,
    consumeContinueTransaction: suspend (String) -> Boolean,
) {
    val transactionId = controller.snapshot.value.pendingContinueTransactionId ?: return
    if (!consumeContinueTransaction(transactionId)) {
        controller.rollbackContinueTransaction(transactionId)
        error("Continue credit is no longer available")
    }
    check(controller.completeContinueTransaction(transactionId)) {
        "Continue transaction could not be completed"
    }
}

@Composable
internal fun <P : Any, S : Any, A : Any> PlayScreenRoute(
    levelRef: LevelRef,
    playModule: PlayGameModule<P, S, A>,
    bankSource: BankSource,
    progressRepository: ProgressRepository,
    persistence: PlayPersistenceScope,
    allowance: Allowance,
    restartRequestId: Long?,
    onRestartRequestConsumed: (Long) -> Unit,
    onSolved: (LevelSolvedEvent) -> Unit,
    onBack: () -> Unit,
    onRegisterBackAction: ((suspend () -> Unit) -> Unit) = {},
    continueRequestId: String? = null,
    onContinueRequestConsumed: (String) -> Unit = {},
    onConsumeContinueTransaction: suspend (String) -> Boolean = { false },
    onFailed: () -> Unit = {},
    hintCredits: String? = null,
    hintDispatcher: CoroutineDispatcher = Dispatchers.Default,
    autoShowHowToPlay: Boolean = true,
) {
    val firstLevelTip = firstLevelTipResource(levelRef)?.let { stringResource(it) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val gameAudio = (LocalContext.current.applicationContext as? WitgridApp)?.gameAudio
    val controllerState = remember(levelRef) { mutableStateOf<PlayActionController<P, S, A>?>(null) }
    var loadFailed by remember(levelRef) { mutableStateOf(false) }
    var saveFailed by remember(levelRef) { mutableStateOf(false) }
    val latestOnSolved by rememberUpdatedState(onSolved)
    val latestOnFailed by rememberUpdatedState(onFailed)
    val latestConsumeContinueTransaction by rememberUpdatedState(onConsumeContinueTransaction)
    val scope = persistence.scope
    val interactionMutex = remember(levelRef) { Mutex() }

    LaunchedEffect(levelRef, playModule, bankSource, progressRepository, restartRequestId, continueRequestId) {
        try {
            val existingController = controllerState.value
            if (existingController != null) {
                when {
                    restartRequestId != null -> {
                        existingController.restart()
                        existingController.resumeFromBackground()
                        onRestartRequestConsumed(restartRequestId)
                    }

                    continueRequestId != null -> {
                        check(existingController.continueAfterFailure(continueRequestId)) {
                            "Level is no longer waiting for Continue"
                        }
                        finalizePendingActionContinue(existingController, latestConsumeContinueTransaction)
                        existingController.resumeFromBackground()
                        onContinueRequestConsumed(continueRequestId)
                    }

                    else -> finalizePendingActionContinue(existingController, latestConsumeContinueTransaction)
                }
                return@LaunchedEffect
            }

            loadFailed = false
            val controller = withContext(Dispatchers.IO) {
                val level = playModule.loadLevel(levelRef, bankSource)
                PlayActionController.open(
                    playModule = playModule,
                    level = level,
                    progressRepository = progressRepository,
                    hintDispatcher = hintDispatcher,
                ).also { openedController ->
                    when {
                        restartRequestId != null || openedController.snapshot.value.solved -> openedController.restart()
                        continueRequestId != null -> check(openedController.continueAfterFailure(continueRequestId)) {
                            "Level is no longer waiting for Continue"
                        }
                    }
                    finalizePendingActionContinue(openedController, latestConsumeContinueTransaction)
                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        openedController.pauseForBackground()
                    }
                }
            }
            if (restartRequestId != null) onRestartRequestConsumed(restartRequestId)
            if (continueRequestId != null) onContinueRequestConsumed(continueRequestId)
            persistence.registerController(controller::pauseForBackground)
            controllerState.value = controller
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            loadFailed = true
        }
    }

    val controller = controllerState.value
    val analyticsApp = LocalContext.current.applicationContext as? WitgridApp
    LaunchedEffect(controller) {
        if (controller != null) {
            analyticsApp?.analytics?.log(
                AnalyticsEvent.LevelStart(
                    game = levelRef.gameId,
                    pack = levelRef.pack.name.lowercase(),
                    levelId = levelRef.levelId,
                    timeSec = 0,
                    hintsUsed = controller.snapshot.value.hintsUsed,
                    mistakes = 0,
                ),
            )
            controller.solvedEvents.collect { latestOnSolved(it) }
        }
    }
    LaunchedEffect(controller) {
        if (controller != null) {
            var previousFailed = controller.snapshot.value.failed
            controller.snapshot.collect { state ->
                if (state.failed && !previousFailed) {
                    analyticsApp?.analytics?.log(
                        AnalyticsEvent.LevelFail(
                            game = levelRef.gameId,
                            pack = levelRef.pack.name.lowercase(),
                            levelId = levelRef.levelId,
                            timeSec = state.elapsedTimeMillis / 1000,
                            hintsUsed = state.hintsUsed,
                            mistakes = 0,
                        ),
                    )
                }
                previousFailed = state.failed
            }
        }
    }
    LaunchedEffect(controller) {
        if (controller != null) {
            while (isActive) {
                delay(TIMER_REFRESH_MILLIS)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    controller.refreshTimer()
                }
            }
        }
    }

    fun perform(action: suspend () -> Unit) {
        scope.launch {
            try {
                interactionMutex.withLock { action() }
                saveFailed = false
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                saveFailed = true
            }
        }
    }

    if (controller == null) {
        PlayLoadingScreen(loadFailed, onBack)
    } else {
        val snapshot by controller.snapshot.collectAsState()
        val hintScope = rememberCoroutineScope()
        val latestAllowance by rememberUpdatedState(allowance)
        val hintSession = remember(controller, hintScope, scope, interactionMutex) {
            HintSession<A, S>(
                searchScope = hintScope,
                persistenceScope = scope,
                interactionMutex = interactionMutex,
                onSaveError = { saveFailed = true },
                onSaveSuccess = { saveFailed = false },
                search = { beginCommit ->
                    when (val result = controller.requestHint(latestAllowance, beginCommit)) {
                        is PlayActionHintResult.Available -> HintSessionResult.Available(
                            hint = result.action,
                            state = result.state,
                            highlightedCells = hintCellsForAction(result.action, result.state),
                        )
                        PlayActionHintResult.NoStep -> HintSessionResult.NoStep
                        PlayActionHintResult.NotAllowed -> HintSessionResult.NotAllowed
                        PlayActionHintResult.Stale -> HintSessionResult.Stale
                    }
                },
                apply = controller::applyRevealedHintAction,
            )
        }
        DisposableEffect(hintSession) {
            onDispose { hintSession.dispose() }
        }
        val leave: () -> Unit = {
            hintSession.dispose()
            perform {
                controller.pauseForBackground()
                onBack()
            }
        }
        DisposableEffect(controller) {
            onRegisterBackAction {
                hintSession.dispose()
                try {
                    interactionMutex.withLock {
                        controller.pauseForBackground()
                        onBack()
                    }
                    saveFailed = false
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    saveFailed = true
                }
            }
            onDispose { onRegisterBackAction { onBack() } }
        }
        DisposableEffect(lifecycleOwner, controller) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> perform { controller.pauseForBackground() }
                    Lifecycle.Event.ON_RESUME -> perform { controller.resumeFromBackground() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                perform { controller.pauseForBackground() }
            }
        }
        LaunchedEffect(controller, snapshot.failed) {
            if (snapshot.failed) {
                hintSession.dispose()
                try {
                    interactionMutex.withLock { controller.pauseForBackground() }
                    latestOnFailed()
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    saveFailed = true
                }
            }
        }

        val hintUiState by hintSession.state.collectAsState()
        var enlargedBoardMode by remember(controller) { mutableStateOf(false) }
        var firstLevelMoves by remember(controller) { mutableStateOf(0) }
        var firstLevelCells by remember(controller) { mutableStateOf(emptySet<Cell>()) }
        val needsFirstLevelSpotlight = firstLevelTipResource(levelRef) != null && firstLevelMoves < FIRST_LEVEL_SPOTLIGHT_FREE_AFTER_MOVES
        LaunchedEffect(controller, snapshot.state, needsFirstLevelSpotlight) {
            firstLevelCells = emptySet()
            if (needsFirstLevelSpotlight) {
                val capturedState = snapshot.state
                val cells = controller.hintAction(capturedState)?.let { hintCellsForAction(it, capturedState) }.orEmpty()
                if (controller.snapshot.value.state == capturedState) {
                    firstLevelCells = cells
                }
            }
        }

        fun performBoardInteraction(action: suspend () -> Unit) {
            if (hintSession.clearFeedback()) {
                perform(action)
            }
        }
        val onAction: (A) -> Unit = { action ->
            performBoardInteraction {
                val before = controller.snapshot.value.state
                if (controller.applyAction(action)) {
                    gameAudio?.playCue(boardActionCue(levelRef.gameId, before, controller.snapshot.value.state))
                    firstLevelMoves += 1
                }
            }
        }
        val onUndo: () -> Unit = {
            performBoardInteraction {
                if (controller.undo()) gameAudio?.playCue(SoundCue.UNDO)
            }
        }
        val onRedo: () -> Unit = { performBoardInteraction { controller.redo() } }
        val statusMessage = when (hintUiState.request) {
            HintDialogState.NoStep -> stringResource(R.string.hint_unavailable)
            HintDialogState.NotAllowed -> stringResource(R.string.hint_allowance_unavailable)
            else -> null
        }
        val layout: @Composable (@Composable () -> Unit, @Composable () -> Unit, (@Composable () -> Unit)?) -> Unit = { board, controls, modeTools ->
            PlayScreenLayout(
                levelRef = levelRef,
                elapsedTimeMillis = snapshot.elapsedTimeMillis,
                canUndo = snapshot.canUndo,
                canRedo = snapshot.canRedo,
                hintCredits = hintCredits,
                onRestart = { performBoardInteraction { controller.restart() } },
                saveFailed = saveFailed,
                firstLevelTip = firstLevelTip,
                statusMessage = null,
                transientMessage = statusMessage,
                hintOperationPending = hintUiState.pending,
                enlargedBoardMode = enlargedBoardMode,
                onToggleEnlargedBoard = { enlargedBoardMode = !enlargedBoardMode },
                board = board,
                gameControls = controls,
                modeTools = modeTools,
                onUndo = onUndo,
                onRedo = onRedo,
                onRequestHint = hintSession::requestHint,
                onBack = leave,
                onHowToPlayVisibilityChanged = { visible ->
                    scope.launch { if (visible) controller.pauseForBackground() else controller.resumeFromBackground() }
                },
                autoShowHowToPlay = autoShowHowToPlay,
            )
        }
        CompositionLocalProvider(
            LocalBoardHighlightCells provides (hintUiState.highlightedCells + RuleConflicts.cells(snapshot.state) + firstLevelSpotlightCells(firstLevelTipResource(levelRef) != null, firstLevelMoves, firstLevelCells)),
            LocalBoardViewportMode provides BoardViewportMode(enlargedBoardMode, embedded = true),
        ) {
            when (val state = snapshot.state) {
                is MinesweeperState -> {
                    @Suppress("UNCHECKED_CAST")
                    val onMinesweeperAction = onAction as (MinesweeperAction) -> Unit
                    MinesweeperBoard(
                        state = state,
                        onAction = onMinesweeperAction,
                        onUndo = onUndo,
                        playLayout = { board, modeTools -> layout(board, {}, modeTools) },
                    )
                }
                is ArrowsState -> {
                    @Suppress("UNCHECKED_CAST")
                    val onArrowAction = onAction as (ArrowsAction) -> Unit
                    ArrowsBoard(
                        state = state,
                        onAction = onArrowAction,
                        onUndo = onUndo,
                        playLayout = { board, controls -> layout(board, controls, null) },
                    )
                }
                else -> layout({ playModule.Board(snapshot.state, onAction, onUndo) }, {}, null)
            }
        }
        when (val request = hintUiState.request) {
            is HintDialogState.Available -> ActionHintDialog(
                action = request.hint,
                state = request.state,
                applyPending = hintUiState.pending,
                onDismiss = hintSession::dismiss,
                onApply = { gameAudio?.playCue(SoundCue.HINT); hintSession.applyHint(request.hint, request.state) },
            )
            else -> Unit
        }
    }
}

private fun boardActionCue(gameId: String, before: Any, after: Any): SoundCue {
    if (before is NumberMergeState && after is NumberMergeState) {
        val beforeCount = before.tiles.sumOf { row -> row.count { it != 0 } }
        val afterCount = after.tiles.sumOf { row -> row.count { it != 0 } }
        // A spawn can replace the tile consumed by a merge, so account for it separately.
        val spawnedCount = if (after.randomDrawCount > before.randomDrawCount) 1 else 0
        if (afterCount < beforeCount + spawnedCount) return SoundCue.MERGE
    }
    return MoveCues.forGame(gameId)
}

private fun hintCellsForAction(action: Any, state: Any): Set<Cell> = when (action) {
    is ArrowsAction -> setOf(action.cell)
    is ColourSortAction -> setOf(Cell(action.from), Cell(action.to))
    is CardMove.WasteToTableau -> setOf(Cell(1), Cell(7 + action.toColumn))
    is CardMove.WasteToFoundation -> setOf(Cell(1), Cell(3))
    is CardMove.TableauToTableau -> setOf(Cell(7 + action.fromColumn), Cell(7 + action.toColumn))
    is CardMove.TableauToFoundation -> setOf(Cell(7 + action.fromColumn), Cell(3))
    is CardMove.FoundationToTableau -> setOf(Cell(3 + action.suit.ordinal), Cell(7 + action.toColumn))
    else -> expansionHintCells(action, state)
}

private suspend fun <P : Any, S : Any, A : Any> finalizePendingActionContinue(
    controller: PlayActionController<P, S, A>,
    consumeContinueTransaction: suspend (String) -> Boolean,
) {
    val transactionId = controller.snapshot.value.pendingContinueTransactionId ?: return
    if (!consumeContinueTransaction(transactionId)) {
        controller.rollbackContinueTransaction(transactionId)
        error("Continue credit is no longer available")
    }
    check(controller.completeContinueTransaction(transactionId)) {
        "Continue transaction could not be completed"
    }
}

@Composable
private fun ActionHintDialog(
    action: Any,
    state: Any,
    applyPending: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    val body = when (action) {
        is ArrowsAction -> {
            val size = (state as? ArrowsState)?.puzzle?.size ?: 1
            stringResource(R.string.hint_arrows_body, action.cell.index / size + 1, action.cell.index % size + 1)
        }
        is ColourSortAction -> stringResource(R.string.hint_colour_sort_pour, action.from + 1, action.to + 1)
        is CardMove -> klondikeHintBody(action, state as? KlondikeState)
        else -> expansionHintText(action, state) ?: stringResource(R.string.hint_play_action_body)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hint_action_title)) },
        text = { Text(body, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            Button(onClick = onApply, enabled = !applyPending) { Text(stringResource(R.string.button_apply_hint)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_dismiss_hint)) }
        },
    )
}

@Composable
private fun klondikeHintBody(action: CardMove, state: KlondikeState?): String {
    val card = when (action) {
        CardMove.WasteToFoundation -> state?.waste?.lastOrNull()
        is CardMove.WasteToTableau -> state?.waste?.lastOrNull()
        is CardMove.TableauToFoundation -> state?.tableau?.getOrNull(action.fromColumn)?.lastOrNull()
        is CardMove.TableauToTableau -> state?.tableau?.getOrNull(action.fromColumn)
            ?.getOrNull(if (action.cardIndex < 0) state.tableau[action.fromColumn].lastIndex else action.cardIndex)
        is CardMove.FoundationToTableau -> state?.foundations?.get(action.suit)?.lastOrNull()
        else -> null
    }
    if (card == null) return stringResource(R.string.hint_klondike_draw)
    val rank = stringResource(klondikeRankResource(Rank.fromValue(card.rank)))
    val suit = stringResource(klondikeSuitResource(card.suit))
    val destination = when (action) {
        is CardMove.WasteToTableau, is CardMove.TableauToTableau, is CardMove.FoundationToTableau ->
            stringResource(R.string.hint_klondike_column, when (action) {
                is CardMove.WasteToTableau -> action.toColumn + 1
                is CardMove.TableauToTableau -> action.toColumn + 1
                is CardMove.FoundationToTableau -> action.toColumn + 1
                else -> 1
            })
        else -> stringResource(R.string.hint_klondike_foundation)
    }
    return stringResource(R.string.hint_klondike_move_card, rank, suit, destination)
}

internal fun klondikeRankResource(rank: Rank): Int = when (rank) {
    Rank.ACE -> R.string.klondike_rank_ace
    Rank.TWO -> R.string.klondike_rank_2
    Rank.THREE -> R.string.klondike_rank_3
    Rank.FOUR -> R.string.klondike_rank_4
    Rank.FIVE -> R.string.klondike_rank_5
    Rank.SIX -> R.string.klondike_rank_6
    Rank.SEVEN -> R.string.klondike_rank_7
    Rank.EIGHT -> R.string.klondike_rank_8
    Rank.NINE -> R.string.klondike_rank_9
    Rank.TEN -> R.string.klondike_rank_10
    Rank.JACK -> R.string.klondike_rank_jack
    Rank.QUEEN -> R.string.klondike_rank_queen
    Rank.KING -> R.string.klondike_rank_king
}

internal fun klondikeSuitResource(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.klondike_suit_clubs
    Suit.DIAMONDS -> R.string.klondike_suit_diamonds
    Suit.HEARTS -> R.string.klondike_suit_hearts
    Suit.SPADES -> R.string.klondike_suit_spades
}

@Composable
internal fun PlayLoadingScreen(loadFailed: Boolean, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (loadFailed) {
            Text(stringResource(R.string.play_load_failed), style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onBack) { Text(stringResource(R.string.button_back)) }
        } else {
            CircularProgressIndicator()
            Text(stringResource(R.string.play_loading), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun HintDialog(
    hint: HintUi,
    applyPending: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    when (hint) {
        is HintUi.Mistake -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.hint_mistake_title)) },
            text = {
                Text(stringResource(R.string.hint_mistake_body), Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_dismiss_hint)) }
            },
        )

        is HintUi.Step -> AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(HintTextResolver(AndroidHintTextResources(LocalContext.current)).resolveTechnique(hint.hintStep.technique))
            },
            text = {
                Text(
                    HintTextResolver(AndroidHintTextResources(LocalContext.current)).resolve(hint.hintStep.message),
                    Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                Button(onClick = onApply, enabled = !applyPending) { Text(stringResource(R.string.button_apply_hint)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_dismiss_hint)) }
            },
        )
    }
}

internal fun formatDuration(milliseconds: Long, locale: Locale = Locale.getDefault()): String {
    val seconds = milliseconds.coerceAtLeast(0L) / MILLIS_PER_SECOND
    return String.format(
        locale,
        "%1\$d:%2\$02d",
        seconds / SECONDS_PER_MINUTE,
        seconds % SECONDS_PER_MINUTE,
    )
}

internal fun gameNameResource(gameId: String): Int = gameNameResourceId(gameId)

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
internal const val TIMER_REFRESH_MILLIS = 1_000L
