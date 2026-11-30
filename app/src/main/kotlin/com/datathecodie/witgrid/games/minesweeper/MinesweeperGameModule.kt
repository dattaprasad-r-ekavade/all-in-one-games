package com.datathecodie.witgrid.games.minesweeper

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperPuzzle
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Minesweeper play rules and code-drawn rectangular board. */
object MinesweeperGameModule : PlayGameModule<MinesweeperPuzzle, MinesweeperState, MinesweeperAction> by EnginePlayGameModule(
    engine = MinesweeperEngine,
    puzzleOf = MinesweeperState::puzzle,
    intro = Intro.definition,
    category = GameCategory.LOGIC,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: MinesweeperState,
        onAction: (MinesweeperAction) -> Unit,
        onUndo: () -> Unit,
    ) {
        MinesweeperBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
