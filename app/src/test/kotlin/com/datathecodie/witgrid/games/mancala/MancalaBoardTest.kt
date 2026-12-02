package com.datathecodie.witgrid.games.mancala

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaMatch
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.engine.mancala.MancalaState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MancalaBoardTest {
    @Test
    fun storeOwnershipNamesThePlayerAndComputerSides() {
        assertEquals(MancalaStoreOwner.COMPUTER, mancalaStoreOwner(MancalaRules.NORTH_STORE))
        assertEquals(MancalaStoreOwner.YOU, mancalaStoreOwner(MancalaRules.SOUTH_STORE))
    }

    @Test
    fun displayedPitMapsToItsSideRelativeAction() {
        val match = MancalaMatch(seed = 1L, strength = Pack.EASY)
        val initial = MancalaState.initial(match)

        assertEquals(MancalaAction(0), MancalaBoardInput.actionForPit(initial, 0, enabled = true))
        assertEquals(MancalaAction(5), MancalaBoardInput.actionForPit(initial, 5, enabled = true))
        assertNull(MancalaBoardInput.actionForPit(initial, 7, enabled = true))
        assertNull(MancalaBoardInput.actionForPit(initial, 0, enabled = false))

        val northTurn = MancalaState(match, initial.seeds, sideToMove = 1)
        assertEquals(MancalaAction(0), MancalaBoardInput.actionForPit(northTurn, 7, enabled = true))
        assertEquals(MancalaAction(5), MancalaBoardInput.actionForPit(northTurn, 12, enabled = true))
    }

    @Test
    fun boardActionPlaysFixtureToTheEnd() {
        val match = MancalaMatch(seed = 2L, strength = Pack.EASY)
        val seeds = MutableList(MancalaRules.BOARD_SIZE) { 0 }
        seeds[MancalaRules.SOUTH_STORE] = 23
        seeds[MancalaRules.NORTH_STORE] = 23
        seeds[5] = 1
        seeds[7] = 1
        val opening = MancalaState(match, seeds, sideToMove = 0)
        val action = MancalaBoardInput.actionForPit(opening, boardIndex = 5, enabled = true)

        assertEquals(MancalaAction(5), action)
        val finished = MancalaRules.apply(opening, requireNotNull(action))

        assertTrue(MancalaRules.isTerminal(finished))
        assertEquals(24, MancalaRules.finalScore(finished, side = 0))
        assertEquals(24, MancalaRules.finalScore(finished, side = 1))
        assertNull(MancalaBoardInput.actionForPit(finished, boardIndex = 5, enabled = true))
    }
}
