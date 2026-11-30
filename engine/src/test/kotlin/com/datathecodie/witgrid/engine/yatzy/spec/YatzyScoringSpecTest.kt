package com.datathecodie.witgrid.engine.yatzy.spec

import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec tests written from plan 17.3 (Yatzy, Scandinavian rules, upper bonus at 63).
 * Expected values are worked out by hand from the rule for each category.
 * Standard Scandinavian values are used where the plan names the rule but not the number:
 * Yatzy (five of a kind) = 50 points, upper bonus = 50 points.
 */
class YatzyScoringSpecTest {
    @Test
    fun categoryListMatchesPlanInOrder() {
        // Plan 17.3: 15 categories, upper section first, then the lower section.
        val names = YatzyCategory.entries.map { it.name }
        assertEquals(
            listOf(
                "ONES", "TWOS", "THREES", "FOURS", "FIVES", "SIXES",
                "ONE_PAIR", "TWO_PAIRS", "THREE_OF_A_KIND", "FOUR_OF_A_KIND",
                "SMALL_STRAIGHT", "LARGE_STRAIGHT", "FULL_HOUSE", "CHANCE", "FIVE_OF_A_KIND",
            ),
            names,
        )
    }

    @Test
    fun upperCategoriesScoreSumOfTheMatchingFace() {
        // Matching roll: the sum of the dice showing that face. Non-matching: no such face, so 0.
        assertEquals(2, YatzyRules.score(listOf(1, 1, 3, 4, 6), YatzyCategory.ONES)) // 1 + 1
        assertEquals(0, YatzyRules.score(listOf(2, 3, 4, 5, 6), YatzyCategory.ONES))
        assertEquals(6, YatzyRules.score(listOf(2, 2, 2, 5, 6), YatzyCategory.TWOS)) // 2 + 2 + 2
        assertEquals(0, YatzyRules.score(listOf(1, 3, 4, 5, 6), YatzyCategory.TWOS))
        assertEquals(6, YatzyRules.score(listOf(3, 3, 1, 2, 6), YatzyCategory.THREES)) // 3 + 3
        assertEquals(0, YatzyRules.score(listOf(1, 2, 4, 5, 6), YatzyCategory.THREES))
        assertEquals(16, YatzyRules.score(listOf(4, 4, 4, 4, 2), YatzyCategory.FOURS)) // 4 x 4
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 5, 6), YatzyCategory.FOURS))
        assertEquals(10, YatzyRules.score(listOf(5, 1, 2, 3, 5), YatzyCategory.FIVES)) // 5 + 5
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 6), YatzyCategory.FIVES))
        assertEquals(18, YatzyRules.score(listOf(6, 6, 6, 1, 2), YatzyCategory.SIXES)) // 6 x 3
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 5), YatzyCategory.SIXES))
    }

    @Test
    fun onePairScoresTheHighestPair() {
        // Matching: 4,4 gives 8. Highest pair of 2,2,5,5,6 is 5,5 gives 10.
        assertEquals(8, YatzyRules.score(listOf(4, 4, 2, 5, 1), YatzyCategory.ONE_PAIR))
        assertEquals(10, YatzyRules.score(listOf(2, 2, 5, 5, 6), YatzyCategory.ONE_PAIR))
        // Non-matching: no two dice alike.
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 6), YatzyCategory.ONE_PAIR))
    }

    @Test
    fun twoPairsScoresBothPairs() {
        // Matching: 2,2 and 5,5 gives 4 + 10 = 14.
        assertEquals(14, YatzyRules.score(listOf(2, 2, 5, 5, 6), YatzyCategory.TWO_PAIRS))
        // Non-matching: only one pair (1,1), so the category scores 0.
        assertEquals(0, YatzyRules.score(listOf(1, 1, 2, 3, 4), YatzyCategory.TWO_PAIRS))
    }

    @Test
    fun threeAndFourOfAKindScoreFaceTimesCount() {
        // Three of a kind: 3 x 3 = 9. Two pairs (3,3 and 5,5) is not three of a kind.
        assertEquals(9, YatzyRules.score(listOf(3, 3, 3, 5, 6), YatzyCategory.THREE_OF_A_KIND))
        assertEquals(0, YatzyRules.score(listOf(3, 3, 5, 5, 6), YatzyCategory.THREE_OF_A_KIND))
        // Four of a kind: 6 x 4 = 24. Three 6s and a pair of 1s is not four of a kind.
        assertEquals(24, YatzyRules.score(listOf(6, 6, 6, 6, 1), YatzyCategory.FOUR_OF_A_KIND))
        assertEquals(0, YatzyRules.score(listOf(6, 6, 6, 1, 1), YatzyCategory.FOUR_OF_A_KIND))
    }

    @Test
    fun straightsScoreFixedValues() {
        // Small straight 1-2-3-4-5 is 15 points. 2-3-4-5-6 is a large straight, not a small one.
        assertEquals(15, YatzyRules.score(listOf(5, 1, 4, 2, 3), YatzyCategory.SMALL_STRAIGHT))
        assertEquals(0, YatzyRules.score(listOf(2, 3, 4, 5, 6), YatzyCategory.SMALL_STRAIGHT))
        // Large straight 2-3-4-5-6 is 20 points. 1-2-3-4-5 is a small straight, not a large one.
        assertEquals(20, YatzyRules.score(listOf(6, 2, 3, 4, 5), YatzyCategory.LARGE_STRAIGHT))
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 5), YatzyCategory.LARGE_STRAIGHT))
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 6), YatzyCategory.LARGE_STRAIGHT))
    }

    @Test
    fun fullHouseScoresSumOfAllFive() {
        // Three 5s and two 2s: 5 + 5 + 5 + 2 + 2 = 19.
        assertEquals(19, YatzyRules.score(listOf(2, 5, 2, 5, 5), YatzyCategory.FULL_HOUSE))
        // Four 5s and a 1 is not a full house (no pair of a different face).
        assertEquals(0, YatzyRules.score(listOf(5, 5, 5, 5, 1), YatzyCategory.FULL_HOUSE))
        assertEquals(0, YatzyRules.score(listOf(1, 2, 3, 4, 5), YatzyCategory.FULL_HOUSE))
    }

    @Test
    fun chanceScoresSumOfAnyRoll() {
        // Chance counts every roll: 1+2+3+4+6 = 16 and 6 x 5 = 30.
        assertEquals(16, YatzyRules.score(listOf(1, 2, 3, 4, 6), YatzyCategory.CHANCE))
        assertEquals(30, YatzyRules.score(listOf(6, 6, 6, 6, 6), YatzyCategory.CHANCE))
    }

    @Test
    fun fiveOfAKindScoresFiftyPoints() {
        // Five 6s: the Yatzy category scores 50. Four 6s and a 5 is not a Yatzy.
        assertEquals(50, YatzyRules.score(listOf(6, 6, 6, 6, 6), YatzyCategory.FIVE_OF_A_KIND))
        assertEquals(0, YatzyRules.score(listOf(6, 6, 6, 6, 5), YatzyCategory.FIVE_OF_A_KIND))
    }

    @Test
    fun upperBonusAppliesAtSixtyThree() {
        // Three of each face gives 3 + 6 + 9 + 12 + 15 + 18 = 63, which earns the bonus.
        val atThreshold = MutableList<Int?>(15) { null }
        listOf(3, 6, 9, 12, 15, 18).forEachIndexed { index, value -> atThreshold[index] = value }
        assertEquals(63, YatzyRules.upperScore(atThreshold))
        // Bonus is 50 (Scandinavian standard, not stated in the plan): 63 + 50 = 113 with lower section at 0.
        assertEquals(113, YatzyRules.totalScore(atThreshold))

        // One point less (2 ones instead of 3) gives 62, which earns no bonus.
        val belowThreshold = MutableList<Int?>(15) { null }
        listOf(2, 6, 9, 12, 15, 18).forEachIndexed { index, value -> belowThreshold[index] = value }
        assertEquals(62, YatzyRules.upperScore(belowThreshold))
        assertEquals(62, YatzyRules.totalScore(belowThreshold))
    }

    @Test
    fun scorecardIsCompleteOnlyWhenAllFifteenCategoriesAreFilled() {
        val partial = MutableList<Int?>(15) { 0 }
        partial[14] = null
        assertFalse(YatzyRules.isComplete(partial))
        assertTrue(YatzyRules.isComplete(List<Int?>(15) { 0 }))
    }
}
