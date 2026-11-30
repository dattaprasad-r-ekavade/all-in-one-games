package com.datathecodie.witgrid.engine.sliding.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingCodec
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingGenerator
import com.datathecodie.witgrid.engine.sliding.SlidingPuzzle
import com.datathecodie.witgrid.engine.sliding.SlidingRules
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.engine.sliding.SlidingStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Generated levels and hints, checked against plan 17.3 rules (winnable by parity,
// fixed seed gives fixed levels, hints walk to the win) and the codec round trips.
class SlidingLevelSpecTest {
    private val swappedPair3 = listOf(1, 2, 3, 4, 5, 6, 8, 7, 0)

    @Test
    fun seedOneGivesTenWinnableLevelsInEveryPack() {
        for (pack in Pack.values()) {
            val stream = SplitMix64(1L)
            val levels = List(10) { SlidingEngine.generate(stream, pack) }
            assertEquals(10, levels.size)
            for (level in levels) {
                assertTrue(level.size in 3..6, "size ${level.size} in pack $pack")
                assertTrue(isPermutationOfBoard(level.size, level.initialTiles), "tiles in pack $pack")
                assertTrue(isWinnableByParity(level.size, level.initialTiles), "parity in pack $pack")
                assertTrue(SlidingRules.isSolvable(level.size, level.initialTiles), "engine parity in pack $pack")
            }
        }
    }

    @Test
    fun easyAndExpertSizesMatchThePlan() {
        // Plan 17.3: Easy is 3x3 and Expert is 6x6.
        val easyLevel = SlidingEngine.generate(SplitMix64(1L), Pack.EASY)
        val expertLevel = SlidingEngine.generate(SplitMix64(1L), Pack.EXPERT)
        assertEquals(3, easyLevel.size)
        assertEquals(6, expertLevel.size)
    }

    @Test
    fun generatedLevelsNeverUseASwappedGoalPermutation() {
        // Expected: the unsolvable goal-with-two-tiles-swapped board never appears as a level.
        for (pack in Pack.values()) {
            val stream = SplitMix64(1L)
            val levels = List(10) { SlidingEngine.generate(stream, pack) }
            for (level in levels) {
                assertFalse(level.initialTiles == swappedPair3, "swapped pair in pack $pack")
            }
        }
    }

    @Test
    fun sameSeedGivesSameLevels() {
        for (pack in Pack.values()) {
            val first = List(10) { SlidingEngine.generate(SplitMix64(1L), pack) }
            val streamA = SplitMix64(1L)
            val streamB = SplitMix64(1L)
            val levelsA = List(10) { SlidingEngine.generate(streamA, pack) }
            val levelsB = List(10) { SlidingEngine.generate(streamB, pack) }
            assertEquals(levelsA, levelsB, "two streams with seed 1 in pack $pack")
            assertEquals(first.first(), levelsA.first(), "fresh stream with seed 1 in pack $pack")
        }
    }

    @Test
    fun differentSeedsGiveDifferentLevels() {
        // Not a plan rule: a sanity check that the seed actually drives the output.
        val seedOne = List(10) { SlidingEngine.generate(SplitMix64(1L), Pack.EASY) }
        val seedTwo = List(10) { SlidingEngine.generate(SplitMix64(2L), Pack.EASY) }
        assertNotEquals(seedOne, seedTwo)
    }

    @Test
    fun followingHintsAloneWinsTheFirstEasyLevel() {
        // Expected: each hint is a legal slide next to the blank, and repeating hints reaches the win.
        val puzzle = SlidingEngine.generate(SplitMix64(1L), Pack.EASY)
        var state = SlidingEngine.initialState(puzzle)
        var steps = 0
        while (!SlidingEngine.isWon(puzzle, state)) {
            assertTrue(steps < 500, "hints did not reach a win within 500 steps")
            val hint = requireNotNull(SlidingEngine.hintAction(puzzle, state)) {
                "no hint offered before the win"
            }
            val blankCell = state.tiles.indexOf(0)
            assertTrue(shareEdge(puzzle.size, hint.cell, blankCell), "hint ${hint.cell} is not next to the blank")
            state = SlidingEngine.applyAction(state, hint)
            steps++
        }
        assertTrue(SlidingEngine.isWon(puzzle, state))
        assertFalse(SlidingEngine.isLost(puzzle, state))
    }

    @Test
    fun followingHintsAloneWinsTenSeedOneLevelsInEveryPack() {
        for (pack in Pack.entries) {
            val stream = SplitMix64(1L)
            val levels = List(10) { SlidingEngine.generate(stream, pack) }
            for (puzzle in levels) {
                assertFalse(SlidingRules.isWon(puzzle.size, puzzle.initialTiles))
                assertTrue(
                    SlidingRules.manhattanDistance(puzzle.size, puzzle.initialTiles) >=
                        SlidingGenerator.configFor(pack).minManhattan,
                )
                var state = SlidingEngine.initialState(puzzle)
                var steps = 0
                while (!SlidingEngine.isWon(puzzle, state)) {
                    assertTrue(steps < 4_000, "hints did not reach a win in pack $pack")
                    val hint = requireNotNull(SlidingEngine.hintAction(puzzle, state)) {
                        "no hint offered before the win"
                    }
                    val blankCell = state.tiles.indexOf(0)
                    assertTrue(shareEdge(puzzle.size, hint.cell, blankCell))
                    state = SlidingEngine.applyAction(state, hint)
                    steps++
                }
            }
        }
    }

    @Test
    fun hintsWinFromWellMixedBoardsOfEverySize() {
        for (pack in Pack.entries) {
            val puzzle = SlidingEngine.generate(SplitMix64(1L), pack)
            for (seed in 1L..4L) {
                val rng = SplitMix64(seed)
                var state = SlidingEngine.initialState(puzzle)
                repeat(3_000) {
                    val blank = state.tiles.indexOf(0)
                    val cells = state.tiles.indices.filter { shareEdge(puzzle.size, it, blank) }
                    val next = SlidingEngine.applyAction(state, SlideTile(cells[rng.nextInt(cells.size)]))
                    if (!SlidingEngine.isWon(puzzle, next)) state = next
                }
                var steps = 0
                while (!SlidingEngine.isWon(puzzle, state)) {
                    assertTrue(steps < 2_000, "hints did not reach a win in pack $pack")
                    state = SlidingEngine.applyAction(state, requireNotNull(SlidingEngine.hintAction(puzzle, state)))
                    steps++
                }
            }
        }
    }

    @Test
    fun puzzleLineRoundTripsForFixtureAndGeneratedLevels() {
        // Expected: the fixture line is already canonical and decodes back to the same level.
        val line = "sl-spec-fixture|3|1,2,3,4,5,6,7,0,8|EASY|d1"
        val decoded = SlidingEngine.decodePuzzle(line)
        assertEquals(
            SlidingPuzzle(
                bankId = "sl-spec-fixture",
                pack = Pack.EASY,
                difficulty = "d1",
                size = 3,
                initialTiles = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8),
            ),
            decoded,
        )
        assertEquals(line, SlidingEngine.encodePuzzle(decoded))

        for (pack in Pack.values()) {
            val stream = SplitMix64(1L)
            for (level in List(10) { SlidingEngine.generate(stream, pack) }) {
                assertEquals(level, SlidingEngine.decodePuzzle(SlidingEngine.encodePuzzle(level)))
            }
        }
    }

    @Test
    fun payloadRoundTripsForAGeneratedBoard() {
        val level = SlidingEngine.generate(SplitMix64(1L), Pack.EASY)
        val payload = SlidingCodec.encodePayload(level.initialTiles, level.size)
        assertEquals(level.initialTiles, SlidingCodec.decodePayload(payload, level.size))
    }

    @Test
    fun savedStateRoundTripsMidLevel() {
        // Expected: a state saved after a hint restores to an equal state, both through the engine and the codec.
        val puzzle = SlidingEngine.generate(SplitMix64(1L), Pack.EASY)
        val started = SlidingEngine.initialState(puzzle)
        val hint = requireNotNull(SlidingEngine.hintAction(puzzle, started))
        val midLevel = SlidingEngine.applyAction(started, hint)
        assertEquals(midLevel, SlidingEngine.decodeState(SlidingEngine.encodeState(midLevel)))
        assertEquals(midLevel, SlidingStateCodec.decode(SlidingStateCodec.encode(midLevel)))
    }

    @Test
    fun fixtureStateRoundTripsAfterWin() {
        val puzzle = SlidingPuzzle(
            bankId = "sl-spec-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            size = 3,
            initialTiles = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8),
        )
        val won = SlidingEngine.applyAction(SlidingEngine.initialState(puzzle), SlideTile(cell = 8))
        assertEquals(won, SlidingEngine.decodeState(SlidingEngine.encodeState(won)))
        assertEquals(SlidingState(puzzle, listOf(1, 2, 3, 4, 5, 6, 7, 8, 0), moveCount = 1), won)
    }
}
