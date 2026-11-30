package com.datathecodie.witgrid.engine.yatzy

/** Immutable scorecard and current turn. Dice are stored in stable left-to-right order. */
data class YatzyState(
    val puzzle: YatzyPuzzle,
    val dice: List<Int>,
    val rollsUsed: Int,
    val scores: List<Int?>,
    val turnsPlayed: Int,
    val continued: Boolean = false,
    val lastScored: YatzyCategory? = null,
) {
    init {
        require(dice.size == DICE_COUNT) { "A scorecard turn needs five dice" }
        require(dice.all { it in 1..6 }) { "Die values must be 1..6" }
        require(rollsUsed in 1..MAX_ROLLS_WITH_CONTINUE) { "Roll count out of range" }
        require(scores.size == YatzyCategory.entries.size) { "Scorecard must have fifteen categories" }
        require(scores.filterNotNull().all { it >= 0 }) { "Scores cannot be negative" }
        scores.forEachIndexed { index, score ->
            if (score != null) {
                require(score <= MAX_CATEGORY_SCORES[index]) { "Score is too high for its category" }
            }
        }
        require(turnsPlayed == scores.count { it != null }) { "Turn count must match scored categories" }
        require(lastScored == null || scores[lastScored.ordinal] != null) {
            "Last scored category must have a score"
        }
    }

    companion object {
        const val DICE_COUNT = 5
        const val MAX_ROLLS = 3
        const val MAX_ROLLS_WITH_CONTINUE = 4
        private val MAX_CATEGORY_SCORES = listOf(5, 10, 15, 20, 25, 30, 12, 22, 18, 24, 15, 20, 28, 30, 50)
    }
}
