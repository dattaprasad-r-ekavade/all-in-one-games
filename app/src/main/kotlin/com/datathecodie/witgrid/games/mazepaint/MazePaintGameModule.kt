package com.datathecodie.witgrid.games.mazepaint

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.engine.mazepaint.Roll
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Maze Paint bank behaviour and its swipe-controlled board. */
object MazePaintGameModule : PlayGameModule<MazePaintPuzzle, MazePaintState, Roll> by EnginePlayGameModule(
    engine = MazePaintEngine,
    puzzleOf = MazePaintState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: MazePaintState,
        onAction: (Roll) -> Unit,
        onUndo: () -> Unit,
    ) {
        MazePaintBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
