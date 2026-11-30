package com.datathecodie.witgrid.games.yatzy

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

object YatzyGameModule : PlayGameModule<YatzyPuzzle, YatzyState, YatzyAction> by EnginePlayGameModule(
    engine = YatzyEngine,
    puzzleOf = YatzyState::puzzle,
    intro = Intro.definition,
    category = GameCategory.BOARD,
    interstitialRule = { 1 },
) {
    @Composable
    override fun Board(
        state: YatzyState,
        onAction: (YatzyAction) -> Unit,
        onUndo: () -> Unit,
    ) {
        YatzyBoard(state = state, onAction = onAction)
    }
}
