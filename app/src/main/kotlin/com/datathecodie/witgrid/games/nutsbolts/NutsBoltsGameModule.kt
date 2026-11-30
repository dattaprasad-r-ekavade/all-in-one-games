package com.datathecodie.witgrid.games.nutsbolts

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Nuts & Bolts bank behaviour and its code-drawn bolt board. */
object NutsBoltsGameModule : PlayGameModule<NutsBoltsPuzzle, NutsBoltsState, NutsBoltsAction> by EnginePlayGameModule(
    engine = NutsBoltsEngine,
    puzzleOf = NutsBoltsState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(state: NutsBoltsState, onAction: (NutsBoltsAction) -> Unit, onUndo: () -> Unit) {
        NutsBoltsBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
