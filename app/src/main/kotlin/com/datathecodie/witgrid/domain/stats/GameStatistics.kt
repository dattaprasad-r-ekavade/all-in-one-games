package com.datathecodie.witgrid.domain.stats

import com.datathecodie.witgrid.data.progress.DailyPuzzleCompletion
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.play.restoreMatch
import com.datathecodie.witgrid.play.savedMatchRef

data class GameStatistics(
    val gameId: String,
    val solvedRegularLevels: Int,
    val dailyCompletions: Int,
    val bestTimeMillis: Long?,
    val averageBestTimeMillis: Long?,
    val matchStatistics: MatchStatistics? = null,
)

data class MatchStatistics(val wins: Int, val losses: Long, val draws: Int)

/** Calculates distinct regular-level results and date-specific daily completions for one game. */
class StatisticsCalculator {
    fun <P : Any, S : Any, A : Any> calculateMatch(
        module: MatchGameModule<P, S, A>,
        levelProgress: List<LevelProgress>,
    ): GameStatistics {
        val positions = levelProgress.asSequence().mapNotNull { saved ->
            val ref = module.savedMatchRef(saved) ?: return@mapNotNull null
            module.restoreMatch(ref, saved)?.let { ref.levelId to it }
        }.distinctBy { (levelId, _) -> levelId }

        var wins = 0
        var losses = 0L
        var draws = 0
        for ((_, position) in positions) {
            losses += position.losses
            when (module.engine.outcome(position.state)) {
                MatchOutcome.WIN -> wins++
                MatchOutcome.DRAW -> draws++
                MatchOutcome.LOSS, MatchOutcome.ONGOING -> Unit
            }
        }
        return GameStatistics(module.id, 0, 0, null, null, MatchStatistics(wins, losses, draws))
    }

    fun calculate(
        gameId: String,
        regularLevelIds: Set<String>,
        levelProgress: List<LevelProgress>,
        dailyCompletions: List<DailyPuzzleCompletion>,
    ): GameStatistics {
        require(gameId.isNotBlank()) { "Game ID must not be blank" }

        val completedRegularLevels = levelProgress
            .asSequence()
            .filter { progress ->
                progress.gameId == gameId &&
                    progress.levelId in regularLevelIds &&
                    progress.completed
            }
            .distinctBy(LevelProgress::levelId)
            .toList()
        val bestTimes = completedRegularLevels.mapNotNull(LevelProgress::bestTimeMillis)
        val completedDailyDates = dailyCompletions
            .asSequence()
            .filter { completion -> completion.gameId == gameId }
            .map(DailyPuzzleCompletion::dateEpochDay)
            .distinct()
            .count()

        return GameStatistics(
            gameId = gameId,
            solvedRegularLevels = completedRegularLevels.size,
            dailyCompletions = completedDailyDates,
            bestTimeMillis = bestTimes.minOrNull(),
            averageBestTimeMillis = bestTimes.takeIf(List<Long>::isNotEmpty)
                ?.let { times -> times.sum() / times.size },
        )
    }
}
