package com.datathecodie.witgrid.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.analytics.AnalyticsEvent
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.billing.BillingUiState
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.settings.StreakData
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.gameNameResourceId
import com.datathecodie.witgrid.ui.components.BannerSlot
import com.datathecodie.witgrid.ui.components.Chip
import com.datathecodie.witgrid.ui.components.WholeWordText
import com.datathecodie.witgrid.ui.components.WitgridCard
import com.datathecodie.witgrid.ui.layout.AdaptiveScreen
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import kotlinx.coroutines.delay

internal data class DailySummary(val done: Int, val total: Int, val firstUnfinished: String?)

internal fun dailySummary(dailyGameIds: List<String>, completedIds: Set<String>): DailySummary =
    DailySummary(
        done = dailyGameIds.count { it in completedIds },
        total = dailyGameIds.size,
        firstUnfinished = dailyGameIds.firstOrNull { it !in completedIds },
    )

internal fun shouldShowHomeStreak(currentDays: Int): Boolean = currentDays > 0

@Composable
fun HomeScreenRoute(
    gameIds: List<String>,
    levelRefsByGame: Map<String, List<LevelRef>>,
    progressRepository: GameProgressSummaryRepository,
    streak: StreakData,
    completedDailyGameIds: Set<String>,
    onSelectGame: (String) -> Unit,
    onPlayDaily: (String) -> Unit,
    premiumEnabled: Boolean = false,
    billingState: BillingUiState = BillingUiState(),
    onPurchasePremium: () -> Unit = {},
    startupDataReady: Boolean = true,
) {
    val viewModel = remember(gameIds, levelRefsByGame, progressRepository) {
        HomeViewModel(gameIds, levelRefsByGame, progressRepository)
    }
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    val timedOut by produceState(false, viewModel) {
        delay(HOME_STARTUP_TIMEOUT_MILLIS)
        value = true
    }
    val liveState = state.takeUnless { it.isLoading }
    LaunchedEffect(liveState) { liveState?.let { LastShownHomeState.value = it } }
    // Ready is decided in composition (no effect), so returning to Home never shows a blank frame;
    // while a fresh view model reloads, the last Home the player saw stays on screen.
    val homeState = when {
        isHomeStartupReady(dataReady = startupDataReady && liveState != null, timeoutElapsed = false) -> liveState
        LastShownHomeState.value != null -> LastShownHomeState.value
        timedOut -> liveState ?: HomeUiState(games = gameIds.distinct().map { HomeGameProgress(it, null) })
        else -> null
    }
    if (homeState == null) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        )
    } else {
        HomeScreen(homeState, streak, completedDailyGameIds, onSelectGame, onPlayDaily,
            premiumEnabled, billingState, onPurchasePremium)
    }
}

private const val HOME_STARTUP_TIMEOUT_MILLIS = 1_500L

