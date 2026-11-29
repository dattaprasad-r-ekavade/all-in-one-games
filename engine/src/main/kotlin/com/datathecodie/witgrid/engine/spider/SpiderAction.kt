package com.datathecodie.witgrid.engine.spider

/**
 * Family B player actions for Spider Solitaire.
 */
sealed interface SpiderAction {
    /**
     * Move a same-suit descending face-up run from [fromColumn] (0..9) to [toColumn] (0..9).
     * [cardIndex] is the index of the start card of the run in [fromColumn].
     * If omitted or -1, moves just the top card of [fromColumn].
     */
    data class CardMove(
        val fromColumn: Int,
        val cardIndex: Int = -1,
        val toColumn: Int,
    ) : SpiderAction

    /** Deal one face-up card from stock onto each of the 10 tableau columns. */
    data object DealRow : SpiderAction
}
