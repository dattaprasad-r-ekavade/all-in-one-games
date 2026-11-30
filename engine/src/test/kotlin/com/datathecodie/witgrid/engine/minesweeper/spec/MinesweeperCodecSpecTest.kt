package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MinesweeperCodecSpecTest {
    @Test
    fun puzzleLineRoundTripsForEveryPack() {
        for (pack in Pack.entries) {
            val last = specPuzzle(pack).cellCount - 1
            for (seed in listOf(1234567890123L, -7L)) {
                val puzzle = MinesweeperPuzzle(
                    bankId = "mi-${pack.name.lowercase()}-0001",
                    pack = pack,
                    difficulty = pack.name.lowercase(),
                    seed = seed,
                    opening = Cell(last),
                )
                val line = MinesweeperEngine.encodePuzzle(puzzle)
                assertEquals(puzzle, MinesweeperEngine.decodePuzzle(line))
                assertEquals(line, MinesweeperEngine.encodePuzzle(MinesweeperEngine.decodePuzzle(line)))
            }
        }
    }

    @Test
    fun stateRoundTripsWithRevealFlagAndHitMine() {
        val puzzle = specPuzzle(Pack.EASY, Cell(27), 1L)
        var state = MinesweeperEngine.initialState(puzzle)
        val hiddenMine = state.mines.indices.first { state.mines[it] && !state.revealed[it] }
        val hiddenSafe = state.mines.indices.first { !state.mines[it] && !state.revealed[it] }
        state = MinesweeperEngine.applyAction(state, MinesweeperAction.Flag(Cell(hiddenMine)))
        state = MinesweeperEngine.applyAction(state, MinesweeperAction.Reveal(Cell(hiddenSafe)))
        assertEquals(state, MinesweeperEngine.decodeState(MinesweeperEngine.encodeState(state)))
    }

    @Test
    fun lostStateRoundTrips() {
        // A state with a hit mine must keep the hit mine after save and load.
        val puzzle = specPuzzle(Pack.EASY, Cell(27), 1L)
        val state = MinesweeperEngine.initialState(puzzle)
        val mine = state.mines.indexOf(true)
        val lost = MinesweeperEngine.applyAction(
            state,
            MinesweeperAction.Reveal(Cell(mine)),
        )
        val decoded = MinesweeperEngine.decodeState(MinesweeperEngine.encodeState(lost))
        assertEquals(lost, decoded)
        assertEquals(Cell(mine), decoded.hitMine)
    }
}
