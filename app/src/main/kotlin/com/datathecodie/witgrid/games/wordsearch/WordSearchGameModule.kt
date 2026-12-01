package com.datathecodie.witgrid.games.wordsearch

import androidx.compose.runtime.Composable
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.PlayGameModule

/**
 * Word Search bank behaviour and its letter board.
 * Section 17.5 does not name an ad interval. Other Family B solo lanes use every second level.
 */
object WordSearchGameModule : PlayGameModule<WordSearchPuzzle, WordSearchState, Select> by EnginePlayGameModule(
    engine = WordSearchEngine,
    puzzleOf = WordSearchState::puzzle,
    intro = Intro.definition,
    category = GameCategory.LOGIC,
    interstitialRule = { 2 },
) {
    @Composable
    override fun Board(
        state: WordSearchState,
        onAction: (Select) -> Unit,
        onUndo: () -> Unit,
    ) {
        WordSearchBoard(state = state, onAction = onAction, onUndo = onUndo)
    }
}
