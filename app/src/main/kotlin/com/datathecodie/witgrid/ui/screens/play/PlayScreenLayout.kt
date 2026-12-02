package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.components.IconActionButton
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayScreenLayout(
    levelRef: LevelRef,
    elapsedTimeMillis: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    saveFailed: Boolean,
    introCoachLine: String?,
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
    onSkipIntro: (() -> Unit)? = {},
    matchModule: MatchGameModule<*, *, *>? = null,
    matchHeaderContent: (@Composable () -> Unit)? = null,
) {
    var rulesVisible by remember(levelRef) { mutableStateOf(false) }
    var restartVisible by remember(levelRef) { mutableStateOf(false) }
    val colors = WitgridTheme.colors
    val gameName = stringResource(matchModule?.nameResourceId ?: gameNameResource(levelRef.gameId))
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = isLandscapeLayout(maxWidth, maxHeight)
        Scaffold(
            containerColor = colors.paper,
            contentColor = colors.ink,
            topBar = {
                Column {
                    PlayHeader(levelRef, gameName, elapsedTimeMillis, gameShowsTimer(levelRef.gameId), enlargedBoardMode,
                        onBack, onRestart = { restartVisible = true }, onZoom = onToggleEnlargedBoard,
                        onRules = { rulesVisible = true })
                    matchHeaderContent?.invoke()
                }
            },
            bottomBar = {
                if (!landscape) {
                    Column {
                        HorizontalDivider(color = colors.cardEdge)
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
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (landscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayBoard(
                            board = board,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f),
                            verticalPadding = 4.dp,
                            spotlight = levelRef.isIntro,
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 16.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (levelRef.isIntro && onSkipIntro != null) {
                                TextButton(onClick = onSkipIntro) { Text(stringResource(R.string.welcome_skip)) }
                            }
                            introCoachLine?.let {
                                Text(
                                    it,
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            PlayMessages(null, statusMessage, saveFailed, enlargedBoardMode)
                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                gameControls()
                            }
                            HorizontalDivider(color = colors.cardEdge, modifier = Modifier.padding(vertical = 4.dp))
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
                        if (levelRef.isIntro && onSkipIntro != null) {
                            TextButton(onClick = onSkipIntro) { Text(stringResource(R.string.welcome_skip)) }
                        }
                        introCoachLine?.let {
                            Text(it, Modifier.fillMaxWidth().padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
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
                            PlayBoard(board, Modifier.weight(1f, fill = false).fillMaxWidth(), verticalPadding = 16.dp,
                                forceSquare = playBoardForcesSquare(levelRef.gameId), spotlight = levelRef.isIntro)
                            PlayMessages(null, statusMessage, saveFailed, enlargedBoardMode)
                            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) { gameControls() }
                        }
                    }
                }
            }
        }
    }
    if (rulesVisible) {
        ModalBottomSheet(onDismissRequest = { rulesVisible = false }, containerColor = colors.card) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text(stringResource(R.string.play_rules_title, gameName),
                    style = MaterialTheme.typography.titleLarge)
                Text(stringResource(matchModule?.rulesResourceId ?: playRulesResource(levelRef.gameId)),
                    Modifier.padding(top = 16.dp, bottom = 32.dp),
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    if (restartVisible) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { restartVisible = false },
            title = { Text(stringResource(R.string.button_restart)) },
            text = {
                Text(stringResource(if (matchModule == null) R.string.play_restart_message else R.string.match_restart_message))
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { restartVisible = false; onRestart() }) {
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
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).testTag("play-toolbar"),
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
private fun PlayCornerAction(
    icon: PlayIcon,
    label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    val labelText = stringResource(label)
    Column(modifier.widthIn(min = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.TopEnd) {
            IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(56.dp)) {
                Icon(playIcon(icon), contentDescription = labelText, modifier = Modifier.size(28.dp))
            }
            if (badge != null) {
                Text(badge, Modifier.background(WitgridTheme.colors.accent, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall, color = WitgridTheme.colors.onAccent)
            }
        }
        if (fontScale <= 1.5f) {
            Text(labelText, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun SmallRedoAction(onRedo: () -> Unit) {
    IconButton(onClick = onRedo, modifier = Modifier.size(40.dp)) {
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
    spotlight: Boolean = false,
) {
    BoxWithConstraints(modifier.padding(vertical = verticalPadding), contentAlignment = Alignment.Center) {
        val boardModifier = if (forceSquare) Modifier.size(minOf(maxWidth, maxHeight).coerceAtLeast(1.dp)) else Modifier.fillMaxSize()
        Box(boardModifier.testTag("play-board"), contentAlignment = Alignment.Center) {
            if (spotlight) {
                IntroSpotlight(Modifier.fillMaxSize().alpha(0.72f)) { board() }
            } else board()
        }
    }
}

@Composable
private fun PlayMessages(coach: String?, status: String?, saveFailed: Boolean, enlarged: Boolean) {
    val colors = WitgridTheme.colors
    coach?.let { Text(it, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium) }
    Column(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalArrangement = Arrangement.Center) {
        status?.let {
            Text(it, Modifier.fillMaxWidth().testTag("play-status"),
                style = MaterialTheme.typography.bodySmall, color = colors.mutedInk)
        }
        if (saveFailed) Text(stringResource(R.string.play_save_failed), color = MaterialTheme.colorScheme.error)
        if (enlarged) Text(stringResource(R.string.board_enlarged_gesture_help), style = MaterialTheme.typography.bodySmall)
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
        PlayHeaderLevelLabel.Intro -> stringResource(R.string.play_intro_subtitle, packName)
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconActionButton(painterResource(R.drawable.ic_back), stringResource(R.string.button_back), onBack)
        Column(Modifier.weight(1f).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(contextLine, style = MaterialTheme.typography.labelMedium, color = WitgridTheme.colors.mutedInk,
                maxLines = 1, softWrap = false)
            Text(levelTitle, Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 1, softWrap = false)
            if (showsTimer) Text(formatDuration(elapsed), style = MaterialTheme.typography.labelSmall,
                color = WitgridTheme.colors.mutedInk)
        }
        if (supportsBoardZoom(levelRef.gameId)) ZoomAction(enlarged, onZoom)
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
    data object Intro : PlayHeaderLevelLabel
}

internal fun playHeaderLevelLabel(levelRef: LevelRef): PlayHeaderLevelLabel = when {
    levelRef.daily -> PlayHeaderLevelLabel.Daily
    levelRef.isIntro -> PlayHeaderLevelLabel.Intro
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
private const val CROWNS_GAME_ID = "crowns"

internal fun playBoardAnchorsToHeader(gameId: String): Boolean = gameId == CROWNS_GAME_ID

internal fun isPlayHeaderCompact(maxWidth: Dp, fontScale: Float): Boolean =
    (maxWidth < 440.dp || fontScale > 1.1f) && maxWidth < 600.dp

/** Boards that do not read the viewport mode have no zoom action. */
private val gamesWithoutZoom = setOf(
    "coloursort", "klondike", "spider", "freecell", "nutsbolts", "yatzy", "memory", "minesweeper", "numbermerge", "mazepaint",
    "blockescape", "sliding", "shikaku", "fourinrow", "mancala", "reversi", "dotsboxes", "seabattle", "checkers", "chainburst",
    "hearts", "spades", "crazyeights", "dominoes", "ludo", "chess",
)

private val gamesWithTallBoard = setOf(
    "coloursort", "klondike", "spider", "freecell", "nutsbolts", "yatzy", "memory", "minesweeper", "shikaku",
)

internal fun supportsBoardZoom(gameId: String): Boolean = gameId !in gamesWithoutZoom

internal fun playBoardForcesSquare(gameId: String): Boolean = gameId !in gamesWithTallBoard

internal fun visibleHintBadge(credits: String?): String? = credits?.takeIf { it.isNotBlank() && it != "0" }

internal fun packNameResource(pack: Pack): Int = when (pack) {
    Pack.EASY -> R.string.pack_easy
    Pack.MEDIUM -> R.string.pack_medium
    Pack.HARD -> R.string.pack_hard
    Pack.EXPERT -> R.string.pack_expert
}

internal fun playRulesResource(gameId: String): Int = when (gameId) {
    "crowns" -> R.string.play_rules_crowns
    "binary" -> R.string.play_rules_binary
    "nonogram" -> R.string.play_rules_nonogram
    "sudoku" -> R.string.play_rules_sudoku
    "skyscrapers" -> R.string.play_rules_skyscrapers
    "futoshiki" -> R.string.play_rules_futoshiki
    "path" -> R.string.play_rules_path
    "killersudoku" -> R.string.play_rules_killersudoku
    "arrows" -> R.string.play_rules_arrows
    "coloursort" -> R.string.play_rules_coloursort
    "mosaic" -> R.string.play_rules_mosaic
    "klondike" -> R.string.play_rules_klondike
    "tactics" -> R.string.play_rules_tactics
    "spider" -> R.string.play_rules_spider
    "freecell" -> R.string.play_rules_freecell
    "nutsbolts" -> R.string.play_rules_nutsbolts
    "minesweeper" -> R.string.play_rules_minesweeper
    "mazepaint" -> R.string.play_rules_mazepaint
    "blockescape" -> R.string.play_rules_blockescape
    "numbermerge" -> R.string.play_rules_numbermerge
    "yatzy" -> R.string.play_rules_yatzy
    "sliding" -> R.string.play_rules_sliding
    "memory" -> R.string.play_rules_memory
    "shikaku" -> R.string.play_rules_shikaku
    else -> R.string.play_rules_minisudoku
}
