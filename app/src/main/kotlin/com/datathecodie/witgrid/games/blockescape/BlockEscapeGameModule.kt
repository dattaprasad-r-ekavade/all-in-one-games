package com.datathecodie.witgrid.games.blockescape

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Block Escape bank behaviour and its sliding-block board. */
object BlockEscapeGameModule : PlayGameModule<BlockEscapePuzzle, BlockEscapeState, SlideBlock> by EnginePlayGameModule(
    engine = BlockEscapeEngine,
    puzzleOf = BlockEscapeState::puzzle,
    intro = Intro.definition,
    category = GameCategory.SORT_AND_MOVE,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: BlockEscapeState,
        onAction: (SlideBlock) -> Unit,
        onUndo: () -> Unit,
    ) {
        BlockEscapeBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
