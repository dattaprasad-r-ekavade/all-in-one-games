package com.datathecodie.witgrid.games.shikaku

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.shikaku.ShikakuEngine
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.games.EngineGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameModule

object ShikakuGameModule : GameModule<ShikakuPuzzle, ShikakuState> by EngineGameModule(
    engine = ShikakuEngine,
    puzzleOf = ShikakuState::puzzle,
    intro = Intro.definition,
    category = GameCategory.LOGIC,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: ShikakuState,
        onMoves: (List<Move>) -> Unit,
        onUndo: () -> Unit,
    ) {
        ShikakuBoard(state = state, onMoves = onMoves, onUndo = onUndo)
    }
}
