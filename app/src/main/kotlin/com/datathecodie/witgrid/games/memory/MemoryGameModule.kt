package com.datathecodie.witgrid.games.memory

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Memory Pairs bank behaviour and its card board. */
object MemoryGameModule : PlayGameModule<MemoryPuzzle, MemoryState, Flip> by EnginePlayGameModule(
    engine = MemoryEngine,
    puzzleOf = MemoryState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: MemoryState,
        onAction: (Flip) -> Unit,
        onUndo: () -> Unit,
    ) {
        MemoryBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
