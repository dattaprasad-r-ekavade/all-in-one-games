package com.datathecodie.witgrid.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.DailyPuzzleCompletionRepository
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.domain.stats.GameStatistics
import com.datathecodie.witgrid.domain.stats.StatisticsViewModel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.gameNameResourceId
import com.datathecodie.witgrid.ui.components.WitgridCard
import com.datathecodie.witgrid.ui.layout.AdaptiveScreen
import com.datathecodie.witgrid.ui.theme.fitSingleLine

@Composable
fun StatisticsScreenRoute(
    gameIds: List<String>,
    levelRefsByGame: Map<String, List<LevelRef>>,
    progressRepository: GameProgressSummaryRepository,
    dailyPuzzleCompletionRepository: DailyPuzzleCompletionRepository,
) {
    val regularLevelIdsByGame = remember(levelRefsByGame) {
        levelRefsByGame.mapValues { (_, refs) ->
            refs.asSequence()
                .filterNot { it.isIntro || it.daily }
                .map(LevelRef::levelId)
                .toSet()
        }
    }
    val viewModel = remember(
        gameIds,
        regularLevelIdsByGame,
        progressRepository,
        dailyPuzzleCompletionRepository,
    ) {
        StatisticsViewModel(
            gameIds = gameIds,
            regularLevelIdsByGame = regularLevelIdsByGame,
            progressRepository = progressRepository,
            dailyPuzzleCompletionRepository = dailyPuzzleCompletionRepository,
        )
    }
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }

    StatisticsScreen(
        isLoading = state.isLoading,
        games = state.games,
    )
}

@Composable
fun StatisticsScreen(
    isLoading: Boolean,
    games: List<GameStatistics>,
) {
    AdaptiveScreen {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                games.forEach { game ->
                    GameStatisticsCard(game)
                }
            }
        }
    }
}

@Composable
private fun GameStatisticsCard(game: GameStatistics) {
    val visibleStatistics = visibleStatistics(game)
    if (visibleStatistics.isEmpty()) return

    WitgridCard(modifier = Modifier.fillMaxWidth()) {
        val name = MatchRegistry.find(game.gameId)?.nameResourceId ?: gameNameResource(game.gameId)
        Text(stringResource(name), style = MaterialTheme.typography.titleLarge)
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = statisticsColumnCount(maxWidth.value, fontScale)
            val match = game.matchStatistics
            val statistics = visibleStatistics.map { kind ->
                when (kind) {
                    StatisticKind.WINS -> stringResource(R.string.stats_wins_count, match!!.wins) to stringResource(R.string.match_stats_wins)
                    StatisticKind.LOSSES -> stringResource(R.string.stats_losses_count, match!!.losses) to stringResource(R.string.match_stats_losses)
                    StatisticKind.DRAWS -> stringResource(R.string.stats_draws_count, match!!.draws) to stringResource(R.string.match_stats_draws)
                    StatisticKind.SOLVED -> stringResource(R.string.stats_solved_count, game.solvedRegularLevels) to stringResource(R.string.stats_solved_label)
                    StatisticKind.DAILY -> stringResource(R.string.stats_daily_count, game.dailyCompletions) to stringResource(R.string.stats_daily_label)
                    StatisticKind.BEST_TIME -> formatDuration(game.bestTimeMillis!!) to stringResource(R.string.result_best_label)
                    StatisticKind.AVERAGE_TIME -> formatDuration(game.averageBestTimeMillis!!) to stringResource(R.string.stats_average_label)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                statistics.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (value, label) ->
                            CompactStatTile(value, label, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatTile(value: String, label: String, modifier: Modifier = Modifier) {
    WitgridCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
        val valueStyle = MaterialTheme.typography.titleMedium
        Text(value, style = valueStyle, maxLines = 1, autoSize = valueStyle.fitSingleLine())
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun statisticsColumnCount(availableWidthDp: Float, fontScale: Float): Int =
    if (availableWidthDp / fontScale >= MIN_STATISTICS_COLUMN_WIDTH_DP) 2 else 1

internal enum class StatisticKind {
    WINS,
    LOSSES,
    DRAWS,
    SOLVED,
    DAILY,
    BEST_TIME,
    AVERAGE_TIME,
}

internal fun visibleStatistics(game: GameStatistics): List<StatisticKind> = game.matchStatistics?.let { match ->
    buildList {
        if (match.wins > 0) add(StatisticKind.WINS)
        if (match.losses > 0) add(StatisticKind.LOSSES)
        if (match.draws > 0) add(StatisticKind.DRAWS)
    }
} ?: buildList {
    if (game.solvedRegularLevels > 0) add(StatisticKind.SOLVED)
    if (game.dailyCompletions > 0) add(StatisticKind.DAILY)
    if (game.bestTimeMillis != null) add(StatisticKind.BEST_TIME)
    if (game.averageBestTimeMillis != null) add(StatisticKind.AVERAGE_TIME)
}

@Composable
private fun formatDuration(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / MILLIS_PER_SECOND
    val seconds = (totalSeconds % SECONDS_PER_MINUTE).toInt()
    val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
    return if (totalMinutes >= MINUTES_PER_HOUR) {
        stringResource(
            R.string.stats_duration_hours_minutes_seconds,
            totalMinutes / MINUTES_PER_HOUR,
            totalMinutes % MINUTES_PER_HOUR,
            seconds,
        )
    } else {
        stringResource(R.string.stats_duration_minutes_seconds, totalMinutes, seconds)
    }
}

private fun gameNameResource(gameId: String): Int = gameNameResourceId(gameId)

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
private const val MIN_STATISTICS_COLUMN_WIDTH_DP = 220f
