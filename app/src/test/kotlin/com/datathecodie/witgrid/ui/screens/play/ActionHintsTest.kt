package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActionHintsTest {
    @Test
    fun aHintOnAFreshLevelMarksCellsInEveryGameWithABoardMark() {
        val engines = listOf(
            BlockEscapeEngine, FreeCellEngine, MazePaintEngine, MemoryEngine, MinesweeperEngine, NutsBoltsEngine, SlidingEngine,
            SpiderEngine,
        )
        for (engine in engines) assertTrue(hintCells(engine).isNotEmpty(), engine.id)
    }

    @Test
    fun cellsUseTheNumberingOfEachBoard() {
        assertEquals(setOf(Cell(2), Cell(5)), expansionHintCells(NutsBoltsAction(2, 5), Unit))
        assertEquals(setOf(Cell(7)), expansionHintCells(Flip(7), Unit))
        assertEquals(setOf(Cell(9), Cell(3)), expansionHintCells(CardMove.TableauToFreeCell(1, 3), Unit))
        val state = BlockEscapeEngine.initialState(BlockEscapeEngine.generate(SplitMix64(1L), Pack.EASY))
        val key = state.blocks.single { it.isKey }
        val first = key.row * state.puzzle.boardSize + key.column
        assertEquals(setOf(Cell(first), Cell(first + 1)), expansionHintCells(SlideBlock(key.id, 1), state))
    }

    private fun <P : Any, S : Any, A : Any> hintCells(engine: PlayEngine<P, S, A>): Set<Cell> {
        val puzzle = engine.generate(SplitMix64(1L), Pack.EASY)
        val state = engine.initialState(puzzle)
        return expansionHintCells(requireNotNull(engine.hintAction(puzzle, state)), state)
    }
}
