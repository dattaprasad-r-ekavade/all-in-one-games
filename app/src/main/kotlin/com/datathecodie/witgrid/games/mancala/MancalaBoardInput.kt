package com.datathecodie.witgrid.games.mancala

import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.engine.mancala.MancalaState

/** Maps a visible pit position to the acting side's relative sow action. */
internal object MancalaBoardInput {
    fun actionForPit(state: MancalaState, boardIndex: Int, enabled: Boolean): MancalaAction? {
        require(boardIndex in 0 until MancalaRules.BOARD_SIZE) { "Pit index is outside the board" }
        if (!enabled || MancalaRules.isTerminal(state)) return null

        val firstPit = if (state.sideToMove == 0) 0 else 7
        val lastPit = firstPit + MancalaRules.PIT_COUNT - 1
        if (boardIndex !in firstPit..lastPit || state.seeds[boardIndex] == 0) return null
        return MancalaAction(boardIndex - firstPit)
    }
}
