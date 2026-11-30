package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class DominoesAiTest {
    @Test
    fun everyStrengthReturnsARepeatableLegalMove() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(914L, Pack.EASY))
        val legal = DominoesEngine.legalActions(state)

        for (strength in Pack.entries) {
            val first = DominoesEngine.computerAction(state, strength)
            val second = DominoesEngine.computerAction(state, strength)

            assertEquals(first, second)
            assertTrue(first != null && first in legal)
        }
    }

    @Test
    fun humanHintUsesTheExpertMove() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(271L, Pack.EASY)).copy(turn = 0)
        DominoesRules.validate(state)

        assertEquals(
            DominoesEngine.computerAction(state, Pack.EXPERT),
            DominoesEngine.hintAction(state),
        )
    }

    @Test
    fun determinisationKeepsTheViewersHandAndSamplesTheUnseenTiles() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(518L, Pack.MEDIUM))

        for (viewerSeat in state.hands.indices) {
            val sampled = DominoesAi.determinise(
                state,
                DominoesEngine.players(state.match)[viewerSeat],
                SplitMix64(700L + viewerSeat),
            )

            assertEquals(state.hands[viewerSeat], sampled.hands[viewerSeat])
            assertEquals(state.chain, sampled.chain)
            assertEquals(state.hands[1 - viewerSeat].size, sampled.hands[1 - viewerSeat].size)
            assertEquals(state.boneyard.size, sampled.boneyard.size)
            assertEquals(DominoesRules.fullSet.toSet(), allTiles(sampled).toSet())
            assertEquals(DominoesRules.fullSet.size, allTiles(sampled).size)
        }
    }

    @Test
    fun determiniseDoesNotThrowWhenTheHumanTurnIsAPass() {
        val chainTile = DominoTile(1, 2)
        val humanTile = DominoTile(4, 4)
        val chain = listOf(DominoPlacement(chainTile, 1, 2))
        val computer = DominoesRules.fullSet.filter { it != chainTile && it != humanTile }
        val state = DominoesState(
            match = DominoesMatch(1L, Pack.EXPERT),
            hands = listOf(listOf(humanTile), computer),
            chain = chain,
            boneyard = emptyList(),
            turn = 0,
        )

        assertEquals(1, DominoesEngine.sideToMove(state)?.id)
        val sampled = DominoesAi.determinise(
            state,
            DominoesEngine.players(state.match)[1],
            SplitMix64(3L),
        )
        assertEquals(1, sampled.turn)
        assertEquals(computer, sampled.hands[1])
        assertEquals(
            DominoesEngine.computerAction(state, Pack.EASY),
            DominoesEngine.computerAction(state, Pack.EASY),
        )
    }

    @Test
    fun unfinishedMatchFailsTheHarness() {
        val error = assertThrows(IllegalStateException::class.java) {
            requireFinished(MatchOutcome.ONGOING)
        }
        assertTrue(error.message?.contains("Unfinished") == true)
    }

    @Test
    fun mediumBeatsEasyInOneHundredHarnessGames() {
        assertStrengthPair(Pack.MEDIUM, Pack.EASY, 0)
    }

    @Test
    fun fullStrengthLadderBeatsThePreviousStrengthInOneHundredHarnessGames() {
        assumeTrue(System.getenv("WITGRID_SLOW_TESTS") != null)

        for ((index, pair) in Pack.entries.zipWithNext().withIndex()) {
            val (weaker, stronger) = pair
            assertStrengthPair(stronger, weaker, index)
        }
    }

    private fun assertStrengthPair(stronger: Pack, weaker: Pack, index: Int) {
        val result = compareDominoStrengths(stronger, weaker, HARNESS_SEED + index.toLong())
        val line = "${stronger.name} vs ${weaker.name} (100 games) — " +
            "first wins ${result.firstWins}, second wins ${result.secondWins}, draws ${result.draws}, " +
            "slowest Expert move ${result.slowestExpertNanos} ns"
        println(line)
        assertEquals(100, result.firstWins + result.secondWins + result.draws)
        assertTrue(result.firstWins > 60) { line }
        if (stronger == Pack.EXPERT || weaker == Pack.EXPERT) {
            assertTrue(result.slowestExpertNanos > 0L) { line }
        }
    }

    private fun allTiles(state: DominoesState): List<DominoTile> =
        state.hands.flatten() + state.chain.map(DominoPlacement::tile) + state.boneyard

    private companion object {
        const val HARNESS_SEED = 61L
    }
}

private data class DominoHarnessResult(
    val firstWins: Int,
    val secondWins: Int,
    val draws: Int,
    val slowestExpertNanos: Long,
)

private fun requireFinished(outcome: MatchOutcome): MatchOutcome {
    if (outcome == MatchOutcome.ONGOING) error("Unfinished match")
    return outcome
}

private fun compareDominoStrengths(first: Pack, second: Pack, seed: Long): DominoHarnessResult {
    val rng = SplitMix64(seed)
    var firstWins = 0
    var secondWins = 0
    var draws = 0
    var slowestExpertNanos = 0L
    var match = DominoesEngine.newMatch(rng.nextLong(), first)
    repeat(HARNESS_GAMES) { game ->
        val firstIsHuman = game % 2 == 0
        if (firstIsHuman && game > 0) match = DominoesEngine.newMatch(rng.nextLong(), first)
        val human = if (firstIsHuman) first else second
        val opponent = if (firstIsHuman) second else first
        var state = DominoesEngine.initialState(match)
        var steps = 0
        var outcome = DominoesEngine.outcome(state)
        while (outcome == MatchOutcome.ONGOING && steps < MOVE_LIMIT) {
            val player = checkNotNull(DominoesEngine.sideToMove(state))
            val strength = if (player.isHuman) human else opponent
            val started = System.nanoTime()
            val action = checkNotNull(DominoesEngine.computerAction(state, strength))
            val elapsed = System.nanoTime() - started
            if (strength == Pack.EXPERT && elapsed > slowestExpertNanos) slowestExpertNanos = elapsed
            check(action in DominoesEngine.legalActions(state))
            state = DominoesEngine.applyAction(state, action)
            steps++
            outcome = DominoesEngine.outcome(state)
        }
        when (requireFinished(outcome)) {
            MatchOutcome.WIN -> if (firstIsHuman) firstWins++ else secondWins++
            MatchOutcome.LOSS -> if (firstIsHuman) secondWins++ else firstWins++
            MatchOutcome.DRAW -> draws++
            MatchOutcome.ONGOING -> error("Unfinished match")
        }
    }
    return DominoHarnessResult(firstWins, secondWins, draws, slowestExpertNanos)
}

private const val HARNESS_GAMES = 100
private const val MOVE_LIMIT = 1_000
