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
}
