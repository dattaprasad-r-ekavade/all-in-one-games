package com.datathecodie.witgrid.games.hangman

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/** Secret Word bank behaviour and its letter board. */
object HangmanGameModule : PlayGameModule<HangmanPuzzle, HangmanState, HangmanAction> by EnginePlayGameModule(
    engine = HangmanEngine,
    puzzleOf = HangmanState::puzzle,
    intro = Intro.definition,
    category = GameCategory.LOGIC,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: HangmanState,
        onAction: (HangmanAction) -> Unit,
        onUndo: () -> Unit,
    ) {
        HangmanBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
