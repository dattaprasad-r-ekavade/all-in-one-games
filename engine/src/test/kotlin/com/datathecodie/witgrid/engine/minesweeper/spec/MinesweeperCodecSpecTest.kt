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
        // Play a few actions, then save and load. The decoded state must equal the original.
        val puzzle = specPuzzle(Pack.EASY)
        var state = specState(puzzle, easyFixtureMineIndices)
        state = MinesweeperEngine.applyAction(state, MinesweeperAction.Reveal(Cell(0)))
        state = MinesweeperEngine.applyAction(state, MinesweeperAction.Flag(Cell(63)))
        assertEquals(state, MinesweeperEngine.decodeState(MinesweeperEngine.encodeState(state)))
    }

    @Test
    fun lostStateRoundTrips() {
        // A state with a hit mine must keep the hit mine after save and load.
        val puzzle = specPuzzle(Pack.EASY)
        val mine = specIndex(puzzle, 5, 5)
        val lost = MinesweeperEngine.applyAction(
            specState(puzzle, easyFixtureMineIndices),
            MinesweeperAction.Reveal(Cell(mine)),
        )
        val decoded = MinesweeperEngine.decodeState(MinesweeperEngine.encodeState(lost))
        assertEquals(lost, decoded)
        assertEquals(Cell(mine), decoded.hitMine)
    }
}
