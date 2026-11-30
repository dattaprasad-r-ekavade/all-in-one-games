package com.datathecodie.witgrid.engine.mancala.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaEngine
import com.datathecodie.witgrid.engine.mancala.MancalaMatch
import com.datathecodie.witgrid.engine.mancala.MancalaState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Plan 17.4 and the MatchEngine contract: the computer seat plays a legal move, Expert
// takes an immediate win, the hint is a legal Expert move on the human turn, and the
// same seed with the same position gives the same move.
class MancalaAiSpecTest {
    private val engine = MancalaEngine
    private val match = MancalaMatch(seed = 73L, strength = Pack.MEDIUM)

    @Test
    fun expertTakesTheMoveThatWinsImmediatelyWhenOneExists() {
        // Pit 2 (1 seed) drops into empty pit 3, which captures pit 9 (5 seeds). Seat 1 then
        // has no seeds, the game ends, and seat 0's pit 0 seed sweeps into store 6:
        // 20 + 6 + 1 = 27 against 21, a win. Pit 0 (1 seed) is the other choice, but it
        // lands in empty pit 1 with an empty opposite pit 10, so the game goes on.
        val state = MancalaState(match, listOf(1, 0, 1, 0, 0, 0, 20, 0, 0, 5, 0, 0, 0, 21), 0)

        assertEquals(MancalaAction(2), engine.computerAction(state, Pack.EXPERT))
        assertEquals(MancalaAction(2), engine.hintAction(state))
    }

    @Test
    fun hintOnTheHumanTurnIsALegalAction() {
        val state = engine.initialState(match)
        val hint = checkNotNull(engine.hintAction(state))

        assertTrue(hint in engine.legalActions(state))
    }

    @Test
    fun hintIsNullOnTheComputerTurn() {
        // Pit 0 (4 seeds) ends in pit 4, which is not an empty pit, so the turn passes.
        val afterHumanMove = engine.applyAction(engine.initialState(match), MancalaAction(0))

        assertEquals(1, afterHumanMove.sideToMove)
        assertNull(engine.hintAction(afterHumanMove))
    }

    @Test
    fun computerMoveIsLegalAndRepeatableForTheSameSeedAndPosition() {
        for (strength in listOf(Pack.MEDIUM, Pack.EXPERT)) {
            val state = engine.initialState(MancalaMatch(seed = 73L, strength = strength))
            val rebuilt = MancalaState(MancalaMatch(seed = 73L, strength = strength), state.seeds, state.sideToMove)

            val first = checkNotNull(engine.computerAction(state, strength))
            assertTrue(first in engine.legalActions(state))
            assertEquals(first, engine.computerAction(state, strength))
            assertEquals(first, engine.computerAction(rebuilt, strength))
        }
    }

    @Test
    fun computerReturnsNullOnlyAfterTheMatchHasEnded() {
        // Seat 0's only seed drops into store 6 and empties seat 0's side, so the game ends.
        val finished = engine.applyAction(
            MancalaState(match, listOf(0, 0, 0, 0, 0, 1, 20, 10, 0, 0, 0, 0, 0, 17), 0),
            MancalaAction(5),
        )

        assertNull(engine.computerAction(finished, Pack.EXPERT))
        assertNotNull(engine.computerAction(engine.initialState(match), Pack.EXPERT))
    }
}
