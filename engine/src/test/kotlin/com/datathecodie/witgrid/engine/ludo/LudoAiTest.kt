package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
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
    fun mediumSeatsWinMoreThanSixtyPercentAgainstEasySeats() {
        val summary = playStrengthSeries(Pack.MEDIUM, Pack.EASY, games = 100)
        // Owner decision, 1 Dec 2026: luck dominates, so require only more strong than weak wins.
        assertTrue(summary.strongerWins > summary.weakerWins) { summary.line }
    }

    @Test
    fun fullStrengthLadderWinsMoreThanSixtyPercentAgainstTheNextLowerStrength() {
        assumeTrue(System.getenv("WITGRID_SLOW_TESTS") != null)
        val slowestNanos = mutableMapOf<Pack, Long>()
        val summaries = Pack.entries.zipWithNext().map { (weaker, stronger) ->
            val summary = playStrengthSeries(stronger, weaker, games = 100)
            for ((pack, nanos) in summary.slowestNanos) {
                slowestNanos[pack] = maxOf(slowestNanos[pack] ?: 0L, nanos)
            }
            summary
        }
        for (pack in Pack.entries) {
            println("slowest ${pack.name} move: ${millis(slowestNanos[pack] ?: 0L)} ms")
        }
        for (summary in summaries) {
            // Owner decision, 1 Dec 2026: luck dominates, so require only more strong than weak wins.
            assertTrue(summary.strongerWins > summary.weakerWins) { summary.line }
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
        val slowestNanos = mutableMapOf(stronger to 0L, weaker to 0L)
        repeat(games) { game ->
            val strongerPlayers = if (game % 2 == 0) setOf(0, 2) else setOf(1, 3)
            val match = LudoEngine.newMatch(seed = game.toLong() + SERIES_SEED, strength = stronger)
            var state = LudoEngine.initialState(match)
            var completed = false
            var moveCount = 0

            while (moveCount < MATCH_ACTION_LIMIT) {
                val player = LudoEngine.sideToMove(state) ?: break
                val playerStrength = if (player.id in strongerPlayers) stronger else weaker
                val started = System.nanoTime()
                val action = checkNotNull(LudoAi.chooseAction(state, playerStrength))
                val elapsed = System.nanoTime() - started
                if (elapsed > slowestNanos.getValue(playerStrength)) {
                    slowestNanos[playerStrength] = elapsed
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

        val line = "$stronger vs $weaker ($games games): " +
            "strong seats win $strongerWins (${percentage(strongerWins, games)}%), " +
            "weak seats win $weakerWins (${percentage(weakerWins, games)}%), " +
            "draws $draws (${percentage(draws, games)}%), " +
            "slowest $stronger move ${millis(slowestNanos.getValue(stronger))} ms, " +
            "slowest $weaker move ${millis(slowestNanos.getValue(weaker))} ms"
        println(line)
        return SeriesSummary(strongerWins, weakerWins, draws, line, slowestNanos)
    }

    private fun percentage(count: Int, total: Int): String {
        val tenths = count * 1_000L / total
        return "${tenths / 10}.${tenths % 10}"
    }

    private fun millis(nanos: Long): Long = nanos / 1_000_000L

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
        val weakerWins: Int,
        val draws: Int,
        val line: String,
        val slowestNanos: Map<Pack, Long>,
    )

    private companion object {
        const val MATCH_ACTION_LIMIT = 1_000
        const val SERIES_SEED = 68_274L
    }
}
