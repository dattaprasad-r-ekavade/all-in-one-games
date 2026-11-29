package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

data class AiMatchResults(val firstWins: Int, val secondWins: Int, val draws: Int)

/**
 * Plays two strengths on a two-seat engine and prints win and draw rates. Each seeded match
 * definition is played twice, with the strengths swapped between seats. With an odd game count,
 * the first strength takes the human seat in the unpaired match. Matches still ongoing at
 * [moveLimit] count as draws for this comparison.
 */
fun <P : Any, S : Any, A : Any> compareStrengths(
    engine: MatchEngine<P, S, A>,
    first: Pack,
    second: Pack,
    games: Int,
    seed: Long,
    setupStrength: Pack = first,
    moveLimit: Int = 1_000,
    printLine: (String) -> Unit = ::println,
): AiMatchResults {
    require(games > 0)
    require(moveLimit > 0)
    val rng = SplitMix64(seed)
    var firstWins = 0
    var secondWins = 0
    var draws = 0
    var match = engine.newMatch(rng.nextLong(), setupStrength)
    repeat(games) { game ->
        val firstIsHuman = game % 2 == 0
        if (firstIsHuman && game > 0) match = engine.newMatch(rng.nextLong(), setupStrength)
        require(engine.players(match).size == 2)
        val human = if (firstIsHuman) first else second
        val opponent = if (firstIsHuman) second else first
        val outcome = playMatch(engine, match, human, opponent, moveLimit)
        when (outcome) {
            MatchOutcome.WIN -> if (firstIsHuman) firstWins++ else secondWins++
            MatchOutcome.LOSS -> if (firstIsHuman) secondWins++ else firstWins++
            MatchOutcome.DRAW -> draws++
            MatchOutcome.ONGOING -> error("Expected a terminal outcome")
        }
    }
    printLine(
        "${first.name} vs ${second.name} ($games games) — " +
            "first wins $firstWins (${percentage(firstWins, games)}%), " +
            "second wins $secondWins (${percentage(secondWins, games)}%), " +
            "draws $draws (${percentage(draws, games)}%)",
    )
    return AiMatchResults(firstWins, secondWins, draws)
}

private fun <P : Any, S : Any, A : Any> playMatch(
    engine: MatchEngine<P, S, A>,
    match: P,
    human: Pack,
    opponent: Pack,
    moveLimit: Int,
): MatchOutcome {
    var state = engine.initialState(match)
    repeat(moveLimit) {
        val player = engine.sideToMove(state) ?: return engine.outcome(state)
        val action = checkNotNull(engine.computerAction(state, if (player.isHuman) human else opponent))
        state = engine.applyAction(state, action)
    }
    return engine.outcome(state).let { if (it == MatchOutcome.ONGOING) MatchOutcome.DRAW else it }
}

private fun percentage(count: Int, games: Int): String {
    val tenths = count * 1_000L / games
    return "${tenths / 10}.${tenths % 10}"
}
