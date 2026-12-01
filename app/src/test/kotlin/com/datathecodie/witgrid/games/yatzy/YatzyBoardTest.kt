package com.datathecodie.witgrid.games.yatzy

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class YatzyBoardTest {
    @Test
    fun dieHitTargetMeetsFortyEightDpMinimum() {
        assertTrue(YATZY_DIE_MIN_TARGET_SIZE_DP >= 48)
    }

    @Test
    fun keptDiceToggleIndependentlyAndRejectInvalidIndex() {
        assertEquals(0b00101, YatzyBoardInput.toggleKeptDie(0b00100, 0))
        assertEquals(0b00100, YatzyBoardInput.toggleKeptDie(0b00101, 0))
        assertThrows(IllegalArgumentException::class.java) { YatzyBoardInput.toggleKeptDie(0, 5) }
    }

    @Test
    fun scoringAvailableCategoriesPlaysFixtureToTheEnd() {
        val puzzle = YatzyPuzzle("ya-board-fixture", Pack.EASY, "d1", 57L, 0)
        var state = YatzyEngine.initialState(puzzle)
        YatzyCategory.entries.forEach { category ->
            val action = YatzyBoardInput.scoreAction(state, category)
            assertEquals(YatzyAction.Score(category), action)
            state = YatzyEngine.applyAction(state, requireNotNull(action))
        }

        assertTrue(YatzyEngine.isWon(puzzle, state))
        assertNull(YatzyBoardInput.scoreAction(state, YatzyCategory.ONES))
        assertEquals(YatzyCategory.entries.size, state.turnsPlayed)
    }

    @Test
    fun thirdRollDisablesDieSelectionAndAsksForAScore() {
        val puzzle = YatzyPuzzle("ya-keep", Pack.EASY, "d1", 8L, 150)
        val dealt = YatzyEngine.initialState(puzzle)
        assertTrue(YatzyBoardInput.canKeepDice(dealt))
        assertFalse(YatzyBoardInput.promptsToScore(dealt))

        val second = YatzyEngine.applyAction(dealt, YatzyAction.Roll(0))
        assertTrue(YatzyBoardInput.canKeepDice(second))
        val third = YatzyEngine.applyAction(second, YatzyAction.Roll(0))
        assertEquals(3, third.rollsUsed)
        assertFalse(YatzyBoardInput.canKeepDice(third))
        assertTrue(YatzyBoardInput.promptsToScore(third))
    }
}
