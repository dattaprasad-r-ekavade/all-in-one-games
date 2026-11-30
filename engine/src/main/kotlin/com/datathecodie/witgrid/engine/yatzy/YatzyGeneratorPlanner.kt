package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Looks ahead at this deal's dice stream. Generation uses it to keep seeds the hint line can win.
 * The player's hint must not use it: that hint is [YatzyHintSelector], which sees only the dice
 * and the scorecard.
 */
internal object YatzyGeneratorPlanner {
    private data class TurnPlan(val score: Int, val firstKeepMask: Int?)

    fun chooseAction(state: YatzyState): YatzyAction {
        val availableCategories = YatzyCategory.entries.filter { state.scores[it.ordinal] == null }
        require(availableCategories.isNotEmpty()) { "No categories remain" }

        val bestPlan = availableCategories
            .map { category -> category to bestTurnPlan(state, category) }
            .maxWithOrNull(compareBy<Pair<YatzyCategory, TurnPlan>> { it.second.score }
                .thenBy { -it.first.ordinal })!!
        val category = bestPlan.first
        val plan = bestPlan.second
        val currentScore = YatzyRules.score(state.dice, category)
        val keepMask = plan.firstKeepMask
        return if (keepMask != null && plan.score > currentScore) {
            YatzyAction.Roll(keepMask)
        } else {
            YatzyAction.Score(category)
        }
    }

    private fun bestTurnPlan(state: YatzyState, category: YatzyCategory): TurnPlan {
        val currentScore = YatzyRules.score(state.dice, category)
        if (state.rollsUsed >= maxRolls(state)) return TurnPlan(currentScore, null)

        var best = TurnPlan(currentScore, null)
        for (keepMask in 0 until (1 shl YatzyState.DICE_COUNT)) {
            val rolled = rollDice(
                seed = state.puzzle.seed,
                turn = state.turnsPlayed,
                roll = state.rollsUsed,
                keepMask = keepMask,
                currentDice = state.dice,
            )
            val futureScore = bestScoreAfterRolls(state, category, rolled, state.rollsUsed + 1)
            if (futureScore > best.score) best = TurnPlan(futureScore, keepMask)
        }
        return best
    }

    private fun bestScoreAfterRolls(
        state: YatzyState,
        category: YatzyCategory,
        dice: List<Int>,
        rollsUsed: Int,
    ): Int {
        val currentScore = YatzyRules.score(dice, category)
        if (rollsUsed >= maxRolls(state)) return currentScore

        var best = currentScore
        for (keepMask in 0 until (1 shl YatzyState.DICE_COUNT)) {
            val rolled = rollDice(
                seed = state.puzzle.seed,
                turn = state.turnsPlayed,
                roll = rollsUsed,
                keepMask = keepMask,
                currentDice = dice,
            )
            best = maxOf(best, bestScoreAfterRolls(state, category, rolled, rollsUsed + 1))
        }
        return best
    }

    private fun maxRolls(state: YatzyState): Int =
        YatzyState.MAX_ROLLS + if (state.continued) 1 else 0

    private fun rollDice(
        seed: Long,
        turn: Int,
        roll: Int,
        keepMask: Int,
        currentDice: List<Int>,
    ): List<Int> = List(YatzyState.DICE_COUNT) { index ->
        if (keepMask and (1 shl index) != 0) {
            currentDice[index]
        } else {
            val mixedSeed = seed xor (turn.toLong() * -7046029254386353131L) xor
                (roll.toLong() * -4658895280553007687L) xor index.toLong()
            1 + SplitMix64(mixedSeed).nextInt(6)
        }
    }
}
