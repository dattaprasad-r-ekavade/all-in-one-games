package com.datathecodie.witgrid.games.memory

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemoryRules
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MemoryGameModuleTest {
    @Test
    fun playsSeededFixtureToWinThroughGameModule() {
        val puzzle = MemoryPuzzle(
            bankId = "memory-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 4,
            height = 4,
            seed = 23L,
        )
        val level = GameLevel(
            ref = LevelRef("memory", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.cellCount,
            puzzle = puzzle,
        )
        var state = MemoryGameModule.newState(level)
        val pairCells = MemoryRules.symbolsFor(puzzle).withIndex().groupBy({ it.value }, { it.index }).values

        pairCells.forEach { cells ->
            cells.forEach { cell -> state = MemoryGameModule.applyAction(state, Flip(cell)) }
        }

        assertTrue(MemoryGameModule.isWon(level, state))
        assertFalse(MemoryGameModule.isLost(level, state))
        assertEquals(puzzle.cellCount, state.flipCount)
        val restored: MemoryState = MemoryGameModule.decodeState(MemoryGameModule.encodeState(state))
        assertTrue(MemoryGameModule.stateMatchesLevel(level, restored))
        assertTrue(MemoryGameModule.isWon(level, restored))
    }

    @Test
    fun continueAppliesMultipleTimesAcrossSaveAndRestoreThroughGameModule() {
        val puzzle = MemoryPuzzle(
            bankId = "memory-continue-fixture",
            pack = Pack.HARD,
            difficulty = "d3",
            width = 4,
            height = 4,
            seed = 23L,
            flipLimit = 12,
        )
        val level = GameLevel(
            ref = LevelRef("memory", puzzle.bankId, Pack.HARD, levelNumber = 1L),
            size = puzzle.cellCount,
            puzzle = puzzle,
        )
        val pairs = MemoryRules.symbolsFor(puzzle)
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .toList()
        var state = MemoryGameModule.newState(level)
        pairs.take(5).flatten().forEach { cell ->
            state = MemoryGameModule.applyAction(state, Flip(cell))
        }
        state = MemoryGameModule.applyAction(state, Flip(pairs[5][0]))
        state = MemoryGameModule.applyAction(state, Flip(pairs[6][0]))
        assertTrue(MemoryGameModule.isLost(level, state))

        state = MemoryGameModule.decodeState(MemoryGameModule.encodeState(MemoryGameModule.applyContinue(state)))
        assertEquals(5, state.extraFlips)
        assertFalse(MemoryGameModule.isLost(level, state))

        listOf(pairs[7][0], pairs[5][0], pairs[6][0], pairs[7][0], pairs[5][0]).forEach { cell ->
            state = MemoryGameModule.applyAction(state, Flip(cell))
        }
        assertTrue(MemoryGameModule.isLost(level, state))

        state = MemoryGameModule.decodeState(MemoryGameModule.encodeState(MemoryGameModule.applyContinue(state)))
        assertEquals(10, state.extraFlips)
        assertFalse(MemoryGameModule.isLost(level, state))

        listOf(pairs[5][1], pairs[6][0], pairs[6][1], pairs[7][0], pairs[7][1]).forEach { cell ->
            state = MemoryGameModule.applyAction(state, Flip(cell))
        }
        assertTrue(MemoryGameModule.isWon(level, state))
        assertFalse(MemoryGameModule.isLost(level, state))
    }
}
