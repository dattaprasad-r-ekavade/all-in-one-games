package com.datathecodie.witgrid.engine.nutsbolts.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.3 win rule: every bolt is empty or holds one colour. A colour may sit on
 * more than one bolt. Lost is only entered after a legal move leaves no legal move.
 */
class NutsBoltsWinSpecTest {
    private val engine = NutsBoltsEngine

    private fun easyPuzzle(vararg bolts: List<Int>): NutsBoltsPuzzle =
        NutsBoltsPuzzle(
            bankId = "nb-spec-win",
            pack = Pack.EASY,
            difficulty = "d1",
            initialBolts = bolts.toList(),
        )

    @Test
    fun finalMoveWinsWhenEveryBoltIsOneColour() {
        // Bolt 0 is [1, 1, 1, 2] and bolt 1 is [2, 2, 2]. Moving the single 2 from bolt 0
        // onto bolt 1 leaves [1, 1, 1] and [2, 2, 2, 2]: every bolt is one colour.
        val puzzle = easyPuzzle(
            listOf(1, 1, 1, 2),
            listOf(2, 2, 2),
            emptyList(),
            emptyList(),
        )
        val start = engine.initialState(puzzle)
        assertFalse(engine.isWon(puzzle, start))

        val won = engine.applyAction(start, NutsBoltsAction(0, 1))
        assertTrue(engine.isWon(puzzle, won))
        assertFalse(engine.isLost(puzzle, won))
    }

    @Test
    fun colourSplitAcrossTwoBoltsStillWins() {
        // Colour 1 fills bolt 0 and bolt 1, and colour 2 fills bolt 2. Each bolt is one
        // colour, so this is a win even though colour 1 is on two bolts.
        val puzzle = easyPuzzle(
            listOf(1, 1),
            listOf(1, 1),
            listOf(2, 2),
            emptyList(),
        )
        assertTrue(engine.isWon(puzzle, engine.initialState(puzzle)))
        assertTrue(NutsBoltsRules.isWon(puzzle.initialBolts, 4))
    }

    @Test
    fun fullSingleColourBoltsWin() {
        // Four full bolts, one colour each, and one empty bolt: a win.
        val puzzle = easyPuzzle(
            listOf(1, 1, 1, 1),
            listOf(2, 2, 2, 2),
            listOf(3, 3, 3, 3),
            emptyList(),
        )
        assertTrue(engine.isWon(puzzle, engine.initialState(puzzle)))
    }

    @Test
    fun boltWithTwoColoursIsNotWon() {
        // Bolt 0 is [1, 1, 2]: it holds two colours, so the level is not won, even though
        // bolt 1 is one colour and the other bolts are empty.
        val puzzle = easyPuzzle(
            listOf(1, 1, 2),
            listOf(2, 2),
            emptyList(),
            emptyList(),
        )
        assertFalse(engine.isWon(puzzle, engine.initialState(puzzle)))
        assertFalse(NutsBoltsRules.isWon(puzzle.initialBolts, 4))
    }

    @Test
    fun singleMixedBoltAmongSortedBoltsIsNotWon() {
        // Only the top nut differs: [1, 2] is mixed, so the win check must fail.
        val puzzle = easyPuzzle(
            listOf(1, 1, 1, 1),
            listOf(1, 2),
            listOf(2, 2),
            emptyList(),
        )
        assertFalse(engine.isWon(puzzle, engine.initialState(puzzle)))
    }

    @Test
    fun dealWithNoLegalMoveIsNotLostAtStart() {
        // Bolts [1,2], [2,3], [3,4], [4,1] have four distinct top colours and no empty bolt,
        // so no move is legal. The plan still says a fresh deal is not lost (no move made yet).
        val puzzle = easyPuzzle(
            listOf(1, 2),
            listOf(2, 3),
            listOf(3, 4),
            listOf(4, 1),
        )
        val start = engine.initialState(puzzle)
        assertEquals(0, start.moveCount)
        assertFalse(engine.isLost(puzzle, start))
        assertFalse(engine.isWon(puzzle, start))
    }

    @Test
    fun legalMoveThatLeavesNoLegalMoveIsLost() {
        // P = [1,2], [2,3], [3,4,3], [4,1]. Moving the top 3 from bolt 2 onto bolt 1 (top 3)
        // gives T = [1,2], [2,3,3], [3,4], [4,1]. T has distinct tops 2, 3, 4, 1, no empty
        // bolt, and is mixed, so the player is stuck: lost.
        val puzzle = easyPuzzle(
            listOf(1, 2),
            listOf(2, 3),
            listOf(3, 4, 3),
            listOf(4, 1),
        )
        val start = engine.initialState(puzzle)
        assertFalse(engine.isLost(puzzle, start))

        val stuck = engine.applyAction(start, NutsBoltsAction(2, 1))
        assertEquals(
            listOf(listOf(1, 2), listOf(2, 3, 3), listOf(3, 4), listOf(4, 1)),
            stuck.bolts,
        )
        assertFalse(engine.isWon(puzzle, stuck))
        assertTrue(engine.isLost(puzzle, stuck))
    }
}
