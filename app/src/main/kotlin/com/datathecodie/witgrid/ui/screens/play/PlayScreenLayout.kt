package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.domain.config.ConfigKeys
import com.datathecodie.witgrid.domain.config.DefaultConfig
import com.datathecodie.witgrid.domain.monetisation.BannerReservationPolicy
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.components.BannerSlot
import com.datathecodie.witgrid.ui.components.IconActionButton
import com.datathecodie.witgrid.ui.components.WitgridCard
import com.datathecodie.witgrid.ui.components.pressFeedback
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.howtoplay.HowToPlaySheet
import com.datathecodie.witgrid.ui.howtoplay.shouldAutoShow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayScreenLayout(
    levelRef: LevelRef,
    elapsedTimeMillis: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    saveFailed: Boolean,
    firstLevelTip: String?,
    statusMessage: String?,
    hintOperationPending: Boolean,
    enlargedBoardMode: Boolean = false,
    onToggleEnlargedBoard: () -> Unit = {},
    board: @Composable () -> Unit,
    gameControls: @Composable () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestHint: () -> Unit,
    onBack: () -> Unit,
    onRestart: () -> Unit = {},
    hintCredits: String? = null,
    modeTools: (@Composable () -> Unit)? = null,
    matchModule: MatchGameModule<*, *, *>? = null,
    matchHeaderContent: (@Composable () -> Unit)? = null,
    transientMessage: String? = null,
    onHowToPlayVisibilityChanged: (Boolean) -> Unit = {},
    autoShowHowToPlay: Boolean = true,
) {
    // Saveable so a rotation keeps an open sheet open (and the timer paused) instead of dropping it unseen.
    var rulesVisible by rememberSaveable(levelRef) { mutableStateOf(false) }
    var restartVisible by remember(levelRef) { mutableStateOf(false) }
    val colors = WitgridTheme.colors
    val gameName = stringResource(matchModule?.nameResourceId ?: gameNameResource(levelRef.gameId))
    val forceSquare = playBoardForcesSquare(levelRef.gameId)
    var visibleTransientMessage by remember(levelRef, transientMessage) { mutableStateOf(transientMessage) }
    LaunchedEffect(levelRef, transientMessage) {
        if (transientMessage != null) {
            delay(3_000)
            visibleTransientMessage = null
        }
    }
    val boardMessage = visibleTransientMessage ?: statusMessage
    val context = LocalContext.current
    val app = context.applicationContext as? WitgridApp
    val coroutineScope = rememberCoroutineScope()
    // StateFlow overload: the first frame already sees the real connectivity, not a placeholder false.
    val onlineFlow = app?.bannerAdLoader?.online ?: remember { MutableStateFlow(false) }
    val online by onlineFlow.collectAsState()
    val playerData = app?.playerDataRepository?.playerData?.collectAsState(initial = null)?.value
    // Decided once per level: player data updates again after the sheet closes (the seen write, stats),
    // and re-deciding then would reopen the sheet before the seen set has caught up.
    var autoShowDecided by rememberSaveable(levelRef) { mutableStateOf(false) }
    LaunchedEffect(levelRef, playerData, autoShowHowToPlay) {
        if (autoShowHowToPlay && !autoShowDecided && playerData != null) {
            autoShowDecided = true
            if (shouldAutoShow(levelRef.gameId, playerData.howToPlaySeen, playerDataLoaded = true)) {
                rulesVisible = true
            }
        }
    }
    LaunchedEffect(rulesVisible) {
        if (rulesVisible) onHowToPlayVisibilityChanged(true)
    }
    val isPremium = playerData?.premiumEnabled ?: false
    // Premium comes from DataStore and is unknown for the first frames; deciding then would reserve for Premium players.
    val premiumKnown = app == null || playerData != null
    val bannersEnabled = (context.applicationContext as? WitgridApp)?.config
        ?.boolean(ConfigKeys.BANNER_ENABLED) ?: DefaultConfig.boolean(ConfigKeys.BANNER_ENABLED)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = isLandscapeLayout(maxWidth, maxHeight)
        val screenHeight = maxHeight
        // null until decided; then fixed for this level (rotation and recomposition keep it, a new level re-decides).
        var reserveBannerForPuzzle by rememberSaveable(levelRef) { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(levelRef, premiumKnown) {
            if (premiumKnown && reserveBannerForPuzzle == null) {
                reserveBannerForPuzzle = BannerReservationPolicy.shouldReserve(
                    enabled = bannersEnabled,
                    premium = isPremium,
                    online = online,
                    landscape = landscape,
                )
            }
        }
        Scaffold(
            containerColor = colors.paper,
            contentColor = colors.ink,
            topBar = {
                Column {
                    PlayHeader(levelRef, gameName, elapsedTimeMillis, gameShowsTimer(levelRef.gameId), enlargedBoardMode,
                        onBack, onRestart = { restartVisible = true }, onZoom = onToggleEnlargedBoard,
                        onRules = { rulesVisible = true })
                    matchHeaderContent?.let { header ->
                        // Keeps "You vs Computer" together on wide windows instead of at opposite screen edges.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = MATCH_HEADER_MAX_WIDTH)) { header() }
                        }
                    }
                }
            },
            bottomBar = {
                Column {
                    if (!landscape) {
                        PlayToolbar(
                            canUndo = canUndo,
                            canRedo = canRedo,
                            showHistory = matchModule == null,
                            onUndo = onUndo,
                            onRedo = onRedo,
                            onRequestHint = onRequestHint,
                            hintCredits = hintCredits,
                            hintOperationPending = hintOperationPending,
                            modeTools = modeTools,
                        )
                        if (reserveBannerForPuzzle == true) {
                            BannerSlot(premiumEnabled = isPremium, reserveSpace = true)
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (landscape) {
                    // The side column has a width cap and the pair is centred: on a tablet an even split left half
                    // the screen empty next to a height-bound board. A tall board takes all width the column leaves.
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val boardModifier = if (forceSquare) {
                            Modifier.fillMaxHeight().aspectRatio(1f)
                        } else {
                            Modifier.weight(1f).fillMaxHeight()
                        }
                        PlayBoard(
                            board = board,
                            modifier = boardModifier,
                            verticalPadding = 4.dp,
                            forceSquare = forceSquare,
                        )
                        Column(
                            modifier = Modifier
                                .widthIn(max = LANDSCAPE_SIDE_COLUMN_MAX)
                                .fillMaxHeight()
                                .padding(start = 16.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            firstLevelTip?.let { HintMessage(it, Modifier.fillMaxWidth()) }
                            PlayMessages(boardMessage, saveFailed, enlargedBoardMode, Modifier.fillMaxWidth())
                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                gameControls()
                            }
                            PlayToolbar(
                                canUndo = canUndo,
                                canRedo = canRedo,
                                showHistory = matchModule == null,
                                onUndo = onUndo,
                                onRedo = onRedo,
                                onRequestHint = onRequestHint,
                                hintCredits = hintCredits,
                                hintOperationPending = hintOperationPending,
                                modeTools = modeTools,
                            )
                        }
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().widthIn(max = 840.dp).padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        firstLevelTip?.let { message ->
                            HintMessage(message, Modifier.fillMaxWidth(), maxHeight = screenHeight / 4)
                        }
                        Column(
                            Modifier.weight(1f).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (playBoardAnchorsToHeader(levelRef.gameId)) {
                                Arrangement.Top
                            } else {
                                Arrangement.Center
                            },
                        ) {
                            PlayBoard(
                                board,
                                Modifier.weight(1f, fill = false).fillMaxWidth(),
                                verticalPadding = 16.dp,
                                forceSquare = forceSquare,
                            )
                            PlayMessages(boardMessage, saveFailed, enlargedBoardMode, Modifier.fillMaxWidth())
                            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) { gameControls() }
                        }
                    }
                }
            }
        }
        if (rulesVisible) {
            HowToPlaySheet(levelRef.gameId) {
                rulesVisible = false
                onHowToPlayVisibilityChanged(false)
                app?.playerDataRepository?.let { repository ->
                    coroutineScope.launch { repository.markHowToPlaySeen(levelRef.gameId) }
                }
            }
        }
        if (restartVisible) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { restartVisible = false },
                title = { Text(stringResource(R.string.button_restart)) },
                text = {
                    Text(
                        stringResource(if (matchModule == null) R.string.play_restart_message else R.string.match_restart_message),
                        Modifier.verticalScroll(rememberScrollState()),
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        restartVisible = false
                        reserveBannerForPuzzle = BannerReservationPolicy.shouldReserve(
                            enabled = bannersEnabled,
                            premium = isPremium,
                            online = online,
                            landscape = landscape,
                        )
                        onRestart()
                    }) {
                        Text(stringResource(R.string.button_restart))
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { restartVisible = false }) {
                        Text(stringResource(R.string.play_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun PlayToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    showHistory: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestHint: () -> Unit,
    hintCredits: String?,
    hintOperationPending: Boolean,
    modeTools: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hintBadge = visibleHintBadge(hintCredits)
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier.fillMaxWidth().height(playToolbarHeight(fontScale)).padding(horizontal = 8.dp)
            .testTag("play-toolbar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showHistory) {
            PlayCornerAction(PlayIcon.UNDO, R.string.button_undo, onUndo, enabled = canUndo,
                modifier = Modifier.alpha(if (canUndo) 1f else 0.38f))
            if (canRedo) SmallRedoAction(onRedo)
        } else {
            Spacer(Modifier.size(60.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            modeTools?.invoke()
        }
        PlayCornerAction(PlayIcon.HINT, R.string.button_hint, onRequestHint,
            enabled = !hintOperationPending, badge = hintBadge)
    }
}

@Composable
internal fun PlayCornerAction(
    icon: PlayIcon,
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    badge: String? = null,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    val labelText = stringResource(label)
    val colors = WitgridTheme.colors
    val foreground = when {
        selected == null -> Color.Unspecified
        !enabled -> colors.mutedInk.copy(alpha = 0.38f)
        selected -> colors.accent
        else -> colors.ink
    }
    val modeModifier = if (selected != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier
            .background(if (selected) colors.accentSoft else Color.Transparent, RoundedCornerShape(14.dp))
            .pressFeedback(interactionSource, enabled, colors.isDark)
            .selectable(selected = selected, interactionSource = interactionSource, indication = null, enabled = enabled,
                role = Role.Button, onClick = onClick)
            .semantics {
                if (fontScale > 1.3f) contentDescription = labelText
            }
    } else {
        Modifier
    }
    Column(
        modifier.widthIn(min = if (selected == null) 60.dp else 48.dp).then(modeModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            if (selected == null) {
                IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(playIcon(icon), contentDescription = labelText, modifier = Modifier.size(24.dp))
                }
            } else {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(playIcon(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = foreground)
                }
            }
            if (badge != null) {
                FittedBoardText(badge, style = MaterialTheme.typography.labelSmall, color = colors.onAccent,
                    modifier = Modifier.widthIn(max = 36.dp).background(colors.accent, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp))
            }
        }
        if (fontScale <= 1.3f) {
            FittedBoardText(labelText, style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp, lineHeight = 11.sp,
            ), modifier = Modifier.widthIn(max = 60.dp).heightIn(max = 16.dp), color = foreground)
        }
    }
}

@Composable
private fun SmallRedoAction(onRedo: () -> Unit) {
    IconButton(onClick = onRedo, modifier = Modifier.size(48.dp)) {
        Icon(playIcon(PlayIcon.REDO), contentDescription = stringResource(R.string.button_redo),
            modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlayBoard(
    board: @Composable () -> Unit,
    modifier: Modifier,
    verticalPadding: Dp = 16.dp,
    forceSquare: Boolean = true,
) {
    BoxWithConstraints(modifier.padding(vertical = verticalPadding), contentAlignment = Alignment.Center) {
        val boardModifier = if (forceSquare) Modifier.size(minOf(maxWidth, maxHeight).coerceAtLeast(1.dp)) else Modifier.fillMaxSize()
        Box(boardModifier.testTag("play-board"), contentAlignment = Alignment.Center) { board() }
    }
}

@Composable
internal fun HintMessage(message: String, modifier: Modifier = Modifier, maxHeight: Dp? = null) {
    WitgridCard(modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        val messageModifier = if (maxHeight == null) {
            Modifier
        } else {
            Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())
        }
        Column(messageModifier) {
            Text(stringResource(R.string.hint_action_title), style = MaterialTheme.typography.labelLarge)
            Text(message, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PlayMessages(status: String?, saveFailed: Boolean, enlarged: Boolean, modifier: Modifier = Modifier) {
    val colors = WitgridTheme.colors
    if (status != null || saveFailed || enlarged) {
        BoxWithConstraints(modifier) {
            val scrollModifier = if (constraints.hasBoundedHeight) {
                Modifier.heightIn(max = maxHeight / 2).verticalScroll(rememberScrollState())
            } else {
                Modifier
            }
            Column(
                Modifier.fillMaxWidth()
                    .background(colors.card.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                    .then(scrollModifier)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                status?.let {
                    Text(it, Modifier.fillMaxWidth().testTag("play-status"),
                        style = MaterialTheme.typography.bodySmall, color = colors.mutedInk)
                }
                if (saveFailed) Text(stringResource(R.string.play_save_failed), color = MaterialTheme.colorScheme.error)
                if (enlarged) Text(stringResource(R.string.board_enlarged_gesture_help), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PlayHeader(
    levelRef: LevelRef,
    gameName: String,
    elapsed: Long,
    showsTimer: Boolean,
    enlarged: Boolean,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    onZoom: () -> Unit,
    onRules: () -> Unit,
) {
    val packName = stringResource(packNameResource(levelRef.pack))
    val contextLine = stringResource(R.string.play_header_context, gameName, packName)
    val levelTitle = when (val label = playHeaderLevelLabel(levelRef)) {
        is PlayHeaderLevelLabel.Numbered -> stringResource(R.string.play_header_level, label.number)
        PlayHeaderLevelLabel.Daily -> stringResource(R.string.play_daily_subtitle, packName)
        null -> null
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconActionButton(painterResource(R.drawable.ic_back), stringResource(R.string.button_back), onBack)
        Column(Modifier.weight(1f).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(contextLine, style = MaterialTheme.typography.labelMedium, color = WitgridTheme.colors.mutedInk,
                textAlign = TextAlign.Center)
            levelTitle?.let {
                Text(it, Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center)
            }
            val locale = requireNotNull(LocalConfiguration.current.locales[0])
            if (showsTimer) Text(formatDuration(elapsed, locale), style = MaterialTheme.typography.labelSmall,
                color = WitgridTheme.colors.mutedInk)
        }
        if (supportsBoardZoom(levelRef.gameId, levelRef.pack)) ZoomAction(enlarged, onZoom)
        IconActionButton(playIcon(PlayIcon.RESTART), stringResource(R.string.button_restart), onRestart)
        IconActionButton(painterResource(R.drawable.ic_info), stringResource(R.string.play_rules), onRules)
    }
}

@Composable
private fun ZoomAction(enlarged: Boolean, onZoom: () -> Unit) {
    IconActionButton(playIcon(if (enlarged) PlayIcon.FIT else PlayIcon.ZOOM),
        stringResource(if (enlarged) R.string.button_board_fit else R.string.button_board_enlarge), onZoom)
}

internal sealed interface PlayHeaderLevelLabel {
    data class Numbered(val number: Long) : PlayHeaderLevelLabel
    data object Daily : PlayHeaderLevelLabel
}

internal fun playHeaderLevelLabel(levelRef: LevelRef): PlayHeaderLevelLabel? = when {
    levelRef.daily -> PlayHeaderLevelLabel.Daily
    else -> PlayHeaderLevelLabel.Numbered(levelRef.levelNumber ?: ((levelRef.bankIndex ?: 0) + 1L))
}

internal fun gameShowsTimer(gameId: String): Boolean =
    GameRegistry.find(gameId)?.showsTimer
        ?: PlayRegistry.find(gameId)?.showsTimer
        ?: com.datathecodie.witgrid.games.MatchRegistry.find(gameId)?.showsTimer
        ?: false

// The side column needs room for the keypad and toolbar; near-square windows keep the stacked layout.
internal fun isLandscapeLayout(maxWidth: Dp, maxHeight: Dp): Boolean = maxWidth - maxHeight >= LANDSCAPE_SIDE_COLUMN_MIN

private val LANDSCAPE_SIDE_COLUMN_MIN = 240.dp
private val LANDSCAPE_SIDE_COLUMN_MAX = 400.dp
private val MATCH_HEADER_MAX_WIDTH = 560.dp
private const val CROWNS_GAME_ID = "crowns"

internal fun playBoardAnchorsToHeader(gameId: String): Boolean = gameId == CROWNS_GAME_ID

internal fun isPlayHeaderCompact(maxWidth: Dp, fontScale: Float): Boolean =
    (maxWidth < 440.dp || fontScale > 1.1f) && maxWidth < 600.dp

/** Boards that do not read the viewport mode have no zoom action. */
private val gamesWithoutZoom = setOf(
    "coloursort", "klondike", "spider", "freecell", "nutsbolts", "yatzy", "memory", "minesweeper", "numbermerge", "mazepaint",
    "blockescape", "sliding", "hangman", "fourinrow", "mancala", "dotsboxes", "checkers", "chainburst",
    "hearts", "spades", "crazyeights", "dominoes", "ludo", "chess",
)

private val gamesWithTallBoard = setOf(
    "coloursort", "klondike", "spider", "freecell", "nutsbolts", "yatzy", "memory", "minesweeper", "shikaku",
    "wordsearch", "hangman",
)

internal fun supportsBoardZoom(gameId: String, pack: Pack = Pack.EASY): Boolean =
    gameId !in gamesWithoutZoom && (gameId != "shikaku" || pack == Pack.HARD || pack == Pack.EXPERT)

internal fun playBoardForcesSquare(gameId: String): Boolean = gameId !in gamesWithTallBoard

internal fun visibleHintBadge(credits: String?): String? = credits?.takeIf { it.isNotBlank() && it != "0" }

internal fun playToolbarHeight(fontScale: Float): Dp = if (fontScale <= 1.3f) 64.dp else 48.dp

internal fun packNameResource(pack: Pack): Int = when (pack) {
    Pack.EASY -> R.string.pack_easy
    Pack.MEDIUM -> R.string.pack_medium
    Pack.HARD -> R.string.pack_hard
    Pack.EXPERT -> R.string.pack_expert
}
