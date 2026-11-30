package com.datathecodie.witgrid.engine.numbermerge.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeCodec
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Level generation rules from plan 17.3 (Number Merge): the same seed gives the same levels,
 * each pack has its target tile, and the seed-1 levels are winnable by hints.
 */
class NumberMergeGeneratorSpecTest {
    private val engine = NumberMergeEngine

    @Test
    fun sameSeedGivesTheSameLevelsInEveryPack() {
        for (pack in Pack.values()) {
            val firstRun = SplitMix64(1)
            val secondRun = SplitMix64(1)
            val first = List(10) { engine.generate(firstRun, pack) }
            val second = List(10) { engine.generate(secondRun, pack) }
            assertEquals(first, second, "Seed 1 must replay the same ${pack.name} levels")
            assertTrue(first.all { it.pack == pack }, "Every generated level keeps the requested pack")
        }
    }

    @Test
    fun targetTilePerPackFollowsThePlan() {
        // Plan 17.3: Easy 256, Medium 512, Hard 1024, Expert 4096.
        assertEquals(256, NumberMergeCodec.targetTile(Pack.EASY))
        assertEquals(512, NumberMergeCodec.targetTile(Pack.MEDIUM))
        assertEquals(1024, NumberMergeCodec.targetTile(Pack.HARD))
        assertEquals(4096, NumberMergeCodec.targetTile(Pack.EXPERT))
    }

    @Test
    fun generatedLevelWinsOnlyAtItsPackTarget() {
        for (pack in Pack.values()) {
            val puzzle = engine.generate(SplitMix64(1), pack)
            val size = NumberMergeCodec.boardSize(pack)
            val target = NumberMergeCodec.targetTile(pack)
            val below = stateWithTile(puzzle, size, target / 2)
            val atTarget = stateWithTile(puzzle, size, target)
            assertFalse(engine.isWon(puzzle, below), "${pack.name} must not be won below ${target}")
            assertTrue(engine.isWon(puzzle, atTarget), "${pack.name} must be won at ${target}")
        }
    }

    @Test
    fun boardIsFiveByFiveOnEasyAndFourByFourOnTheRest() {
        assertEquals(5, NumberMergeCodec.boardSize(Pack.EASY))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.MEDIUM))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.HARD))
        assertEquals(4, NumberMergeCodec.boardSize(Pack.EXPERT))
    }

    @Test
    fun seedOneGivesTenTwoTileDealsPerPackThatHintsWin() {
        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            val target = NumberMergeCodec.targetTile(pack)
            repeat(10) {
                val puzzle = engine.generate(rng, pack)
                var state = engine.initialState(puzzle)
                assertEquals(null, puzzle.startingTiles)
                assertEquals(2, state.tiles.flatten().count { it != 0 }, "${pack.name} opens with two tiles")
                assertTrue(state.tiles.flatten().all { it <= 4 })
                assertFalse(engine.isLost(puzzle, state), "A deal start must not be lost")
                assertFalse(engine.isWon(puzzle, state), "A deal start must not be won")
                var steps = 0
                while (!engine.isWon(puzzle, state)) {
                    // Every spawn adds at least 2, so one swipe for each 2 in the target is ample.
                    assertTrue(steps < target, "Hints did not reach the ${pack.name} target")
                    val hint = engine.hintAction(puzzle, state)
                    assertNotNull(hint, "A hint must exist until the ${pack.name} level is won")
                    state = engine.applyAction(state, requireNotNull(hint))
                    steps += 1
                }
                // A spawn adds at most 4, so the target needs at least this many swipes.
                assertTrue(steps >= target / 4 - 2, "${pack.name} must be a full game")
            }
        }
    }

    /** A state on [puzzle] whose board holds [value] in the top-left corner and is otherwise empty. */
    private fun stateWithTile(puzzle: NumberMergePuzzle, size: Int, value: Int): NumberMergeState {
        val tiles = List(size) { row -> List(size) { column -> if (row == 0 && column == 0) value else 0 } }
        return NumberMergeState(puzzle, tiles, moveCount = 1, randomDrawCount = 0)
    }
}
