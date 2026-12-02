package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class CrazyEightsAiTest {
    @Test
    fun everyPackChoosesARepeatableLegalActionAndExpertProvidesTheHint() {
        val match = CrazyEightsEngine.newMatch(seed = 824L, strength = Pack.EASY)
        val state = CrazyEightsEngine.initialState(match)
        val legalActions = CrazyEightsEngine.legalActions(state)

        for (pack in Pack.entries) {
            val started = System.nanoTime()
            val first = requireNotNull(CrazyEightsEngine.computerAction(state, pack))
            val elapsed = System.nanoTime() - started
            val second = requireNotNull(CrazyEightsEngine.computerAction(state, pack))

            assertTrue(first in legalActions)
            assertEquals(first, second)
            assertTrue(elapsed >= 0L)
        }

        assertEquals(
            CrazyEightsEngine.computerAction(state, Pack.EXPERT),
            CrazyEightsEngine.hintAction(state),
        )
    }

    @Test
    fun determinisationPreservesVisibleCardsAndPileSizesAndReplaysBySeed() {
        val state = CrazyEightsEngine.initialState(
            CrazyEightsEngine.newMatch(seed = 97L, strength = Pack.MEDIUM),
        )
        val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
        val first = CrazyEightsAi.determinise(state, player, SplitMix64(441L))
        val second = CrazyEightsAi.determinise(state, player, SplitMix64(441L))
        val allIds = first.hands.flatten().map { it.id } + first.stock.map { it.id } + first.discard.map { it.id }

        assertEquals(first, second)
        assertEquals(state.hands[player.id], first.hands[player.id])
        assertEquals(state.discard, first.discard)
        assertEquals(state.hands.map { it.size }, first.hands.map { it.size })
        assertEquals(state.stock.size, first.stock.size)
        assertEquals(CrazyEightsRules.TOTAL_CARDS, allIds.size)
        assertEquals(CrazyEightsRules.TOTAL_CARDS, allIds.toSet().size)
    }

    @Test
    fun easyAndHardCompleteFourLegalMatches() {
        repeat(4) { gameIndex ->
            val strongerSeats = if (gameIndex % 2 == 0) setOf(0, 2) else setOf(1, 3)
            var state = CrazyEightsEngine.initialState(
                CrazyEightsEngine.newMatch(seed = 31_700L + gameIndex, strength = Pack.EASY),
            )
            var moves = 0
            while (CrazyEightsEngine.sideToMove(state) != null && moves < CrazyEightsRules.ACTION_LIMIT) {
                val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
                val strength = if (player.id in strongerSeats) Pack.HARD else Pack.EASY
                val action = requireNotNull(CrazyEightsEngine.computerAction(state, strength))
                assertTrue(action in CrazyEightsEngine.legalActions(state))
                state = CrazyEightsEngine.applyAction(state, action)
                moves++
            }
            assertTrue(CrazyEightsEngine.outcome(state) != MatchOutcome.ONGOING, "game $gameIndex did not end")
            assertTrue(moves <= CrazyEightsRules.ACTION_LIMIT)
        }
    }

    @Test
    fun simulatedRecycleUsesTheSearchRng() {
        val deck = CrazyEightsRules.createDeck()
        val top = deck.single { it.suit == Suit.HEARTS && it.rank == 2 }
        val recyclable = listOf(
            deck.single { it.suit == Suit.CLUBS && it.rank == 3 },
            deck.single { it.suit == Suit.CLUBS && it.rank == 4 },
            deck.single { it.suit == Suit.CLUBS && it.rank == 5 },
        )
        val state = CrazyEightsState(
            match = CrazyEightsMatch(19L, Pack.HARD),
            hands = listOf(
                listOf(deck.single { it.suit == Suit.SPADES && it.rank == 9 }),
                listOf(deck.single { it.suit == Suit.SPADES && it.rank == 4 }),
                listOf(deck.single { it.suit == Suit.SPADES && it.rank == 5 }),
                listOf(deck.single { it.suit == Suit.SPADES && it.rank == 6 }),
            ),
            stock = emptyList(),
            discard = recyclable + top,
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )
        val simulated = CrazyEightsAi.applySimulated(state, CrazyEightsAction.Draw, SplitMix64(86L))
        val expected = fisherYates(recyclable, SplitMix64(86L))

        assertEquals(expected.last(), simulated.hands[0].last())
        assertEquals(expected.dropLast(1), simulated.stock)
        assertEquals(listOf(top), simulated.discard)
        assertEquals(
            CrazyEightsRules.applyAction(state, CrazyEightsAction.Draw),
            CrazyEightsRules.applyAction(state, CrazyEightsAction.Draw),
        )
    }

    @Test
    fun unfinishedHarnessMatchIsAFailure() {
        val error = assertThrows(IllegalStateException::class.java) {
            requireFinished(MatchOutcome.ONGOING)
        }
        assertTrue(error.message?.contains("Unfinished") == true)
    }

    @Test
    fun strengthHarnessComparesAdjacentPacksInOneHundredBalancedMatches() {
        assumeTrue(System.getenv("WITGRID_CRAZYEIGHTS_AI_HARNESS") == "1")
        // Measure every pair before asserting, so the first miss does not hide the other two.
        val results = mutableListOf<HarnessResult>()
        for (index in 1 until Pack.entries.size) {
            val stronger = Pack.entries[index]
            val weaker = Pack.entries[index - 1]
            val result = runBalancedHarness(stronger, weaker, seed = 31_700L + index)
            val line = "${stronger.name} vs ${weaker.name}: " +
                "strong wins ${result.strongWins}/100, weak wins ${result.weakWins}/100, " +
                "draws ${result.draws}/100, " +
                "slowest ${stronger.name} move ${result.slowestStrongNanos} ns, " +
                "slowest ${weaker.name} move ${result.slowestWeakNanos} ns"
            println(line)
            results.add(result)
        }
        for (result in results) {
            val line = "${result.stronger.name} vs ${result.weaker.name}"
            assertEquals(100, result.strongWins + result.weakWins + result.draws, line)
            // Owner decision (1 Dec 2026): dice and draw luck lower the required strength margin.
            assertTrue(result.strongWins > result.weakWins) { line }
            assertTrue(result.slowestStrongNanos < NANOSECONDS_PER_SECOND) { line }
            assertTrue(result.slowestWeakNanos < NANOSECONDS_PER_SECOND) { line }
            if (result.stronger == Pack.EXPERT) assertTrue(result.slowestStrongNanos > 0L) { line }
        }
    }
}

