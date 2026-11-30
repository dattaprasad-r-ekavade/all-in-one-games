package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.TacticsBoard
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class ChessAiTest {
    @Test
    fun everyStrengthReturnsARepeatableLegalMoveAndExpertProvidesTheHint() {
        val initial = ChessEngine.initialState(ChessEngine.newMatch(73L, Pack.EASY))
        val legalMoves = ChessEngine.legalActions(initial)

        for (strength in Pack.entries) {
            val selected = requireNotNull(ChessEngine.computerAction(initial, strength))
            assertTrue(selected in legalMoves)
            assertEquals(selected, ChessEngine.computerAction(initial, strength))
        }

        assertEquals(
            ChessEngine.computerAction(initial, Pack.EXPERT),
            ChessEngine.hintAction(initial),
        )

        val afterWhiteMove = ChessEngine.applyAction(initial, Move(Cell(52), Cell(36)))
        assertEquals(PieceColor.BLACK, afterWhiteMove.board.sideToMove)
        assertFalse(ChessEngine.players(afterWhiteMove.match).first { it.id == PieceColor.BLACK.ordinal }.isHuman)
        assertNull(ChessEngine.hintAction(afterWhiteMove))
    }

    @Test
    fun strongerPacksBeatThePreviousPackInOneHundredSeatSwappedGames() {
        assumeTrue(System.getenv("WITGRID_CHESS_AI_HARNESS") == "1")
        val slowestMoveNanos = Pack.entries.associateWith { 0L }.toMutableMap()
        val timedEngine = object : MatchEngine<ChessMatch, ChessState, Move> by ChessEngine {
            override fun computerAction(state: ChessState, strength: Pack): Move? {
                val startedAt = System.nanoTime()
                return try {
                    ChessEngine.computerAction(state, strength)
                } finally {
                    val elapsed = System.nanoTime() - startedAt
                    slowestMoveNanos[strength] = maxOf(slowestMoveNanos.getValue(strength), elapsed)
                }
            }
        }
        val reports = mutableListOf<String>()
        val strongerWins = mutableListOf<Int>()

        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val report = mutableListOf<String>()
            val result = compareStrengths(
                engine = timedEngine,
                first = stronger,
                second = weaker,
                games = 100,
                seed = 73L + stronger.ordinal,
                printLine = report::add,
            )
            reports += report.single()
            strongerWins += result.firstWins
        }

        reports.forEach(::println)
        Pack.entries.forEach { strength ->
            println("${strength.name} slowest move: ${slowestMoveNanos.getValue(strength) / 1_000_000} ms")
        }
        assertTrue(strongerWins.all { it > 60 }) { reports.joinToString("\n") }
    }

    @Test
    fun twoShortEasyAgainstHardGamesAreDeterministicAndHardFindsMateInOne() {
        val moveLimit = 60
        for (game in 0..1) {
            val match = ChessMatch(
                seed = 91L + game,
                strength = Pack.HARD,
                humanColor = if (game == 0) PieceColor.WHITE else PieceColor.BLACK,
            )
            val (firstState, firstPlies) = playBoundedGame(match, moveLimit)
            val (secondState, secondPlies) = playBoundedGame(match, moveLimit)

            assertTrue(firstPlies > 0)
            assertEquals(firstPlies, secondPlies)
            assertEquals(firstState, secondState)
            assertEquals(ChessEngine.positionKey(firstState.board), firstState.positionHistory.last())
            assertTrue(firstState.halfmoveClock in 0..firstPlies)
        }

        val mateBoard = TacticsBoard.fromFen("7k/5Q2/5K2/8/8/8/8/8 w - -")
        val mateState = ChessState(
            match = ChessMatch(seed = 5L, strength = Pack.HARD),
            board = mateBoard,
            halfmoveClock = 0,
            positionHistory = listOf(ChessEngine.positionKey(mateBoard)),
        )
        val mateMove = requireNotNull(ChessEngine.computerAction(mateState, Pack.HARD))
        assertEquals(Move(Cell(13), Cell(14)), mateMove)
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(ChessEngine.applyAction(mateState, mateMove)))
    }

    private fun playBoundedGame(match: ChessMatch, moveLimit: Int): Pair<ChessState, Int> {
        var state = ChessEngine.initialState(match)
        var plies = 0
        while (ChessEngine.outcome(state) == MatchOutcome.ONGOING && plies < moveLimit) {
            val strength = if (state.board.sideToMove == PieceColor.WHITE) Pack.EASY else Pack.HARD
            val action = requireNotNull(ChessEngine.computerAction(state, strength))
            assertTrue(action in ChessEngine.legalActions(state))
            state = ChessEngine.applyAction(state, action)
            plies++
        }
        return state to plies
    }
}
