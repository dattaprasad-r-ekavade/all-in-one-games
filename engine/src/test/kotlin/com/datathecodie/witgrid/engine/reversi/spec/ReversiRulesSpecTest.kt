package com.datathecodie.witgrid.engine.reversi.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiMatch
import com.datathecodie.witgrid.engine.reversi.ReversiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Hand-made 8x8 Reversi positions checked against the standard rules (plan 17.4).
 * Cell index is row * 8 + column, with row 0 at the top. Black is player 0 (the human) and moves first.
 * Expected results were worked out by hand from the rules, not read from the engine.
 */
class ReversiRulesSpecTest {
    private val match = ReversiMatch(seed = 1L, strength = Pack.HARD)

    private fun cell(row: Int, column: Int): Int = row * 8 + column

    private fun emptyBoard(): MutableList<ReversiDisc> = MutableList(64) { ReversiDisc.EMPTY }

    private fun stateOf(board: List<ReversiDisc>, playerId: Int = 0): ReversiState =
        ReversiState(match, board.toList(), playerId)

    // The standard opening: white on d4 and e5, black on e4 and d5.
    private fun standardStart(): List<ReversiDisc> {
        val board = emptyBoard()
        board[cell(3, 3)] = ReversiDisc.WHITE
        board[cell(3, 4)] = ReversiDisc.BLACK
        board[cell(4, 3)] = ReversiDisc.BLACK
        board[cell(4, 4)] = ReversiDisc.WHITE
        return board
    }

    // Full board with the first [blackCount] cells black and the rest white.
    private fun fullBoard(blackCount: Int): List<ReversiDisc> =
        List(64) { if (it < blackCount) ReversiDisc.BLACK else ReversiDisc.WHITE }

