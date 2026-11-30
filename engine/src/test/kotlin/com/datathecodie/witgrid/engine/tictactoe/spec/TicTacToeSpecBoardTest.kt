package com.datathecodie.witgrid.engine.tictactoe.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMark
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Plan 17.4: Tic-Tac-Toe packs are 3x3 (three in a line), 5x5 (four in a line) and 7x7 (five in a
 * line). Every expected result below was worked out by hand from those rules.
 */
class TicTacToeSpecBoardTest {
    private val humanSeat = MatchPlayer(0, true)
    private val computerSeat = MatchPlayer(1, false)

    @Test
    fun packsUseThePlannedBoardSizeAndLineLength() {
        // 3x3 with three in a line, 5x5 with four, 7x7 with five. EXPERT reuses the 7x7 board.
        val expected = mapOf(Pack.EASY to (3 to 3), Pack.MEDIUM to (5 to 4), Pack.HARD to (7 to 5))
        expected.forEach { (pack, shape) ->
            val match = TicTacToeEngine.newMatch(3L, pack)
            assertEquals(shape, match.boardSize to match.winLength)
        }
        assertEquals("tictactoe", TicTacToeEngine.id)
    }

    @Test
    fun exactlyOneHumanSeatAndTheHumanMovesFirst() {
        Pack.values().forEach { pack ->
            val match = TicTacToeEngine.newMatch(8L, pack)
            assertEquals(listOf(humanSeat, computerSeat), TicTacToeEngine.players(match))
            val start = TicTacToeEngine.initialState(match)
            assertEquals(match, TicTacToeEngine.matchOf(start))
            assertEquals(humanSeat, TicTacToeEngine.sideToMove(start))
            assertOngoing(start)
        }
    }