private data class HarnessResult(
    val stronger: Pack,
    val weaker: Pack,
    val strongWins: Int,
    val weakWins: Int,
    val draws: Int,
    val slowestStrongNanos: Long,
    val slowestWeakNanos: Long,
)

private fun requireFinished(outcome: MatchOutcome): MatchOutcome {
    if (outcome == MatchOutcome.ONGOING) error("Unfinished match")
    return outcome
}

private fun runBalancedHarness(stronger: Pack, weaker: Pack, seed: Long): HarnessResult {
    var strongWins = 0
    var weakWins = 0
    var draws = 0
    var slowestStrongNanos = 0L
    var slowestWeakNanos = 0L

    repeat(HARNESS_GAMES) { gameIndex ->
        val strongerSeats = if (gameIndex % 2 == 0) setOf(0, 2) else setOf(1, 3)
        val match = CrazyEightsEngine.newMatch(seed = seed + gameIndex, strength = stronger)
        var state = CrazyEightsEngine.initialState(match)
        var moves = 0

        while (CrazyEightsEngine.sideToMove(state) != null && moves < CrazyEightsRules.ACTION_LIMIT) {
            val player = requireNotNull(CrazyEightsEngine.sideToMove(state))
            val strength = if (player.id in strongerSeats) stronger else weaker
            val started = System.nanoTime()
            val action = requireNotNull(CrazyEightsEngine.computerAction(state, strength))
            val elapsed = System.nanoTime() - started
            if (strength == stronger && elapsed > slowestStrongNanos) slowestStrongNanos = elapsed
            if (strength == weaker && elapsed > slowestWeakNanos) slowestWeakNanos = elapsed
            state = CrazyEightsEngine.applyAction(state, action)
            moves++
        }

        val outcome = requireFinished(CrazyEightsEngine.outcome(state))
        val winner = state.winner
        when {
            winner != null && winner in strongerSeats -> strongWins++
            winner != null -> weakWins++
            state.moveCount >= CrazyEightsRules.ACTION_LIMIT -> {
                val fewest = state.hands.minOf { it.size }
                val leaders = state.hands.indices.filter { state.hands[it].size == fewest }
                val strongLeads = leaders.any { it in strongerSeats }
                val weakLeads = leaders.any { it !in strongerSeats }
                when {
                    strongLeads && weakLeads -> draws++
                    strongLeads -> strongWins++
                    else -> weakWins++
                }
            }
            outcome == MatchOutcome.DRAW -> draws++
            else -> error("Unfinished match")
        }
    }

    return HarnessResult(
        stronger = stronger,
        weaker = weaker,
        strongWins = strongWins,
        weakWins = weakWins,
        draws = draws,
        slowestStrongNanos = slowestStrongNanos,
        slowestWeakNanos = slowestWeakNanos,
    )
}

private fun fisherYates(cards: List<CrazyEightsCard>, rng: SplitMix64): List<CrazyEightsCard> {
    val shuffled = cards.toMutableList()
    for (index in shuffled.lastIndex downTo 1) {
        val other = rng.nextInt(index + 1)
        val temporary = shuffled[index]
        shuffled[index] = shuffled[other]
        shuffled[other] = temporary
    }
    return shuffled
}

private const val HARNESS_GAMES = 100
private const val NANOSECONDS_PER_SECOND = 1_000_000_000L
