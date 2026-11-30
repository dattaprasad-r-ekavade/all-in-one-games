package com.datathecodie.witgrid.engine.yatzy

/** Actions in a turn: reroll dice not selected by the five-bit keep mask, or score a category. */
sealed interface YatzyAction {
    data class Roll(val keepMask: Int) : YatzyAction

    data class Score(val category: YatzyCategory) : YatzyAction
}