    @Test
    fun standardStartPlacesFourDiscsAndBlackMovesFirst() {
        val initial = ReversiEngine.initialState(match)

        assertEquals(standardStart(), initial.board)
        assertEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(initial))
        assertEquals(0, ReversiEngine.sideToMove(initial)?.id)
        // Each of black's four moves brackets one white disc: d3 and c4 bracket d4, f5 and e6 bracket e5.
        val expectedMoves = setOf(cell(2, 3), cell(3, 2), cell(4, 5), cell(5, 4))
            .map { ReversiAction.Place(it) }
            .toSet()
        assertEquals(expectedMoves, ReversiEngine.legalActions(initial).toSet())
        assertEquals(4, ReversiEngine.legalActions(initial).size)
    }

    @Test
    fun placementFlipsTheBracketedDiscAndNothingElse() {
        val initial = ReversiEngine.initialState(match)
        val next = ReversiEngine.applyAction(initial, ReversiAction.Place(cell(2, 3)))

        // Black on d3 brackets white d4 against black d5, so d4 flips and e5 stays white.
        assertEquals(ReversiDisc.BLACK, next.board[cell(2, 3)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(3, 3)])
        assertEquals(ReversiDisc.WHITE, next.board[cell(4, 4)])
        assertEquals(1, ReversiEngine.sideToMove(next)?.id)
        // The input position is not changed by applying a move.
        assertEquals(ReversiDisc.WHITE, initial.board[cell(3, 3)])
    }

    @Test
    fun placementFlipsLinesInAllEightDirections() {
        val directions = listOf(
            -1 to -1, -1 to 0, -1 to 1,
            0 to -1, 0 to 1,
            1 to -1, 1 to 0, 1 to 1,
        )
        // Centre d4 (cell 27) is empty. Each direction has one white disc, then a black anchor.
        val board = emptyBoard()
        for ((rowStep, columnStep) in directions) {
            board[cell(3 + rowStep, 3 + columnStep)] = ReversiDisc.WHITE
            board[cell(3 + 2 * rowStep, 3 + 2 * columnStep)] = ReversiDisc.BLACK
        }
        val state = stateOf(board)

        assertTrue(ReversiAction.Place(cell(3, 3)) in ReversiEngine.legalActions(state))
        val next = ReversiEngine.applyAction(state, ReversiAction.Place(cell(3, 3)))

        for ((rowStep, columnStep) in directions) {
            assertEquals(ReversiDisc.BLACK, next.board[cell(3 + rowStep, 3 + columnStep)])
            assertEquals(ReversiDisc.BLACK, next.board[cell(3 + 2 * rowStep, 3 + 2 * columnStep)])
        }
        assertEquals(ReversiDisc.BLACK, next.board[cell(3, 3)])
        assertEquals(0, next.board.count { it == ReversiDisc.WHITE })
    }

    @Test
    fun placementFlipsSeveralLinesAtOnceAndLeavesUnbracketedDiscs() {
        val board = emptyBoard()
        // East: two white discs closed by a black anchor, so both flip.
        board[cell(3, 4)] = ReversiDisc.WHITE
        board[cell(3, 5)] = ReversiDisc.WHITE
        board[cell(3, 6)] = ReversiDisc.BLACK
        // South: one white disc closed by black, so it flips.
        board[cell(4, 3)] = ReversiDisc.WHITE
        board[cell(5, 3)] = ReversiDisc.BLACK
        // North: white disc with an empty square beyond it, so it does not flip.
        board[cell(2, 3)] = ReversiDisc.WHITE
        val state = stateOf(board)

        val next = ReversiEngine.applyAction(state, ReversiAction.Place(cell(3, 3)))

        assertEquals(ReversiDisc.BLACK, next.board[cell(3, 3)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(3, 4)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(3, 5)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(4, 3)])
        assertEquals(ReversiDisc.WHITE, next.board[cell(2, 3)])
        assertEquals(ReversiDisc.EMPTY, next.board[cell(1, 3)])
        assertEquals(6, next.board.count { it == ReversiDisc.BLACK })
        assertEquals(1, next.board.count { it == ReversiDisc.WHITE })
    }

    @Test
    fun cornerPlacementFlipsAlongBothEdges() {
        val board = emptyBoard()
        // Corner a1 (cell 0): flips b1 toward c1, and a2 toward a3.
        board[cell(0, 1)] = ReversiDisc.WHITE
        board[cell(0, 2)] = ReversiDisc.BLACK
        board[cell(1, 0)] = ReversiDisc.WHITE
        board[cell(2, 0)] = ReversiDisc.BLACK
        val next = ReversiEngine.applyAction(stateOf(board), ReversiAction.Place(cell(0, 0)))

        assertEquals(ReversiDisc.BLACK, next.board[cell(0, 0)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(0, 1)])
        assertEquals(ReversiDisc.BLACK, next.board[cell(1, 0)])
        assertEquals(5, next.board.count { it == ReversiDisc.BLACK })
    }

    @Test
    fun linesDoNotWrapFromOneRowToTheNext() {
        val board = emptyBoard()
        // Black plays row 3, column 6. East of it is white at column 7 and then the board edge.
        // Cell 32 (row 4, column 0) is black; a wrapping scan would treat it as the anchor and flip column 7.
        board[cell(3, 7)] = ReversiDisc.WHITE
        board[cell(4, 0)] = ReversiDisc.BLACK
        // The only real flip is south: white at row 4 closed by black at row 5.
        board[cell(4, 6)] = ReversiDisc.WHITE
        board[cell(5, 6)] = ReversiDisc.BLACK
        val next = ReversiEngine.applyAction(stateOf(board), ReversiAction.Place(cell(3, 6)))

        assertEquals(ReversiDisc.BLACK, next.board[cell(4, 6)])
        assertEquals(ReversiDisc.WHITE, next.board[cell(3, 7)])
    }

    @Test
    fun placementThatFlipsNothingIsNotLegal() {
        val initial = ReversiEngine.initialState(match)

        // a1 touches no white disc at all.
        assertFalse(ReversiAction.Place(cell(0, 0)) in ReversiEngine.legalActions(initial))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(initial, ReversiAction.Place(cell(0, 0)))
        }
        // c3 touches white d4, but the line from c3 through d4 and e5 ends in white and then an empty square.
        assertFalse(ReversiAction.Place(cell(2, 2)) in ReversiEngine.legalActions(initial))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(initial, ReversiAction.Place(cell(2, 2)))
        }
    }

    @Test
    fun occupiedSquareIsNotLegal() {
        val initial = ReversiEngine.initialState(match)

        assertFalse(ReversiAction.Place(cell(3, 3)) in ReversiEngine.legalActions(initial))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(initial, ReversiAction.Place(cell(3, 3)))
        }
    }

    @Test
    fun passIsLegalOnlyWhenNoPlacementExists() {
        val board = emptyBoard()
        // Black has no placement: the only white disc is in the corner, with nothing black beyond it.
        // White can place on c1, which brackets black b1 against white a1.
        board[cell(0, 0)] = ReversiDisc.WHITE
        board[cell(0, 1)] = ReversiDisc.BLACK
        val state = stateOf(board, playerId = 0)

        assertEquals(listOf(ReversiAction.Pass), ReversiEngine.legalActions(state))
        val next = ReversiEngine.applyAction(state, ReversiAction.Pass)

        assertEquals(1, ReversiEngine.sideToMove(next)?.id)
        assertEquals(state.board, next.board)
        assertEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(next))
        assertTrue(ReversiAction.Place(cell(0, 2)) in ReversiEngine.legalActions(next))
    }

    @Test
    fun passIsIllegalWhileAPlacementExists() {
        val initial = ReversiEngine.initialState(match)

        assertFalse(ReversiAction.Pass in ReversiEngine.legalActions(initial))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(initial, ReversiAction.Pass)
        }
    }

    @Test
    fun gameEndsWhenNeitherSideCanMove() {
        val board = emptyBoard()
        // Black at a1 and white at h8 touch nothing they can bracket, so neither side can place.
        board[cell(0, 0)] = ReversiDisc.BLACK
        board[cell(7, 7)] = ReversiDisc.WHITE
        val state = stateOf(board)

        assertNull(ReversiEngine.sideToMove(state))
        assertTrue(ReversiEngine.legalActions(state).isEmpty())
        assertEquals(MatchOutcome.DRAW, ReversiEngine.outcome(state))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(state, ReversiAction.Pass)
        }
    }

    @Test
    fun fullBoardWithMoreBlackDiscsIsAHumanWin() {
        // 40 black against 24 white. Black is the human, so the outcome is WIN.
        val state = stateOf(fullBoard(blackCount = 40))

        assertNull(ReversiEngine.sideToMove(state))
        assertTrue(ReversiEngine.legalActions(state).isEmpty())
        assertEquals(MatchOutcome.WIN, ReversiEngine.outcome(state))
    }

    @Test
    fun fullBoardWithMoreWhiteDiscsIsAHumanLoss() {
        // 24 black against 40 white. The computer (white) has more discs, so the human loses.
        val state = stateOf(fullBoard(blackCount = 24), playerId = 1)

        assertNull(ReversiEngine.sideToMove(state))
        assertTrue(ReversiEngine.legalActions(state).isEmpty())
        assertEquals(MatchOutcome.LOSS, ReversiEngine.outcome(state))
    }

    @Test
    fun equalDiscCountOnAFullBoardIsADraw() {
        // 32 black against 32 white.
        val state = stateOf(fullBoard(blackCount = 32))

        assertNull(ReversiEngine.sideToMove(state))
        assertTrue(ReversiEngine.legalActions(state).isEmpty())
        assertEquals(MatchOutcome.DRAW, ReversiEngine.outcome(state))
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val initial = ReversiEngine.initialState(match)
        val illegal = listOf(
            ReversiAction.Place(-1),
            ReversiAction.Place(64),
            ReversiAction.Place(cell(0, 0)),
            ReversiAction.Place(cell(3, 3)),
            ReversiAction.Pass,
        )

        for (action in illegal) {
            assertThrows(IllegalArgumentException::class.java) {
                ReversiEngine.applyAction(initial, action)
            }
        }
    }

    @Test
    fun boardMustHaveExactlyEightByEightCells() {
        assertThrows(IllegalArgumentException::class.java) {
            ReversiState(match, List(63) { ReversiDisc.EMPTY }, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReversiState(match, List(65) { ReversiDisc.EMPTY }, 0)
        }
    }

    @Test
    fun playerIdMustBeZeroOrOne() {
        assertThrows(IllegalArgumentException::class.java) {
            ReversiState(match, List(64) { ReversiDisc.EMPTY }, 2)
        }
    }
}
