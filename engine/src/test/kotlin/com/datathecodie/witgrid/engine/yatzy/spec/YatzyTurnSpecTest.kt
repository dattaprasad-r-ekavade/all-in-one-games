package com.datathecodie.witgrid.engine.yatzy.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Turn rules from plan 17.3: five dice, three rolls per turn (the deal is the first roll),
 * Roll(keepMask) keeps the masked dice, each category scores once, dice come from the seed.
 */
class YatzyTurnSpecTest {
    private val engine = YatzyEngine
    private val puzzle = YatzyPuzzle("ya-spec", Pack.EASY, "spec", 42L, 150)

    @Test
    fun dealGivesFiveDiceEachShowingOneToSix() {
        // Fifty seeds: every die is a face from 1 to 6, one roll used, no score yet.
        for (seed in 1L..50L) {
            val state = engine.initialState(puzzle.copy(seed = seed))
            assertEquals(5, state.dice.size)
            assertTrue(state.dice.all { it in 1..6 }, "Seed $seed gave dice ${state.dice}")
            assertEquals(1, state.rollsUsed)
            assertEquals(0, state.turnsPlayed)
            assertEquals(15, state.scores.size)
            assertTrue(state.scores.all { it == null })
        }
    }

    @Test
    fun rollKeepsTheMaskedDiceAndKeepingAllFiveChangesNothing() {
        val start = engine.initialState(puzzle)
        // Bits 0 and 2 set: dice at index 0 and 2 are kept.
        val partial = engine.applyAction(start, YatzyAction.Roll(keepMask = 0b00101))
        assertEquals(start.dice[0], partial.dice[0])
        assertEquals(start.dice[2], partial.dice[2])
        // All five bits set: every die is kept, so the dice are unchanged.
        val keepAll = engine.applyAction(start, YatzyAction.Roll(keepMask = 0b11111))
        assertEquals(start.dice, keepAll.dice)
        assertEquals(2, keepAll.rollsUsed)
    }

    @Test
    fun threeRollsPerTurnAndNoFourth() {
        // The deal is roll 1. Two more rolls are allowed, the third roll after those is refused.
        val first = engine.initialState(puzzle)
        val second = engine.applyAction(first, YatzyAction.Roll(0))
        val third = engine.applyAction(second, YatzyAction.Roll(0))
        assertEquals(3, third.rollsUsed)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(third, YatzyAction.Roll(0))
        }
    }

    @Test
    fun scoringStartsANewTurnWithThreeRollsAgain() {
        var state = engine.initialState(puzzle)
        state = engine.applyAction(state, YatzyAction.Roll(0))
        state = engine.applyAction(state, YatzyAction.Roll(0))
        state = engine.applyAction(state, YatzyAction.Score(YatzyCategory.CHANCE))
        assertEquals(1, state.turnsPlayed)
        // Next turn: two more rolls are allowed again.
        state = engine.applyAction(state, YatzyAction.Roll(0))
        state = engine.applyAction(state, YatzyAction.Roll(0))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, YatzyAction.Roll(0))
        }
    }

    @Test
    fun diceComeFromTheSeededRandomStream() {
        // Same state and same action always give the same dice.
        val start = engine.initialState(puzzle)
        assertEquals(start, engine.initialState(puzzle))
        val rollOnce = engine.applyAction(start, YatzyAction.Roll(keepMask = 0))
        val rollAgain = engine.applyAction(start, YatzyAction.Roll(keepMask = 0))
        assertEquals(rollOnce, rollAgain)

        // Different seeds give different deals (not all of 20 identical deals).
        val deals = (1L..20L).map { engine.initialState(puzzle.copy(seed = it)).dice }
        assertTrue(deals.distinct().size > 1)
    }

    @Test
    fun illegalRollMaskIsRefused() {
        // Five dice means mask bits 0 to 4 only. Bit 5 names a sixth die, so it is refused.
        val start = engine.initialState(puzzle)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, YatzyAction.Roll(keepMask = 1 shl 5))
        }
    }

    @Test
    fun scoredCategoryCannotBeScoredAgain() {
        val scored = engine.applyAction(engine.initialState(puzzle), YatzyAction.Score(YatzyCategory.ONES))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(scored, YatzyAction.Score(YatzyCategory.ONES))
        }
        // A different, unused category is still legal.
        engine.applyAction(scored, YatzyAction.Score(YatzyCategory.TWOS))
    }

    @Test
    fun gameEndsWhenEveryCategoryIsScoredOnce() {
        var state = engine.initialState(puzzle)
        for (category in YatzyCategory.entries) {
            state = engine.applyAction(state, YatzyAction.Score(category))
        }
        // Fifteen turns, all scores filled, and the outcome is decided one way or the other.
        assertEquals(15, state.turnsPlayed)
        assertTrue(state.scores.all { it != null })
        assertTrue(engine.isWon(puzzle, state) || engine.isLost(puzzle, state))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, YatzyAction.Score(YatzyCategory.CHANCE))
        }
    }
}