/** Last loaded Home, kept for the process so a return to Home draws at once (FIX2). */
private object LastShownHomeState {
    var value: HomeUiState? = null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    streak: StreakData = StreakData(),
    completedDailyGameIds: Set<String> = emptySet(),
    onSelectGame: (String) -> Unit,
    onPlayDaily: (String) -> Unit,
    premiumEnabled: Boolean = false,
    billingState: BillingUiState = BillingUiState(),
    onPurchasePremium: () -> Unit = {},
) {
    var showPremiumOffer by rememberSaveable { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext as? WitgridApp
    var showDailySheet by rememberSaveable { mutableStateOf(false) }
    if (showPremiumOffer) {
        LaunchedEffect(showPremiumOffer) { app?.analytics?.log(AnalyticsEvent.PremiumOfferShown("home")) }
        PremiumOfferDialog(premiumEnabled, billingState, onPurchasePremium, { showPremiumOffer = false })
    }
    if (showDailySheet) {
        ModalBottomSheet(onDismissRequest = { showDailySheet = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.dailyGames.forEach { game ->
                    val completed = game.gameId in completedDailyGameIds
                    val gameName = stringResource(gameNameResource(game.gameId))
                    val statusLabel = stringResource(
                        if (completed) R.string.home_daily_done_accessibility else R.string.home_daily_ready_accessibility,
                        gameName,
                    )
                    val colors = WitgridTheme.colors
                    Surface(
                        onClick = {
                            showDailySheet = false
                            onPlayDaily(game.gameId)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .semantics(mergeDescendants = true) { contentDescription = statusLabel },
                        shape = RoundedCornerShape(50),
                        color = if (completed) colors.accentSoft else colors.card,
                        contentColor = if (completed) colors.accent else colors.mutedInk,
                        border = BorderStroke(1.dp, colors.cardEdge),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(if (completed) R.drawable.ic_done else R.drawable.ic_todo),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (completed) colors.accent else colors.mutedInk,
                            )
                            Text(
                                stringResource(if (completed) R.string.home_daily_done else R.string.home_daily_ready, gameName),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }

    val configuration = LocalConfiguration.current
    val gridColumns = homeGridColumns(
        contentWidthDp = minOf(configuration.screenWidthDp.toFloat(), HOME_MAX_CONTENT_WIDTH.value) - 32f,
        fontScale = LocalDensity.current.fontScale,
    )
    AdaptiveScreen(maxContentWidth = HOME_MAX_CONTENT_WIDTH) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DailyPuzzleRow(
                    dailyGameIds = state.dailyGames.map { it.gameId },
                    completedIds = completedDailyGameIds,
                    streak = streak,
                    onOpenList = { showDailySheet = true },
                    onPlayDaily = onPlayDaily,
                )
                state.games.chunked(gridColumns).forEach { rowGames ->
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowGames.forEach { game ->
                            GameTile(game, Modifier.weight(1f).fillMaxHeight(), onSelectGame)
                        }
                        repeat(gridColumns - rowGames.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                WitgridCard(
                    Modifier.fillMaxWidth(),
                    onClick = { showPremiumOffer = true },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PremiumCrownIcon()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.home_premium_row), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(if (premiumEnabled) R.string.premium_owned else R.string.home_premium_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WitgridTheme.colors.mutedInk,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).rotate(
                                if (LocalLayoutDirection.current == LayoutDirection.Ltr) 180f else 0f,
                            ),
                            tint = WitgridTheme.colors.mutedInk,
                        )
                    }
                }
            }
            BannerSlot(premiumEnabled = premiumEnabled)
        }
    }
}

@Composable
private fun DailyPuzzleRow(
    dailyGameIds: List<String>,
    completedIds: Set<String>,
    streak: StreakData,
    onOpenList: () -> Unit,
    onPlayDaily: (String) -> Unit,
) {
    val summary = dailySummary(dailyGameIds, completedIds)
    val label = stringResource(R.string.home_daily_puzzles)
    WitgridCard(
        Modifier.fillMaxWidth(),
        onClick = onOpenList,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val stack = shouldStackDailySummary(maxWidth.value, LocalDensity.current.fontScale)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    if (stack) Modifier.fillMaxWidth() else Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        pluralStringResource(R.plurals.home_daily_progress, summary.total, summary.done, summary.total),
                        style = MaterialTheme.typography.bodySmall,
                        color = WitgridTheme.colors.mutedInk,
                    )
                }
                if (shouldShowHomeStreak(streak.currentDays)) {
                    Chip(pluralStringResource(R.plurals.home_streak_days, streak.currentDays, streak.currentDays), highlighted = true)
                }
                if (summary.firstUnfinished != null) {
                    Surface(
                        onClick = { onPlayDaily(summary.firstUnfinished) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = WitgridTheme.colors.accent,
                        contentColor = WitgridTheme.colors.onAccent,
                    ) {
                        Text(stringResource(R.string.home_play), Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_done),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = WitgridTheme.colors.accent,
                        )
                        Text(stringResource(R.string.home_daily_all_done), style = MaterialTheme.typography.labelMedium,
                            color = WitgridTheme.colors.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameTile(game: HomeGameProgress, modifier: Modifier, onSelectGame: (String) -> Unit) {
    val name = stringResource(gameNameResource(game.gameId))
    val accessibleName = stringResource(R.string.home_game_accessibility, name)
    WitgridCard(
        modifier.semantics { contentDescription = accessibleName },
        onClick = { onSelectGame(game.gameId) },
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            GameBoardPreview(
                game.gameId,
                Modifier.fillMaxWidth().aspectRatio(1f).clip(
                    RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp),
                ),
            )
            WholeWordText(
                name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 9.dp, top = 8.dp, end = 9.dp, bottom = 8.dp),
                minLines = 2,
            )
        }
    }
}

// Two columns on phones; wide windows (tablets, landscape) get more, smaller tiles instead of two huge ones.
// Large text counts as less width so names still fit.
internal fun homeGridColumns(contentWidthDp: Float, fontScale: Float): Int {
    val effectiveWidth = contentWidthDp / fontScale.coerceAtLeast(1f)
    return when {
        effectiveWidth < 560f -> 2
        effectiveWidth < 800f -> 3
        else -> 4
    }
}

private val HOME_MAX_CONTENT_WIDTH = 1040.dp

internal fun shouldStackDailySummary(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp / fontScale < 260f

@Composable
private fun PremiumCrownIcon() {
    val color = WitgridTheme.colors.ink
    Canvas(Modifier.size(24.dp)) {
        val crown = Path().apply {
            moveTo(size.width * 0.13f, size.height * 0.34f)
            lineTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.43f, size.height * 0.28f)
            lineTo(size.width * 0.52f, size.height * 0.52f)
            lineTo(size.width * 0.76f, size.height * 0.30f)
            lineTo(size.width * 0.88f, size.height * 0.76f)
            lineTo(size.width * 0.14f, size.height * 0.76f)
            close()
        }
        drawPath(crown, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.88f),
            androidx.compose.ui.geometry.Offset(size.width * 0.87f, size.height * 0.88f),
            2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

internal fun gameNameResource(gameId: String): Int = gameNameResourceId(gameId)

internal fun packNameResource(pack: Pack): Int = when (pack) {
    Pack.EASY -> R.string.pack_easy
    Pack.MEDIUM -> R.string.pack_medium
    Pack.HARD -> R.string.pack_hard
    Pack.EXPERT -> R.string.pack_expert
}
