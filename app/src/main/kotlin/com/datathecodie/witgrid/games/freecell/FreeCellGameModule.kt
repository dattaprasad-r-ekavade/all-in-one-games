package com.datathecodie.witgrid.games.freecell

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** FreeCell bank behaviour and its card table. */
object FreeCellGameModule : PlayGameModule<FreeCellPuzzle, FreeCellState, CardMove> by EnginePlayGameModule(
    engine = FreeCellEngine,
    puzzleOf = FreeCellState::puzzle,
    category = GameCategory.CARDS,
    intro = Intro.definition,
    interstitialRule = { 1 },
) {
    @Composable
    override fun Board(
        state: FreeCellState,
        onAction: (CardMove) -> Unit,
        onUndo: () -> Unit,
    ) {
        FreeCellBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
