package com.datathecodie.witgrid.engine.mancala.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaEngine
import com.datathecodie.witgrid.engine.mancala.MancalaMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Plan 17.4 and the MatchEngine contract: a saved position restores exactly, including the
// match definition and the seat to move, and malformed bytes are refused.
class MancalaCodecSpecTest {
    private val engine = MancalaEngine
    private val match = MancalaMatch(seed = 73L, strength = Pack.HARD)

    @Test
    fun savedPositionRoundTripsWithTheSameBytesAndTheSameMoves() {
        // Pit 0 (4 seeds) sows into pits 1..4. Seat 1 is to move, store 6 is still empty.
        val state = engine.applyAction(engine.initialState(match), MancalaAction(0))
        assertEquals(listOf(0, 5, 5, 5, 5, 4, 0, 4, 4, 4, 4, 4, 4, 0), state.seeds)

        val bytes = engine.encodeState(state)
        val restored = engine.decodeState(bytes)

        assertEquals(state, restored)
        assertEquals(state.seeds, restored.seeds)
        assertEquals(1, restored.sideToMove)
        assertEquals(match, engine.matchOf(restored))
        assertEquals(engine.legalActions(state), engine.legalActions(restored))
        assertTrue(engine.encodeState(restored).contentEquals(bytes))
    }

    @Test
    fun malformedBytesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
    }
}
