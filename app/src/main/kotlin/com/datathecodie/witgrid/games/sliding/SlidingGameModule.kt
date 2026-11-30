package com.datathecodie.witgrid.games.sliding

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingPuzzle
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Sliding Puzzle bank behaviour and its numbered-tile board. */
object SlidingGameModule : PlayGameModule<SlidingPuzzle, SlidingState, SlideTile> by EnginePlayGameModule(
    engine = SlidingEngine,
    puzzleOf = SlidingState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: SlidingState,
        onAction: (SlideTile) -> Unit,
        onUndo: () -> Unit,
    ) {
        SlidingBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
