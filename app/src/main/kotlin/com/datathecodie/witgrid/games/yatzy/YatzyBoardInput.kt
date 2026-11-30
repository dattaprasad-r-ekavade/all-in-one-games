package com.datathecodie.witgrid.games.yatzy

import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyRules
import com.datathecodie.witgrid.engine.yatzy.YatzyState

/** Small, deterministic board transitions that can also be exercised without Compose. */
internal object YatzyBoardInput {
    fun toggleKeptDie(keepMask: Int, dieIndex: Int): Int {
        require(dieIndex in 0 until YatzyState.DICE_COUNT) { "Die index is outside the five-die row" }
        return keepMask xor (1 shl dieIndex)
    }

    fun scoreAction(state: YatzyState, category: YatzyCategory): YatzyAction.Score? =
        if (state.scores[category.ordinal] == null) YatzyAction.Score(category) else null

    /** False once the turn has no roll left, including after the third roll of a normal turn. */
    fun canKeepDice(state: YatzyState): Boolean {
        if (state.scores.all { it != null }) return false
        val ceiling = YatzyRules.rollCeiling(state.rollsUsed, state.continued)
        return state.rollsUsed < ceiling
    }

    fun promptsToScore(state: YatzyState): Boolean =
        state.scores.any { it == null } && !canKeepDice(state)
}
