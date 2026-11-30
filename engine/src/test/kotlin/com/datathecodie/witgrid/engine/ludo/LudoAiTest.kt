package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LudoAiTest {
    @Test
    fun choosesRepeatableLegalActionsAndUsesTheExpertMoveForHints() {
        val state = position(
            seed = 91L,
            progress = listOf(
                listOf(12, 28, -1, -1),
                listOf(20, -1, -1, -1),
                listOf(7, -1, -1, -1),
                listOf(34, -1, -1, -1),
            ),
            currentPlayer = 0,
            roll = 6,
        )

        val first = checkNotNull(LudoAi.chooseAction(state, Pack.HARD))

        assertTrue(first in LudoEngine.legalActions(state))
        assertEquals(first, LudoAi.chooseAction(state, Pack.HARD))
        assertEquals(LudoAi.chooseAction(state, Pack.EXPERT), LudoEngine.hintAction(state))
    }

    @Test
    fun strongerSeatsWinMoreThanSixtyPercentAgainstTheNextLowerStrength() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val summary = playStrengthSeries(stronger, weaker, games = 100)
            assertTrue(summary.strongerWins > 60) { summary.line }
            if (stronger == Pack.EXPERT) {
                assertTrue(summary.slowestExpertMoveNanos < EXPERT_MOVE_LIMIT_NANOS) { summary.line }
            }
        }
    }

    private fun playStrengthSeries(
        stronger: Pack,
        weaker: Pack,
        games: Int,
    ): SeriesSummary {
        var strongerWins = 0
        var weakerWins = 0
        var draws = 0
        var slowestExpertMoveNanos = 0L

        repeat(games) { game ->
            val strongerPlayers = if (game % 2 == 0) setOf(0, 2) else setOf(1, 3)
            val match = LudoEngine.newMatch(seed = game.toLong() + SERIES_SEED, strength = stronger)
            var state = LudoEngine.initialState(match)
            var completed = false
            var moveCount = 0

            while (moveCount < MATCH_ACTION_LIMIT) {
                val player = LudoEngine.sideToMove(state) ?: break
                val playerStrength = if (player.id in strongerPlayers) stronger else weaker
                val startTime = System.nanoTime()
                val action = checkNotNull(LudoAi.chooseAction(state, playerStrength))
                val elapsedNanos = System.nanoTime() - startTime
                if (playerStrength == Pack.EXPERT) {
                    slowestExpertMoveNanos = maxOf(slowestExpertMoveNanos, elapsedNanos)
                }
                state = LudoEngine.applyAction(state, action)
                moveCount++
                if (state.winner != null) {
                    completed = true
                    if (checkNotNull(state.winner) in strongerPlayers) strongerWins++ else weakerWins++
                    break
                }
            }

            if (!completed) draws++
        }

        val expertTime = if (slowestExpertMoveNanos == 0L) {
            "n/a"
        } else {
            "${slowestExpertMoveNanos / NANOS_PER_MILLISECOND} ms"
        }
        val line = "$stronger vs $weaker ($games games): " +
            "strong seats win $strongerWins (${percentage(strongerWins, games)}%), " +
            "weak seats win $weakerWins (${percentage(weakerWins, games)}%), " +
            "draws $draws (${percentage(draws, games)}%), " +
            "slowest Expert move $expertTime"
        println(line)
        return SeriesSummary(strongerWins, slowestExpertMoveNanos, line)
    }

    private fun percentage(count: Int, total: Int): String {
        val tenths = count * 1_000L / total
        return "${tenths / 10}.${tenths % 10}"
    }

    private fun position(
        seed: Long,
        progress: List<List<Int>>,
        currentPlayer: Int,
        roll: Int,
    ): LudoState = LudoState(
        match = LudoMatch(seed = seed, strength = Pack.HARD),
        tokenProgress = progress,
        currentPlayer = currentPlayer,
        diceRollCount = 14,
        pendingRoll = roll,
        winner = null,
    )

    private data class SeriesSummary(
        val strongerWins: Int,
        val slowestExpertMoveNanos: Long,
        val line: String,
    )

    private companion object {
        const val MATCH_ACTION_LIMIT = 1_000
        const val NANOS_PER_MILLISECOND = 1_000_000L
        const val EXPERT_MOVE_LIMIT_NANOS = 1_000_000_000L
        const val SERIES_SEED = 68_274L
    }
}
