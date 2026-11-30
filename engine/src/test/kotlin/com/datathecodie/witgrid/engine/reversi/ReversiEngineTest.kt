package com.datathecodie.witgrid.engine.reversi

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReversiEngineTest {
    @Test
    fun openingHasTheStandardSetupAndFourRowMajorMoves() {
        val match = ReversiEngine.newMatch(seed = 93L, strength = Pack.HARD)
        val state = ReversiEngine.initialState(match)

        assertEquals("reversi", ReversiEngine.id)
        assertEquals(match, ReversiEngine.matchOf(state))
        assertEquals(listOf(0, 1), ReversiEngine.players(match).map { it.id })
        assertTrue(ReversiEngine.players(match).first().isHuman)
        assertFalse(ReversiEngine.players(match).last().isHuman)
        assertEquals(0, ReversiEngine.sideToMove(state)?.id)
        assertEquals(
            listOf(19, 26, 37, 44).map { ReversiAction.Place(it) },
            ReversiEngine.legalActions(state),
        )
        assertEquals(ReversiDisc.WHITE, state.board[27])
        assertEquals(ReversiDisc.BLACK, state.board[28])
        assertEquals(ReversiDisc.BLACK, state.board[35])
        assertEquals(ReversiDisc.WHITE, state.board[36])
        assertEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(state))
        assertEquals(ReversiAction.Place(19), ReversiEngine.hintAction(state))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(state, ReversiAction.Pass)
        }
    }

    @Test
    fun placementFlipsTheBracketedDiscAndLeavesTheInputUntouched() {
        val initial = ReversiEngine.initialState(ReversiEngine.newMatch(1L, Pack.EASY))
        val next = ReversiEngine.applyAction(initial, ReversiAction.Place(19))

        assertEquals(ReversiDisc.BLACK, next.board[19])
        assertEquals(ReversiDisc.BLACK, next.board[27])
        assertEquals(ReversiDisc.WHITE, initial.board[27])
        assertEquals(1, ReversiEngine.sideToMove(next)?.id)
        assertEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(next))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(initial, ReversiAction.Place(0))
        }
    }

    @Test
    fun placementFlipsEveryBracketedDirectionWithoutWrappingEdges() {
        val board = MutableList(64) { ReversiDisc.EMPTY }
        val target = 3 * 8 + 3
        val directions = listOf(
            -1 to -1,
            -1 to 0,
            -1 to 1,
            0 to -1,
            0 to 1,
            1 to -1,
            1 to 0,
            1 to 1,
        )
        for ((rowStep, columnStep) in directions) {
            board[(3 + rowStep) * 8 + 3 + columnStep] = ReversiDisc.WHITE
            board[(3 + 2 * rowStep) * 8 + 3 + 2 * columnStep] = ReversiDisc.BLACK
        }
        val state = ReversiState(ReversiEngine.newMatch(2L, Pack.EASY), board, currentPlayerId = 0)

        assertTrue(ReversiAction.Place(target) in ReversiEngine.legalActions(state))
        val next = ReversiEngine.applyAction(state, ReversiAction.Place(target))
        for ((rowStep, columnStep) in directions) {
            assertEquals(ReversiDisc.BLACK, next.board[(3 + rowStep) * 8 + 3 + columnStep])
        }
        assertEquals(ReversiDisc.EMPTY, state.board[target])
    }

    @Test
    fun aPlayerWithNoPlacementMustPassAndTheMatchEndsWhenNeitherCanMove() {
        val match = ReversiEngine.newMatch(7L, Pack.MEDIUM)
        val board = MutableList(64) { ReversiDisc.EMPTY }
        board[0] = ReversiDisc.WHITE
        board[1] = ReversiDisc.BLACK
        val noBlackMove = ReversiState(match, board, currentPlayerId = 0)

        assertEquals(listOf(ReversiAction.Pass), ReversiEngine.legalActions(noBlackMove))
        val afterFirstPass = ReversiEngine.applyAction(noBlackMove, ReversiAction.Pass)
        assertEquals(listOf(ReversiAction.Place(2)), ReversiEngine.legalActions(afterFirstPass))
        val ended = ReversiEngine.applyAction(afterFirstPass, ReversiAction.Place(2))

        assertEquals(MatchOutcome.LOSS, ReversiEngine.outcome(ended))
        assertNull(ReversiEngine.sideToMove(ended))
        assertTrue(ReversiEngine.legalActions(ended).isEmpty())
        assertNull(ReversiEngine.computerAction(ended, Pack.EXPERT))
        assertNull(ReversiEngine.hintAction(ended))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.applyAction(ended, ReversiAction.Pass)
        }
    }

    @Test
    fun terminalScoresAreFromTheHumanBlackPerspective() {
        val match = ReversiEngine.newMatch(-12L, Pack.EXPERT)
        val blackWin = ReversiState(match, List(64) { ReversiDisc.BLACK }, 1)
        val whiteWin = ReversiState(match, List(64) { ReversiDisc.WHITE }, 0)
        val draw = ReversiState(
            match,
            List(64) { index -> if (index % 2 == 0) ReversiDisc.BLACK else ReversiDisc.WHITE },
            0,
        )

        assertEquals(MatchOutcome.WIN, ReversiEngine.outcome(blackWin))
        assertEquals(MatchOutcome.LOSS, ReversiEngine.outcome(whiteWin))
        assertEquals(MatchOutcome.DRAW, ReversiEngine.outcome(draw))
    }

    @Test
    fun stateCodecPreservesMatchDefinitionPositionAndOpponentChoice() {
        val initial = ReversiEngine.initialState(ReversiEngine.newMatch(923L, Pack.HARD))
        val state = ReversiEngine.applyAction(initial, ReversiAction.Place(19))
        val encoded = ReversiEngine.encodeState(state)
        val restored = ReversiEngine.decodeState(encoded)

        assertEquals(state, restored)
        assertEquals(state.match, ReversiEngine.matchOf(restored))
        assertEquals(encoded.toList(), ReversiEngine.encodeState(restored).toList())
        assertEquals(ReversiEngine.computerAction(state, Pack.HARD), ReversiEngine.computerAction(restored, Pack.HARD))
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.decodeState(encoded.copyOf(5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReversiEngine.decodeState(encoded + byteArrayOf(0))
        }
    }

    @Test
    fun everyStrengthReturnsARepeatableLegalChoiceAndHintsUseExpert() {
        val initial = ReversiEngine.initialState(ReversiEngine.newMatch(381L, Pack.EASY))
        val legalActions = ReversiEngine.legalActions(initial)

        for (strength in Pack.entries) {
            val choice = checkNotNull(ReversiEngine.computerAction(initial, strength))
            assertTrue(choice in legalActions)
            assertEquals(choice, ReversiEngine.computerAction(initial, strength))
        }
        assertEquals(
            ReversiEngine.computerAction(initial, Pack.EXPERT),
            ReversiEngine.hintAction(initial),
        )

        val computerTurn = ReversiEngine.applyAction(initial, ReversiAction.Place(19))
        assertNull(ReversiEngine.hintAction(computerTurn))
    }

    @Test
    fun aForcedPassIsBothTheComputerChoiceAndTheHumanHint() {
        val match = ReversiEngine.newMatch(74L, Pack.MEDIUM)
        val board = MutableList(64) { ReversiDisc.EMPTY }
        board[0] = ReversiDisc.WHITE
        board[1] = ReversiDisc.BLACK
        val noBlackMove = ReversiState(match, board, currentPlayerId = 0)

        assertEquals(ReversiAction.Pass, ReversiEngine.computerAction(noBlackMove, Pack.EASY))
        assertEquals(ReversiAction.Pass, ReversiEngine.hintAction(noBlackMove))
    }

    @Test
    fun stateRejectsInvalidBoardAndPlayer() {
        val match = ReversiEngine.newMatch(0L, Pack.EASY)
        assertThrows(IllegalArgumentException::class.java) { ReversiState(match, emptyList(), 0) }
        assertThrows(IllegalArgumentException::class.java) {
            ReversiState(match, List(64) { ReversiDisc.EMPTY }, 2)
        }
    }
}
