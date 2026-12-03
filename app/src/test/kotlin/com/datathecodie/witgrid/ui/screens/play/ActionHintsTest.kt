package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActionHintsTest {
    @Test
    fun aHintOnAFreshLevelMarksCellsInEveryGameWithABoardMark() {
        val engines = listOf(
            BlockEscapeEngine, FreeCellEngine, HangmanEngine, MazePaintEngine, MemoryEngine, MinesweeperEngine,
            NutsBoltsEngine, SlidingEngine, SpiderEngine, WordSearchEngine,
        )
        for (engine in engines) assertTrue(hintCells(engine).isNotEmpty(), engine.id)
    }

    @Test
    fun cellsUseTheNumberingOfEachBoard() {
        assertEquals(setOf(Cell(2), Cell(5)), expansionHintCells(NutsBoltsAction(2, 5), Unit))
        assertEquals(setOf(Cell(7)), expansionHintCells(Flip(7), Unit))
        assertEquals(setOf(Cell(9), Cell(3)), expansionHintCells(CardMove.TableauToFreeCell(1, 3), Unit))
        assertEquals(setOf(Cell(3), Cell(19)), expansionHintCells(Select(3, 19), Unit))
        assertEquals(setOf(Cell(0)), expansionHintCells(HangmanAction('a'), Unit))
        assertEquals(setOf(Cell(25)), expansionHintCells(HangmanAction('Z'), Unit))
        val state = BlockEscapeEngine.initialState(BlockEscapeEngine.generate(SplitMix64(1L), Pack.EASY))
        val key = state.blocks.single { it.isKey }
        val first = key.row * state.puzzle.boardSize + key.column
        assertEquals(setOf(Cell(first), Cell(first + 1)), expansionHintCells(SlideBlock(key.id, 1), state))
    }

    @Test
    fun aMazePaintHintMarksTheBallAndTheCellWhereItStops() {
        val puzzle = MazePaintEngine.generate(SplitMix64(1L), Pack.EASY)
        val state = MazePaintEngine.initialState(puzzle)
        val roll = requireNotNull(MazePaintEngine.hintAction(puzzle, state))
        val landing = MazePaintEngine.applyAction(state, roll).ballCell
        assertEquals(setOf(Cell(state.ballCell), Cell(landing)), expansionHintCells(roll, state))
    }

    private fun <P : Any, S : Any, A : Any> hintCells(engine: PlayEngine<P, S, A>): Set<Cell> {
        val puzzle = engine.generate(SplitMix64(1L), Pack.EASY)
        val state = engine.initialState(puzzle)
        return expansionHintCells(requireNotNull(engine.hintAction(puzzle, state)), state)
    }
}
