package com.datathecodie.witgrid.engine.freecell

/**
 * Family B player actions for FreeCell.
 */
sealed interface CardMove {
    /**
     * Move a face-up alternating run from [fromColumn] to [toColumn].
     * [cardIndex] is the start index of the run in [fromColumn]; `-1` moves only the top card.
     */
    data class TableauToTableau(
        val fromColumn: Int,
        val cardIndex: Int = -1,
        val toColumn: Int,
    ) : CardMove

    /** Move the top card of [fromColumn] into empty free cell [freeCellIndex] (0..3). */
    data class TableauToFreeCell(
        val fromColumn: Int,
        val freeCellIndex: Int,
    ) : CardMove

    /** Move the top card of [fromColumn] onto its suit foundation. */
    data class TableauToFoundation(
        val fromColumn: Int,
    ) : CardMove

    /** Move the card in free cell [freeCellIndex] (0..3) onto tableau column [toColumn]. */
    data class FreeCellToTableau(
        val freeCellIndex: Int,
        val toColumn: Int,
    ) : CardMove

    /** Move the card in free cell [freeCellIndex] (0..3) onto its suit foundation. */
    data class FreeCellToFoundation(
        val freeCellIndex: Int,
    ) : CardMove

    /** Move the card in free cell [fromIndex] (0..3) into empty free cell [toIndex] (0..3). */
    data class FreeCellToFreeCell(
        val fromIndex: Int,
        val toIndex: Int,
    ) : CardMove
}
