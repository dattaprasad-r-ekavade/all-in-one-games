package com.datathecodie.witgrid.engine.dotsboxes.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DotsBoxesSpecCodecTest {
    @Test
    fun midGameStateRoundTripsThroughTheCodec() {
        // Position after seven lines: box 0 is owned by the human, and the human is to move again.
        val state = playLines(
            DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(4L, Pack.EASY)),
            horizontal(0, 0),
            horizontal(1, 0),
            vertical(0, 0),
            horizontal(0, 3),
            vertical(0, 4),
            horizontal(4, 0),
            vertical(0, 1),
        )
        val bytes = DotsBoxesEngine.encodeState(state)
        val decoded = DotsBoxesEngine.decodeState(bytes)

        assertEquals(state, decoded)
        assertEquals(state.match, DotsBoxesEngine.matchOf(decoded))
        assertEquals(DotsBoxesEngine.sideToMove(state), DotsBoxesEngine.sideToMove(decoded))
    }

    @Test
    fun encodingIsStableForTheSameState() {
        // Expected: encoding the same position twice gives identical bytes, and the decoded position encodes the same way.
        val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(8L, Pack.MEDIUM))
        val bytes = DotsBoxesEngine.encodeState(state)
        assertArrayEquals(bytes, DotsBoxesEngine.encodeState(state))
        assertArrayEquals(bytes, DotsBoxesEngine.encodeState(DotsBoxesEngine.decodeState(bytes)))
    }

    @Test
    fun malformedBytesAreRejected() {
        // Expected: three bytes cannot hold a position, so decoding fails instead of returning a state.
        assertThrows(Exception::class.java) {
            DotsBoxesEngine.decodeState(byteArrayOf(1, 2, 3))
        }
    }
}
