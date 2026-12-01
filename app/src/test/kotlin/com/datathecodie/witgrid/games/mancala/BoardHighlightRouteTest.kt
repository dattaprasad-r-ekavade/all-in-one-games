package com.datathecodie.witgrid.games.mancala

import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import org.junit.jupiter.api.Assertions.assertEquals

class BoardHighlightRouteTest {
    @Test
    fun computerMoveIsTheActionRoutedToTheBoardHighlight() {
        val computerMove = Any()

        assertSame(computerMove, resolveComputerHighlight(Any(), computerMove))
    }

    @Test
    fun computerPitHighlightStaysOnTheComputerSideAfterItsTurnChanges() {
        assertEquals(11, mancalaComputerPitBoardIndex(MancalaAction(4)))
    }
}
