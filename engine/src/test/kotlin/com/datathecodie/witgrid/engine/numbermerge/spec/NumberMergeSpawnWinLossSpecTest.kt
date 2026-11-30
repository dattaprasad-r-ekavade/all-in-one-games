package com.datathecodie.witgrid.engine.numbermerge.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeRules
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spawn, win and lost rules from plan 17.3 (Number Merge). A new tile spawns after a real move only,
 * from the state's SplitMix64. A level is won when the pack target appears and lost when no swipe moves.
 */
class NumberMergeSpawnWinLossSpecTest {
    private val engine = NumberMergeEngine

    /** Rows that alternate 2 and 4 with no equal neighbour in any row or column: no swipe moves anything. */
    private val lockedBoard = listOf(
        listOf(2, 4, 2, 4),
        listOf(4, 2, 4, 2),
        listOf(2, 4, 2, 4),
        listOf(4, 2, 4, 2),
    )

    /** Full board whose only legal move is the 2,2 pair in row 0 (every other neighbour differs). */
    private val fullBoardWithOnePair = listOf(
        listOf(2, 2, 4, 8),
        listOf(4, 8, 2, 4),
        listOf(8, 4, 8, 2),
        listOf(2, 8, 4, 8),
    )

    @Test
    fun dealStartIsNotLostOnAnyPack() {
        for (pack in Pack.values()) {
            val start = engine.initialState(puzzleFor(pack))
            assertFalse(engine.isLost(puzzleFor(pack), start), "Deal start must not be lost for ${pack.name}")
            assertFalse(engine.isWon(puzzleFor(pack), start), "Deal start must not be won for ${pack.name}")
            assertEquals(0, start.moveCount)
        }
    }

    @Test
    fun lockedBoardAtDealStartIsStillNotLost() {
        // The lost rule only applies after a move, so a board with no moves at moveCount 0 is not lost.
        val state = stateOf(Pack.MEDIUM, lockedBoard, moveCount = 0, draws = 0)
        assertFalse(engine.isLost(state.puzzle, state))
    }

    @Test
    fun boardIsFiveByFiveOnEasyAndFourByFourOnTheRest() {
        assertEquals(5, engine.initialState(puzzleFor(Pack.EASY)).tiles.size)
        assertEquals(4, engine.initialState(puzzleFor(Pack.MEDIUM)).tiles.size)
        assertEquals(4, engine.initialState(puzzleFor(Pack.HARD)).tiles.size)
        assertEquals(4, engine.initialState(puzzleFor(Pack.EXPERT)).tiles.size)
    }

