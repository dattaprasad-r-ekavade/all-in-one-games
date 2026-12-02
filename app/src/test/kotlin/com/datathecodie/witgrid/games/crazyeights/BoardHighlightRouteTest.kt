package com.datathecodie.witgrid.games.crazyeights

import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class BoardHighlightRouteTest {
    @Test
    fun computerMoveIsTheActionRoutedToTheBoardHighlight() {
        val computerMove = Any()

        assertSame(computerMove, resolveComputerHighlight(Any(), computerMove))
    }
}
