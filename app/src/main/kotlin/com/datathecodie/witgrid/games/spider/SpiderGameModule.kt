package com.datathecodie.witgrid.games.spider

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

object SpiderGameModule : PlayGameModule<SpiderPuzzle, SpiderState, SpiderAction> by EnginePlayGameModule(
    engine = SpiderEngine,
    puzzleOf = SpiderState::puzzle,
    intro = Intro.definition,
    category = GameCategory.CARDS,
    interstitialRule = { 1 },
) {
    @Composable
    override fun Board(
        state: SpiderState,
        onAction: (SpiderAction) -> Unit,
        onUndo: () -> Unit,
    ) {
        SpiderBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
