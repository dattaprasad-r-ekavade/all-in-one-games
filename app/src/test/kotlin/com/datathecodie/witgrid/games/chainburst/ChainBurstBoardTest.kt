package com.datathecodie.witgrid.games.chainburst

import com.datathecodie.witgrid.engine.chainburst.ChainBurstEngine
import com.datathecodie.witgrid.engine.chainburst.ChainBurstMatch
import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChainBurstBoardTest {
    @Test
    fun displayedOrbsNeverExceedTheCellCriticalMass() {
        assertEquals(2, chainBurstDisplayedOrbCount(cell = 0, orbCount = 5))
        assertEquals(3, chainBurstDisplayedOrbCount(cell = 1, orbCount = 3))
        assertEquals(1, chainBurstDisplayedOrbCount(cell = 1, orbCount = 1))
        assertEquals(0, chainBurstDisplayedOrbCount(cell = 1, orbCount = -1))
    }

    @Test
    fun legalTapCanPlayFixtureToWinAndInvalidTapDoesNothing() {
        val match = ChainBurstMatch(seed = 17L, strength = Pack.EASY)
        val owners = MutableList(ChainBurstRules.CELL_COUNT) { 0 }
        val orbs = MutableList(ChainBurstRules.CELL_COUNT) { 0 }
        owners[0] = ChainBurstRules.HUMAN_PLAYER_ID
        orbs[0] = 1
        owners[1] = ChainBurstRules.COMPUTER_PLAYER_ID
        orbs[1] = 1
        val fixture = ChainBurstState(
            match = match,
            owners = owners,
            orbs = orbs,
            turnPlayerId = ChainBurstRules.HUMAN_PLAYER_ID,
            moveCount = 2,
        )

        assertEquals(
            ChainBurstCellAccessibility(ChainBurstCellOwner.HUMAN, 1),
            chainBurstCellAccessibility(fixture, 0),
        )
        assertEquals(
            ChainBurstCellAccessibility(ChainBurstCellOwner.COMPUTER, 1),
            chainBurstCellAccessibility(fixture, 1),
        )
        assertEquals(
            ChainBurstCellAccessibility(ChainBurstCellOwner.EMPTY, 0),
            chainBurstCellAccessibility(fixture, 2),
        )
        assertNull(chainBurstActionForTap(fixture, 1, enabled = true))
        assertNull(chainBurstActionForTap(fixture, 0, enabled = false))
        val action = chainBurstActionForTap(fixture, 0, enabled = true)
        assertEquals(Place(0), action)

        val result = ChainBurstEngine.applyAction(fixture, requireNotNull(action))
        assertEquals(MatchOutcome.WIN, ChainBurstEngine.outcome(result))
        assertTrue(ChainBurstEngine.legalActions(result).isEmpty())
        assertNull(chainBurstActionForTap(result, 2, enabled = true))
        assertSame(ChainBurstEngine, ChainBurstGameModule.engine)
        assertEquals("chainburst", ChainBurstGameModule.id)
        assertThrows(IllegalArgumentException::class.java) {
            chainBurstCellAccessibility(fixture, ChainBurstRules.CELL_COUNT)
        }
    }
}
