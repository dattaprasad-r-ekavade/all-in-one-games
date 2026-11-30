package com.datathecodie.witgrid.games.freecell

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.games.cards.cardMoveDurationMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellBoardLayoutTest {
    @Test
    fun eightColumnsFitAndTopRowHitsMapToFreeCellsAndFoundations() {
        val metrics = FreeCellBoardLayout.calculate(360f, 640f, tallestTableau = 7)
        assertEquals(8, metrics.columnCount)
        assertTrue(metrics.contentWidthDp <= 360.05f)

        val state = FreeCellState(
            puzzle = FreeCellPuzzle("fc-layout", Pack.EASY, "fixture", 3L),
            tableau = List(8) { emptyList() },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { emptyList() },
        )
        val firstCell = FreeCellBoardLayout.hitAt(metrics.cardWidthDp / 2, 10f, state, metrics, false)
        val heartsSlotLeft = (6 * (metrics.cardWidthDp + metrics.columnGapDp)) + 1f
        val heartsFoundation = FreeCellBoardLayout.hitAt(heartsSlotLeft, 10f, state, metrics, false)
        assertEquals(FreeCellHit.FreeCell(0), firstCell)
        assertEquals(FreeCellHit.Foundation(Suit.HEARTS), heartsFoundation)
        assertEquals(0, cardMoveDurationMillis(reduceMotion = true))
        assertEquals(0, freeCellPileMotionMillis(reduceMotion = true))
        assertEquals(cardMoveDurationMillis(false), freeCellPileMotionMillis(reduceMotion = false))
    }
}
