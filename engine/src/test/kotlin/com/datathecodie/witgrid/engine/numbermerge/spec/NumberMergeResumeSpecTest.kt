package com.datathecodie.witgrid.engine.numbermerge.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeRules
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Save and resume rules from plan 17.3 (Number Merge): the state codec keeps the SplitMix64 position
 * (randomDrawCount), so a resumed game spawns the same tile as an uninterrupted one.
 */
class NumberMergeResumeSpecTest {
    private val engine = NumberMergeEngine

    @Test
    fun codecRoundTripKeepsTheStateExactly() {
        val puzzle = NumberMergePuzzle("nm-spec-resume", Pack.MEDIUM, "d2", 42L)
        val state = NumberMergeState(
            puzzle = puzzle,
            tiles = listOf(
                listOf(0, 2, 0, 0),
                listOf(0, 0, 4, 0),
                listOf(0, 0, 0, 0),
                listOf(8, 0, 0, 2),
            ),
            moveCount = 5,
            randomDrawCount = 10,
        )
        assertEquals(state, engine.decodeState(engine.encodeState(state)))
    }

    @Test
    fun resumedGameSpawnsTheSameTileAsAnUninterruptedGame() {
        // Start with randomDrawCount 4, as a dealt board has, so the spawn depends on the saved rng position.
        val puzzle = NumberMergePuzzle("nm-spec-resume", Pack.MEDIUM, "d2", 42L)
        val start = NumberMergeState(puzzle, rowWithFirstRow(0, 0, 2, 0), moveCount = 0, randomDrawCount = 4)

        val uninterrupted = engine.applyAction(start, NumberMergeAction.LEFT)
        val resumed = engine.applyAction(engine.decodeState(engine.encodeState(start)), NumberMergeAction.LEFT)

        assertEquals(uninterrupted, resumed)
        assertEquals(uninterrupted.randomDrawCount, resumed.randomDrawCount)
    }

    @Test
    fun savingAndResumingMidGameMatchesPlayWithoutSaving() {
        // Play the same legal swipes twice: once straight through, once saving and reloading before every swipe.
        val puzzle = NumberMergePuzzle("nm-spec-resume", Pack.HARD, "d3", 2024L)
        val swipes = listOf(
            NumberMergeAction.LEFT,
            NumberMergeAction.UP,
            NumberMergeAction.RIGHT,
            NumberMergeAction.DOWN,
            NumberMergeAction.LEFT,
            NumberMergeAction.UP,
            NumberMergeAction.RIGHT,
            NumberMergeAction.DOWN,
        )
        var straight = engine.initialState(puzzle)
        var reloaded = engine.initialState(puzzle)
        var movesMade = 0
        for (swipe in swipes) {
            if (NumberMergeRules.swipe(straight.tiles, swipe) == straight.tiles) continue
            straight = engine.applyAction(straight, swipe)
            reloaded = engine.decodeState(engine.encodeState(reloaded))
            reloaded = engine.applyAction(reloaded, swipe)
            movesMade += 1
        }
        assertTrue(movesMade > 0, "The fixture must contain at least one legal swipe")
        assertEquals(straight, reloaded)
    }

    @Test
    fun malformedSaveBytesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
    }

    /** A 4x4 board whose first row is [a, b, c, d] and whose other rows are empty. */
    private fun rowWithFirstRow(vararg values: Int): List<List<Int>> =
        listOf(values.toList()) + List(3) { List(4) { 0 } }
}
