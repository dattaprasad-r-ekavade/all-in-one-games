package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.ai.compareStrengths
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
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
}
