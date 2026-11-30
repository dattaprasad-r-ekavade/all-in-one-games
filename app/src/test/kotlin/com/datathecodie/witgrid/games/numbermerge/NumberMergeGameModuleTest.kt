package com.datathecodie.witgrid.games.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NumberMergeGameModuleTest {
    @Test
    fun swipeFixtureThroughModuleToWin() {
        val puzzle = NumberMergePuzzle(
            bankId = "nm-board-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            seed = 7L,
            startingTiles = listOf(
                listOf(128, 128, 0, 0, 0),
                List(5) { 0 },
                List(5) { 0 },
                List(5) { 0 },
                List(5) { 0 },
            ),
        )
        val level = GameLevel(
            ref = LevelRef("numbermerge", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = 5,
            puzzle = puzzle,
        )
        var state = NumberMergeGameModule.newState(level)
        assertFalse(NumberMergeGameModule.isWon(level, state))

        val swipe = NumberMergeBoardInput.actionForDelta(state, deltaX = -80f, deltaY = 2f, minimumDistance = 12f)
        assertEquals(NumberMergeAction.LEFT, swipe)
        state = NumberMergeGameModule.applyAction(state, swipe!!)

        assertTrue(NumberMergeGameModule.isWon(level, state))
        assertNull(NumberMergeGameModule.hintAction(level, state))
        val restored = NumberMergeGameModule.decodeState(NumberMergeGameModule.encodeState(state))
        assertTrue(NumberMergeGameModule.stateMatchesLevel(level, restored))
    }

    @Test
    fun gestureIgnoresShortAndNoOpSwipes() {
        val puzzle = NumberMergePuzzle("nm-static", Pack.MEDIUM, "d2", 2L)
        val state = NumberMergeState(
            puzzle = puzzle,
            tiles = listOf(
                listOf(2, 4, 8, 16),
                listOf(4, 8, 16, 2),
                listOf(8, 16, 2, 4),
                listOf(16, 2, 4, 8),
            ),
            moveCount = 1,
            randomDrawCount = 0,
        )

        assertNull(NumberMergeBoardInput.actionForDelta(state, 2f, 0f, minimumDistance = 12f))
        assertNull(NumberMergeBoardInput.actionForDelta(state, -80f, 0f, minimumDistance = 12f))
        assertFalse(NumberMergeBoardInput.canSwipe(state, NumberMergeAction.UP))
    }
}
