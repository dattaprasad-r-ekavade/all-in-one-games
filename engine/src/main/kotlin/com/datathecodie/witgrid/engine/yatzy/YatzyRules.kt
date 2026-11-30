package com.datathecodie.witgrid.engine.yatzy

/** Rules and score calculations for a five-die Scandinavian scorecard. */
object YatzyRules {
    const val UPPER_BONUS_THRESHOLD = 63
    const val UPPER_BONUS_POINTS = 50

    fun score(dice: List<Int>, category: YatzyCategory): Int {
        require(dice.size == YatzyState.DICE_COUNT) { "A score needs five dice" }
        require(dice.all { it in 1..6 }) { "Die values must be 1..6" }
        val counts = IntArray(7)
        dice.forEach { counts[it]++ }
        val sum = dice.sum()
        return when (category) {
            YatzyCategory.ONES -> counts[1]
            YatzyCategory.TWOS -> counts[2] * 2
            YatzyCategory.THREES -> counts[3] * 3
            YatzyCategory.FOURS -> counts[4] * 4
            YatzyCategory.FIVES -> counts[5] * 5
            YatzyCategory.SIXES -> counts[6] * 6
            YatzyCategory.ONE_PAIR -> (6 downTo 1).firstOrNull { counts[it] >= 2 }?.times(2) ?: 0
            YatzyCategory.TWO_PAIRS -> {
                val pairs = (6 downTo 1).filter { counts[it] >= 2 }.take(2)
                if (pairs.size == 2) pairs.sum() * 2 else 0
            }
            YatzyCategory.THREE_OF_A_KIND -> (1..6).firstOrNull { counts[it] >= 3 }?.times(3) ?: 0
            YatzyCategory.FOUR_OF_A_KIND -> (1..6).firstOrNull { counts[it] >= 4 }?.times(4) ?: 0
            YatzyCategory.SMALL_STRAIGHT -> if (dice.toSet() == (1..5).toSet()) 15 else 0
            YatzyCategory.LARGE_STRAIGHT -> if (dice.toSet() == (2..6).toSet()) 20 else 0
            YatzyCategory.FULL_HOUSE -> {
                val hasThree = counts.any { it == 3 }
                val hasPair = counts.any { it == 2 }
                if (hasThree && hasPair) sum else 0
            }
            YatzyCategory.CHANCE -> sum
            YatzyCategory.FIVE_OF_A_KIND -> if (counts.any { it == 5 }) 50 else 0
        }
    }

    fun upperScore(scores: List<Int?>): Int {
        require(scores.size == YatzyCategory.entries.size) { "Scorecard must have fifteen categories" }
        return scores.take(6).sumOf { it ?: 0 }
    }

    fun totalScore(scores: List<Int?>): Int {
        require(scores.size == YatzyCategory.entries.size) { "Scorecard must have fifteen categories" }
        val raw = scores.sumOf { it ?: 0 }
        return raw + if (upperScore(scores) >= UPPER_BONUS_THRESHOLD) UPPER_BONUS_POINTS else 0
    }

    fun isComplete(scores: List<Int?>): Boolean {
        require(scores.size == YatzyCategory.entries.size) { "Scorecard must have fifteen categories" }
        return scores.all { it != null }
    }
}
