package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object YatzyEngine : PlayEngine<YatzyPuzzle, YatzyState, YatzyAction> {
    private const val MAX_GENERATION_ATTEMPTS = 200

    override val id: String = "yatzy"

    override fun decodePuzzle(line: String): YatzyPuzzle = YatzyCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: YatzyPuzzle): String = YatzyCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: YatzyPuzzle): YatzyState = YatzyState(
        puzzle = puzzle,
        dice = rollDice(puzzle.seed, turn = 0, roll = 0, keepMask = 0, currentDice = null),
        rollsUsed = 1,
        scores = List(YatzyCategory.entries.size) { null },
        turnsPlayed = 0,
    )

    override fun applyAction(state: YatzyState, action: YatzyAction): YatzyState {
        require(!isWon(state.puzzle, state) && !isLost(state.puzzle, state)) { "Game is over" }
        return when (action) {
            is YatzyAction.Roll -> {
                require(action.keepMask in 0 until (1 shl YatzyState.DICE_COUNT)) { "Keep mask must use five bits" }
                val maximumRolls = YatzyRules.rollCeiling(state.rollsUsed, state.continued)
                require(state.rollsUsed < maximumRolls) {
                    "No rolls remain this turn"
                }
                state.copy(
                    dice = rollDice(
                        state.puzzle.seed,
                        turn = state.turnsPlayed,
                        roll = state.rollsUsed,
                        keepMask = action.keepMask,
                        currentDice = state.dice,
                    ),
                    rollsUsed = state.rollsUsed + 1,
                    // The bonus roll is spent. The next Continue must draw a later stream index.
                    continued = false,
                )
            }
            is YatzyAction.Score -> {
                val index = action.category.ordinal
                require(state.scores[index] == null) { "Category has already been scored" }
                val scores = state.scores.toMutableList()
                scores[index] = YatzyRules.score(state.dice, action.category)
                val complete = YatzyRules.isComplete(scores)
                YatzyState(
                    puzzle = state.puzzle,
                    dice = state.dice,
                    // The finished turn keeps its roll count so the next bonus roll advances.
                    rollsUsed = if (complete) state.rollsUsed else 1,
                    scores = scores,
                    turnsPlayed = state.turnsPlayed + 1,
                    continued = false,
                    lastScored = action.category,
                ).let { scored ->
                    if (complete) scored else scored.copy(
                        dice = rollDice(state.puzzle.seed, state.turnsPlayed + 1, 0, 0, null),
                    )
                }
            }
        }
    }

    override fun isWon(puzzle: YatzyPuzzle, state: YatzyState): Boolean =
        YatzyRules.isComplete(state.scores) && YatzyRules.totalScore(state.scores) >= puzzle.targetScore

    override fun isLost(puzzle: YatzyPuzzle, state: YatzyState): Boolean =
        YatzyRules.isComplete(state.scores) && YatzyRules.totalScore(state.scores) < puzzle.targetScore

    override fun hintAction(puzzle: YatzyPuzzle, state: YatzyState): YatzyAction? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        return YatzyHintSelector.chooseAction(state)
    }

    /**
     * Keeps only seeds on which the generator planner reaches the pack target.
     * The planner reads the dice stream. The player's hint does not, so generated levels stay put.
     */
    override fun generate(rng: SplitMix64, pack: Pack): YatzyPuzzle {
        val difficulty = when (pack) {
            Pack.EASY -> "d1"
            Pack.MEDIUM -> "d2"
            Pack.HARD -> "d3"
            Pack.EXPERT -> "d4"
        }
        repeat(MAX_GENERATION_ATTEMPTS) {
            val seed = rng.nextLong()
            val puzzle = YatzyPuzzle(
                "yatzy-${seed.toULong().toString(16)}", pack, difficulty, seed, YatzyCodec.targetFor(pack),
            )
            if (hintLineWins(puzzle)) return puzzle
        }
        error("No winnable Yatzy level for $pack after $MAX_GENERATION_ATTEMPTS seeds")
    }

    private fun hintLineWins(puzzle: YatzyPuzzle): Boolean {
        var state = initialState(puzzle)
        while (!isWon(puzzle, state) && !isLost(puzzle, state)) {
            state = applyAction(state, YatzyGeneratorPlanner.chooseAction(state))
        }
        return isWon(puzzle, state)
    }

    override fun encodeState(state: YatzyState): ByteArray = YatzyStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): YatzyState = YatzyStateCodec.decode(bytes)

    override fun applyContinue(state: YatzyState): YatzyState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        val lastCategory = requireNotNull(state.lastScored) { "No scored category to continue" }.ordinal
        val scores = state.scores.toMutableList()
        scores[lastCategory] = null
        // rollsUsed on a finished card is how far this turn's stream has already been drawn.
        // The first Continue still starts at roll 3. Each later Continue starts one index later.
        val nextRollsUsed = maxOf(state.rollsUsed, YatzyState.MAX_ROLLS)
        return state.copy(
            scores = scores,
            turnsPlayed = state.turnsPlayed - 1,
            rollsUsed = nextRollsUsed,
            continued = true,
            lastScored = null,
        )
    }

    private fun rollDice(
        seed: Long,
        turn: Int,
        roll: Int,
        keepMask: Int,
        currentDice: List<Int>?,
    ): List<Int> =
        List(YatzyState.DICE_COUNT) { index ->
            if (keepMask and (1 shl index) != 0) {
                requireNotNull(currentDice) { "Kept die requires current dice" }[index]
            } else {
                val mixedSeed = seed xor (turn.toLong() * -7046029254386353131L) xor
                    (roll.toLong() * -4658895280553007687L) xor index.toLong()
                1 + SplitMix64(mixedSeed).nextInt(6)
            }
        }
}
