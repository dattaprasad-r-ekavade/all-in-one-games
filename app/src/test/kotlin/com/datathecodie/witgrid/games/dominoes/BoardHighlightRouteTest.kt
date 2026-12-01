package com.datathecodie.witgrid.games.dominoes

import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoPlacement
import com.datathecodie.witgrid.engine.dominoes.DominoTile

class BoardHighlightRouteTest {
    @Test
    fun computerMoveIsTheActionRoutedToTheBoardHighlight() {
        val computerMove = Any()

        assertSame(computerMove, resolveComputerHighlight(Any(), computerMove))
    }

    @Test
    fun highlightsTheDominoAddedAtTheComputerChosenEnd() {
        val tile = DominoTile(1, 4)
        val chain = listOf(DominoPlacement(tile, 4, 1), DominoPlacement(DominoTile(1, 2), 1, 2))

        assertEquals(0, dominoComputerHighlightIndex(chain, DominoesAction.Place(tile, DominoEnd.LEFT)))
        assertEquals(1, dominoComputerHighlightIndex(chain, DominoesAction.Place(chain.last().tile, DominoEnd.RIGHT)))
    }
}
