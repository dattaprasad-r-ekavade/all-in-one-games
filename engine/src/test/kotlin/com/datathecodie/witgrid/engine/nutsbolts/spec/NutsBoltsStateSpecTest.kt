package com.datathecodie.witgrid.engine.nutsbolts.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

/**
 * Round trips for a hand-made Nuts & Bolts deal and a mid-game state.
 */
class NutsBoltsStateSpecTest {
    private val engine = NutsBoltsEngine

    // Hand-made Easy deal: 4 bolts, capacity 4. Bolt 0 top run is three 2s.
    private val fixture = NutsBoltsPuzzle(
        bankId = "nb-spec-codec",
        pack = Pack.EASY,
        difficulty = "d2",
        initialBolts = listOf(
            listOf(1, 2, 2, 2),
            listOf(3, 2),
            listOf(4),
            emptyList(),
        ),
    )

    @Test
    fun puzzleLineRoundTripKeepsBolts() {
        val line = engine.encodePuzzle(fixture)
        val decoded = engine.decodePuzzle(line)
        assertEquals(fixture, decoded)
    }

    @Test
    fun midGameStateRoundTripKeepsBoltsAndMoveCount() {
        // Two legal moves: 0 -> 1 moves two 2s onto bolt 1 (fits), then 2 -> 3 moves the 4.
        // Bolt 0 keeps [1, 2]; bolt 1 becomes [3, 2, 2, 2]; bolt 2 is empty; bolt 3 is [4].
        val start = engine.initialState(fixture)
        val midGame = engine.applyAction(
            engine.applyAction(start, NutsBoltsAction(0, 1)),
            NutsBoltsAction(2, 3),
        )
        assertEquals(2, midGame.moveCount)

        val bytes = engine.encodeState(midGame)
        assertNotNull(bytes)
        val restored = engine.decodeState(bytes)

        assertEquals(midGame, restored)
        assertEquals(
            listOf(listOf(1, 2), listOf(3, 2, 2, 2), emptyList<Int>(), listOf(4)),
            restored.bolts,
        )
        assertEquals(2, restored.moveCount)
    }

    @Test
    fun encodingTheSameStateTwiceGivesSameBytes() {
        // Same seed-free state must give the same bytes on every run.
        val state = engine.initialState(fixture)
        assertArrayEquals(engine.encodeState(state), engine.encodeState(state))
    }
}