    @Test
    fun swipeThatChangesNothingIsRejectedAsNotAMove() {
        // 2 and 4 already sit at the left wall with no merge, so LEFT changes nothing.
        val state = stateOf(Pack.MEDIUM, rowsWithFirstRow(listOf(2, 4, 0, 0)), moveCount = 0, draws = 0)
        assertEquals(state.tiles, NumberMergeRules.swipe(state.tiles, NumberMergeAction.LEFT))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, NumberMergeAction.LEFT)
        }
    }

    @Test
    fun realMoveSpawnsExactlyOneTileAfterTheSlide() {
        // Row 0 is [2,2,0,0]: LEFT merges to [4,0,0,0], then one new 2 or 4 appears on an empty cell.
        val start = stateOf(Pack.MEDIUM, rowsWithFirstRow(listOf(2, 2, 0, 0)), moveCount = 0, draws = 0)
        val slid = NumberMergeRules.swipe(start.tiles, NumberMergeAction.LEFT)
        val next = engine.applyAction(start, NumberMergeAction.LEFT)

        assertEquals(1, next.moveCount)
        assertEquals(1, slid.flatten().count { it != 0 })
        assertEquals(2, next.tiles.flatten().count { it != 0 })

        val changedCells = cellsThatDiffer(slid, next.tiles)
        assertEquals(1, changedCells.size, "Exactly one spawned tile after a real move")
        val (row, column) = changedCells.single()
        assertEquals(0, slid[row][column], "The spawn lands on an empty cell")
        assertTrue(next.tiles[row][column] == 2 || next.tiles[row][column] == 4, "Spawned tile is 2 or 4")
    }

    @Test
    fun randomDrawCountAdvancesOnlyOnRealMoves() {
        val start = stateOf(Pack.MEDIUM, rowsWithFirstRow(listOf(2, 2, 0, 0)), moveCount = 0, draws = 0)
        val next = engine.applyAction(start, NumberMergeAction.LEFT)
        assertTrue(next.randomDrawCount > start.randomDrawCount, "A real move consumes SplitMix64 values")
    }

    @Test
    fun sameStateAndSameSwipeGiveTheSameSpawn() {
        val start = stateOf(Pack.HARD, rowsWithFirstRow(listOf(2, 2, 0, 0)), moveCount = 0, draws = 4)
        val first = engine.applyAction(start, NumberMergeAction.LEFT)
        val second = engine.applyAction(start, NumberMergeAction.LEFT)
        assertEquals(first, second)
        assertEquals(first.tiles, second.tiles)
    }

    @Test
    fun winsWhenThePackTargetTileAppears() {
        // Easy target 256 on a 5x5 board.
        assertTrue(engine.isWon(puzzleFor(Pack.EASY), stateOf(Pack.EASY, singleTileBoard(5, 256), 1, 4)))
        // Medium target 512: 256 is not enough.
        assertFalse(engine.isWon(puzzleFor(Pack.MEDIUM), stateOf(Pack.MEDIUM, singleTileBoard(4, 256), 1, 4)))
        assertTrue(engine.isWon(puzzleFor(Pack.MEDIUM), stateOf(Pack.MEDIUM, singleTileBoard(4, 512), 1, 4)))
        // Hard target 1024: 512 is not enough.
        assertFalse(engine.isWon(puzzleFor(Pack.HARD), stateOf(Pack.HARD, singleTileBoard(4, 512), 1, 4)))
        assertTrue(engine.isWon(puzzleFor(Pack.HARD), stateOf(Pack.HARD, singleTileBoard(4, 1024), 1, 4)))
        // Expert target: half the target is not enough.
        assertFalse(engine.isWon(puzzleFor(Pack.EXPERT), stateOf(Pack.EXPERT, singleTileBoard(4, 2048), 1, 4)))
        assertTrue(engine.isWon(puzzleFor(Pack.EXPERT), stateOf(Pack.EXPERT, singleTileBoard(4, 4096), 1, 4)))
    }

    @Test
    fun winsWhenAMergeCreatesTheTarget() {
        // Hard: 512 + 512 merges into the 1024 target on the swipe.
        val start = stateOf(Pack.HARD, rowsWithFirstRow(listOf(512, 512, 0, 0)), moveCount = 0, draws = 0)
        assertFalse(engine.isWon(start.puzzle, start))
        val won = engine.applyAction(start, NumberMergeAction.LEFT)
        assertTrue(engine.isWon(won.puzzle, won))
    }

    @Test
    fun lostWhenNoSwipeMovesAnything() {
        val state = stateOf(Pack.MEDIUM, lockedBoard, moveCount = 1, draws = 0)
        assertTrue(engine.isLost(state.puzzle, state))
        assertFalse(engine.isWon(state.puzzle, state))
        for (action in NumberMergeAction.values()) {
            assertThrows(IllegalArgumentException::class.java) {
                engine.applyAction(state, action)
            }
        }
    }

    @Test
    fun fullBoardWithAMergeIsNotLost() {
        // A full board is not lost while a pair of equal neighbours can still merge.
        val state = stateOf(Pack.MEDIUM, fullBoardWithOnePair, moveCount = 1, draws = 0)
        assertFalse(engine.isLost(state.puzzle, state))
        val next = engine.applyAction(state, NumberMergeAction.LEFT)
        assertTrue(next.tiles[0][0] == 4, "The 2,2 pair in row 0 merges into 4")
    }

    private fun puzzleFor(pack: Pack): NumberMergePuzzle = NumberMergePuzzle("nm-spec-${pack.name}", pack, "d1", 7L)

    private fun stateOf(pack: Pack, tiles: List<List<Int>>, moveCount: Int, draws: Int): NumberMergeState =
        NumberMergeState(puzzleFor(pack), tiles, moveCount, draws)

    /** A square board whose first row is [values] and whose other rows are empty. */
    private fun rowsWithFirstRow(values: List<Int>): List<List<Int>> {
        val size = values.size
        return listOf(values) + List(size - 1) { List(size) { 0 } }
    }

    /** A square board with [value] in the top-left corner and empty elsewhere. */
    private fun singleTileBoard(size: Int, value: Int): List<List<Int>> =
        List(size) { row -> List(size) { column -> if (row == 0 && column == 0) value else 0 } }

    private fun cellsThatDiffer(before: List<List<Int>>, after: List<List<Int>>): List<Pair<Int, Int>> =
        before.indices.flatMap { row ->
            before[row].indices.filter { column -> before[row][column] != after[row][column] }.map { column -> row to column }
        }
}
