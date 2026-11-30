package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** App board for a seeded Number Merge level. */
object NumberMergeGameModule : PlayGameModule<NumberMergePuzzle, NumberMergeState, NumberMergeAction> by EnginePlayGameModule(
    engine = NumberMergeEngine,
    puzzleOf = NumberMergeState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 1 },
) {
    @Composable
    override fun Board(
        state: NumberMergeState,
        onAction: (NumberMergeAction) -> Unit,
        onUndo: () -> Unit,
    ) {
        NumberMergeBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
