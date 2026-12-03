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
        val moves = listOf(0 to 2, 1 to 0)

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
        assertEquals(2, state.moveCount)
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
    fun undoDuringTransferCancelsAMoveThatIsLegalOnBothBoards() {
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-undo-legal",
            pack = Pack.EASY,
            difficulty = "d1",
            initialBolts = listOf(listOf(1, 2), listOf(2, 1), emptyList(), emptyList()),
        )
        val start = NutsBoltsEngine.initialState(puzzle)
        val played = NutsBoltsEngine.applyAction(start, NutsBoltsAction(0, 3))
        val pending = NutsBoltsAction(1, 2)

        assertTrue(NutsBoltsBoardInput.transferStillValid(played.bolts, played, pending))
        assertTrue(NutsBoltsBoardInput.transferStillValid(start.bolts, start, pending))
        assertFalse(NutsBoltsBoardInput.transferStillValid(played.bolts, start, pending))
    }

    @Test
    fun undoDuringTransferCancelsTheMoveAndDoesNotReadAnEmptyBolt() {
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-undo-transfer",
            pack = Pack.EASY,
            difficulty = "d1",
            initialBolts = listOf(listOf(1, 2), listOf(2, 1), emptyList(), emptyList()),
        )
        val start = NutsBoltsEngine.initialState(puzzle)
        val played = NutsBoltsEngine.applyAction(start, NutsBoltsAction(0, 3))
        val pending = NutsBoltsAction(3, 2)

        assertTrue(NutsBoltsBoardInput.transferStillValid(played.bolts, played, pending))
        assertEquals(2, NutsBoltsBoardInput.movingRunColour(played, pending))
        assertFalse(NutsBoltsBoardInput.transferStillValid(played.bolts, start, pending))
        assertNull(NutsBoltsBoardInput.movingRunColour(start, pending))
    }

    @Test
    fun transferAnimationSnapsWhenMotionIsReduced() {
        assertEquals(120, NutsBoltsMotion.selectionDurationMillis(reduceMotion = false))
        assertEquals(360, NutsBoltsMotion.transferDurationMillis(reduceMotion = false))
        assertEquals(0, NutsBoltsMotion.transferDurationMillis(reduceMotion = true))
        assertEquals(0, NutsBoltsMotion.selectionDurationMillis(reduceMotion = true))
        assertEquals(200, NutsBoltsMotion.shakeDurationMillis(reduceMotion = false))
        assertEquals(220, NutsBoltsMotion.shineDurationMillis(reduceMotion = false))
        assertEquals(0, NutsBoltsMotion.shineDurationMillis(reduceMotion = true))
    }

    @Test
    fun flightArcStartsAndEndsAtTheRequestedPoints() {
        val start = NutsBoltsPoint(4f, 18f)
        val end = NutsBoltsPoint(24f, 10f)

        assertEquals(start, NutsBoltsMotion.arcPosition(start, end, 0f, 12f))
        assertEquals(end, NutsBoltsMotion.arcPosition(start, end, 1f, 12f))
    }

    @Test
    fun flightArcRisesAboveBothBoltsAndMovesHorizontallyInOrder() {
        val start = NutsBoltsPoint(3f, 20f)
        val end = NutsBoltsPoint(27f, 8f)
        val positions = (0..10).map { step ->
            NutsBoltsMotion.arcPosition(start, end, step / 10f, liftHeight = 10f)
        }

        assertTrue(positions[5].y < start.y)
        assertTrue(positions[5].y < end.y)
        assertTrue(positions.zipWithNext().all { (left, right) -> left.x <= right.x })
    }
}
