package com.datathecodie.witgrid.ui.screens.result

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.play.restoreMatch

internal class MatchFinish(
    val outcome: MatchOutcome,
    val thumbnail: @Composable (Modifier) -> Unit,
)

internal fun <P : Any, S : Any, A : Any> MatchGameModule<P, S, A>.loadMatchFinish(
    ref: LevelRef,
    progress: LevelProgress,
): MatchFinish? {
    val state = restoreMatch(ref, progress)?.state ?: return null
    val outcome = engine.outcome(state)
    if (outcome == MatchOutcome.ONGOING) return null
    return MatchFinish(outcome) { modifier -> Thumbnail(state, modifier) }
}

internal fun matchOutcomeResource(outcome: MatchOutcome?): Int = when (outcome) {
    MatchOutcome.WIN -> R.string.match_won
    MatchOutcome.LOSS -> R.string.match_lost
    MatchOutcome.DRAW -> R.string.match_draw
    null, MatchOutcome.ONGOING -> R.string.match_result
}
