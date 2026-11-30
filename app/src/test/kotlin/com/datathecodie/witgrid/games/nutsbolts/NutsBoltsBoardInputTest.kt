package com.datathecodie.witgrid.games.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NutsBoltsBoardInputTest {
    private val fixture = NutsBoltsPuzzle(
        bankId = "nb-board-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        initialBolts = listOf(listOf(1, 2), listOf(2, 1), emptyList()),
    )

    @Test
    fun tapsPlayHandmadeFixtureToWin() {
        var state = NutsBoltsEngine.initialState(fixture)
        var selectedBolt: Int? = null
        val moves = listOf(0 to 2, 1 to 0, 1 to 2, 0 to 1)

        for ((source, destination) in moves) {
            val selected = NutsBoltsBoardInput.tapBolt(state, selectedBolt, source)
            assertEquals(source, selected.selectedBolt)
            assertNull(selected.action)
            assertEquals(BoltTapFeedback.SELECTED, selected.feedback)
            assertTrue(NutsBoltsBoardInput.isLegalDestination(state, selected.selectedBolt, destination))
            selectedBolt = selected.selectedBolt

            val moved = NutsBoltsBoardInput.tapBolt(state, selectedBolt, destination)
            assertNull(moved.selectedBolt)
            assertEquals(NutsBoltsAction(source, destination), moved.action)
            assertEquals(BoltTapFeedback.MOVED, moved.feedback)
            selectedBolt = moved.selectedBolt
            state = NutsBoltsEngine.applyAction(state, moved.action!!)
        }

        assertTrue(NutsBoltsEngine.isWon(fixture, state))
        assertFalse(NutsBoltsEngine.isLost(fixture, state))
        assertEquals(4, state.moveCount)
    }

    @Test
    fun emptyTapDoesNothingAndSelectedBoltCanBeDeselected() {
        val state = NutsBoltsEngine.initialState(fixture)
        val emptyTap = NutsBoltsBoardInput.tapBolt(state, null, 2)
        assertNull(emptyTap.selectedBolt)
        assertNull(emptyTap.action)
        assertEquals(BoltTapFeedback.NONE, emptyTap.feedback)

        val deselected = NutsBoltsBoardInput.tapBolt(state, 0, 0)
        assertNull(deselected.selectedBolt)
        assertEquals(BoltTapFeedback.DESELECTED, deselected.feedback)
    }

    @Test
    fun incompatibleBoltSwitchesSelectionAndInvalidIndicesFailClearly() {
        val state = NutsBoltsEngine.initialState(fixture)
        val switched = NutsBoltsBoardInput.tapBolt(state, 0, 1)
        assertEquals(1, switched.selectedBolt)
        assertNull(switched.action)
        assertEquals(BoltTapFeedback.SELECTED, switched.feedback)
        assertThrows(IllegalArgumentException::class.java) {
            NutsBoltsBoardInput.tapBolt(state, null, 3)
        }
    }

    @Test
    fun transferAnimationSnapsWhenMotionIsReduced() {
        assertEquals(220, NutsBoltsMotion.transferDurationMillis(reduceMotion = false))
        assertEquals(0, NutsBoltsMotion.transferDurationMillis(reduceMotion = true))
        assertEquals(0, NutsBoltsMotion.selectionDurationMillis(reduceMotion = true))
    }
}