    @Test
    fun emptyBoardOffersEveryCellAndPlacingAHumanMarkChangesOnlyThatCell() {
        listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD).forEach { pack ->
            val match = TicTacToeEngine.newMatch(4L, pack)
            val size = match.boardSize
            val start = TicTacToeEngine.initialState(match)
            assertEquals(allCells(size).toSet(), TicTacToeEngine.legalActions(start).toSet())
            assertEquals(size * size, TicTacToeEngine.legalActions(start).size)

            val target = TicTacToePosition(1, size - 2)
            val after = TicTacToeEngine.applyAction(start, target)
            assertEquals(size * size, after.board.size)
            assertEquals(TicTacToeMark.X, after.board[target.row * size + target.column])
            assertEquals(1, after.board.count { it != null })
            assertEquals(computerSeat, TicTacToeEngine.sideToMove(after))
            assertOngoing(after)
            assertEquals(size * size - 1, TicTacToeEngine.legalActions(after).size)
            assertFalse(target in TicTacToeEngine.legalActions(after))
        }
    }

    @Test
    fun occupiedCellIsNotLegalForEitherSideAndThrows() {
        val match = TicTacToeEngine.newMatch(5L, Pack.EASY)
        val afterHuman = TicTacToeEngine.applyAction(
            TicTacToeEngine.initialState(match),
            TicTacToePosition(0, 0),
        )
        assertFalse(TicTacToePosition(0, 0) in TicTacToeEngine.legalActions(afterHuman))
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(afterHuman, TicTacToePosition(0, 0))
        }

        val reply = checkNotNull(TicTacToeEngine.computerAction(afterHuman, Pack.EASY))
        val afterReply = TicTacToeEngine.applyAction(afterHuman, reply)
        assertFalse(reply in TicTacToeEngine.legalActions(afterReply))
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(afterReply, reply)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(afterReply, TicTacToePosition(0, 0))
        }
    }

    @Test
    fun positionsOutsideTheBoardAreIllegal() {
        listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD).forEach { pack ->
            val match = TicTacToeEngine.newMatch(6L, pack)
            val size = match.boardSize
            val start = TicTacToeEngine.initialState(match)
            listOf(
                TicTacToePosition(size, 0),
                TicTacToePosition(0, size),
                TicTacToePosition(-1, 0),
                TicTacToePosition(0, -1),
            ).forEach { outside ->
                assertThrows(IllegalArgumentException::class.java) {
                    TicTacToeEngine.applyAction(start, outside)
                }
            }
        }
    }

    @Test
    fun marksAlternateAndTurnsPassBetweenSeatsOnEverySize() {
        listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD).forEach { pack ->
            val match = TicTacToeEngine.newMatch(2L, pack)
            val size = match.boardSize
            val state = playCells(match, 0 to 0, 0 to 1, 1 to 0, 1 to 1)
            assertEquals(
                listOf(TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.X, TicTacToeMark.O),
                listOf(state.board[0], state.board[1], state.board[size], state.board[size + 1]),
            )
            assertEquals(humanSeat, TicTacToeEngine.sideToMove(state))
            assertEquals(4, state.board.count { it != null })
        }
    }

    @Test
    fun threeInALineWinsForTheHumanOnThreeByThreeInEveryDirection() {
        val match = TicTacToeEngine.newMatch(6L, Pack.EASY)
        // Row 0 for X: X moves (0,0), (0,1), (0,2); O sits on (1,0) and (1,1) and never has three.
        assertFinished(playCells(match, 0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2), MatchOutcome.WIN)
        // Column 0 for X: O sits on (0,1) and (1,1).
        assertFinished(playCells(match, 0 to 0, 0 to 1, 1 to 0, 1 to 1, 2 to 0), MatchOutcome.WIN)
        // Main diagonal for X: O sits on (0,1) and (0,2), which form no line with (0,0).
        assertFinished(playCells(match, 0 to 0, 0 to 1, 1 to 1, 0 to 2, 2 to 2), MatchOutcome.WIN)
        // Anti-diagonal for X: (0,2), (1,1), (2,0). O sits on (0,0) and (2,2).
        assertFinished(playCells(match, 0 to 2, 0 to 0, 1 to 1, 2 to 2, 2 to 0), MatchOutcome.WIN)
    }

    @Test
    fun threeInALineWinsForTheComputerOnThreeByThree() {
        val match = TicTacToeEngine.newMatch(6L, Pack.EASY)
        // Row 2 for O. X never has three in a line on the way.
        assertFinished(playCells(match, 0 to 0, 2 to 0, 1 to 1, 2 to 1, 0 to 1, 2 to 2), MatchOutcome.LOSS)
        // Main diagonal for O: (0,0), (1,1), (2,2). X sits on (0,1), (0,2), (1,0).
        assertFinished(playCells(match, 0 to 1, 0 to 0, 0 to 2, 1 to 1, 1 to 0, 2 to 2), MatchOutcome.LOSS)
    }

    @Test
    fun twoInALineDoesNotWinOnThreeByThree() {
        val match = TicTacToeEngine.newMatch(6L, Pack.EASY)
        // X has (0,0) and (0,1) only; the third cell (0,2) is still empty.
        assertOngoing(playCells(match, 0 to 0, 2 to 0, 0 to 1, 2 to 2))
        // X has (0,0) and (1,1) on the main diagonal; (2,2) is still empty.
        assertOngoing(playCells(match, 0 to 0, 0 to 1, 1 to 1, 0 to 2))
    }

    @Test
    fun fullThreeByThreeBoardWithNoLineIsADraw() {
        // Final board X O X / X O O / O X X. No row, column or diagonal has three equal marks.
        val match = TicTacToeEngine.newMatch(6L, Pack.EASY)
        val full = playCells(
            match,
            0 to 0, 0 to 1, 0 to 2, 1 to 1, 1 to 0, 1 to 2, 2 to 1, 2 to 0, 2 to 2,
        )
        assertEquals(listOf(TicTacToeMark.X, TicTacToeMark.O, TicTacToeMark.X), full.board.subList(0, 3))
        assertFinished(full, MatchOutcome.DRAW)
    }

    @Test
    fun fourInALineWinsOnFiveByFiveAndThreeIsNotEnough() {
        val match = TicTacToeEngine.newMatch(9L, Pack.MEDIUM)
        assertFinished(
            positionOf(match, boardOf("XXXX.", "OOO..", ".....", ".....", ".....")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("OO..O", "..X..", "..X..", "..X..", "..X..")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("XO...", ".XO..", "..XO.", "...X.", ".....")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("...XO", "..XO.", ".XO..", "X....", ".....")),
            MatchOutcome.WIN,
        )
        // O has four in row 1 (a computer win). X has only three in row 0, which does not count.
        assertFinished(
            positionOf(match, boardOf("XXX..", "OOOO.", "....X", ".....", ".....")),
            MatchOutcome.LOSS,
        )
    }

    @Test
    fun threeInALineOnFiveByFiveDoesNotWin() {
        val match = TicTacToeEngine.newMatch(9L, Pack.MEDIUM)
        assertOngoing(positionOf(match, boardOf("XXX..", "OO...", ".....", ".....", ".....")))
        assertOngoing(positionOf(match, boardOf("OOX..", "..X..", "..X..", ".....", ".....")))
        assertOngoing(positionOf(match, boardOf("XO...", ".X...", "..X..", ".....", "O....")))
        assertOngoing(positionOf(match, boardOf("...XO", "..X..", ".X...", ".....", "O....")))
    }

    @Test
    fun fullFiveByFiveBoardWithNoLineIsADraw() {
        // Rows alternate XXOOX and OOXXO. Every row, column and diagonal has runs of at most two.
        val match = TicTacToeEngine.newMatch(9L, Pack.MEDIUM)
        assertFinished(
            positionOf(match, boardOf("XXOOX", "OOXXO", "XXOOX", "OOXXO", "XXOOX")),
            MatchOutcome.DRAW,
        )
    }

    @Test
    fun fiveInALineWinsOnSevenBySevenAndFourIsNotEnough() {
        val match = TicTacToeEngine.newMatch(10L, Pack.HARD)
        assertFinished(
            positionOf(match, boardOf("XXXXX..", "OOOO...", ".......", ".......", ".......", ".......", ".......")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("OOOO...", ".......", "......X", "......X", "......X", "......X", "......X")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("XO.....", ".XO....", "..XO...", "...XO..", "....X..", ".......", ".......")),
            MatchOutcome.WIN,
        )
        assertFinished(
            positionOf(match, boardOf("OOOOX..", "...X...", "..X....", ".X.....", "X......", ".......", ".......")),
            MatchOutcome.WIN,
        )
        // X has four in row 0 with a gap at column 4, so X has no line. O has five in row 1.
        assertFinished(
            positionOf(match, boardOf("XXXX.X.", "OOOOO..", ".......", ".......", ".......", ".......", ".......")),
            MatchOutcome.LOSS,
        )
    }

    @Test
    fun fourInALineOnSevenBySevenDoesNotWin() {
        val match = TicTacToeEngine.newMatch(10L, Pack.HARD)
        assertOngoing(positionOf(match, boardOf("X.....O", "X.....O", "X.....O", "X......", ".......", ".......", ".......")))
        assertOngoing(positionOf(match, boardOf("XXXX...", "OOO....", ".......", ".......", ".......", ".......", ".......")))
        assertOngoing(positionOf(match, boardOf("XO.....", ".XO....", "..XO...", "...X...", ".......", ".......", ".......")))
    }

    @Test
    fun fullSevenBySevenBoardWithNoLineIsADraw() {
        // Rows alternate XXOOXXO and OOXXOOX. Every row, column and diagonal has runs of at most two.
        val match = TicTacToeEngine.newMatch(10L, Pack.HARD)
        assertFinished(
            positionOf(match, boardOf("XXOOXXO", "OOXXOOX", "XXOOXXO", "OOXXOOX", "XXOOXXO", "OOXXOOX", "XXOOXXO")),
            MatchOutcome.DRAW,
        )
    }

    @Test
    fun finishedMatchHasNoLegalActionsAndRejectsEveryMove() {
        val match = TicTacToeEngine.newMatch(11L, Pack.EASY)
        val won = playCells(match, 0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2)
        assertFinished(won, MatchOutcome.WIN)
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(won, TicTacToePosition(2, 2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            TicTacToeEngine.applyAction(won, TicTacToePosition(1, 2))
        }
    }
}
