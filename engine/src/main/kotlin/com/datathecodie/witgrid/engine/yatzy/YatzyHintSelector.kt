package com.datathecodie.witgrid.engine.yatzy

/**
 * Player hint. It uses the dice on the table, the open boxes, and the chance of later faces.
 * It does not read the deal seed or the upcoming dice, so two scorecards that look the same
 * get the same hint.
 *
 * Expectations are exact fractions. Rolls that give the same faces in another order count once with
 * a weight, and each set of five faces is scored once, so a hint stays fast on a phone.
 */
internal object YatzyHintSelector {
    /** 6^5. One complete reroll of five dice, used as a common scale for the fractions. */
    private const val SCALE = 7776L

    private data class Rational(val num: Long, val den: Long)

    /** Faces of some dice as a key, and the number of ordered rolls that give them. */
    private data class Roll(val key: Int, val ways: Long)

    /** A key counts each face in its own base-6 digit, so the keys of two groups of dice add up. */
    private val faceKeys = IntArray(6).also { keys ->
        keys[0] = 1
        for (face in 1 until keys.size) keys[face] = keys[face - 1] * 6
    }

    private val rollsByDiceCount: List<List<Roll>> =
        (1..YatzyState.DICE_COUNT).runningFold(listOf(Roll(key = 0, ways = 1L))) { rolls, _ ->
            rolls.flatMap { roll -> faceKeys.map { Roll(roll.key + it, roll.ways) } }
                .groupBy { it.key }
                .map { (key, same) -> Roll(key, same.sumOf { it.ways }) }
        }

    fun chooseAction(state: YatzyState): YatzyAction {
        val open = YatzyCategory.entries.filter { state.scores[it.ordinal] == null }
        require(open.isNotEmpty()) { "No categories remain" }
        val category = bestCategory(state.dice, open)
        val rollsLeft = (
            YatzyRules.rollCeiling(state.rollsUsed, state.continued) - state.rollsUsed
            ).coerceAtLeast(0)
        if (rollsLeft == 0) return YatzyAction.Score(category)

        val dice = state.dice.toIntArray()
        val cache = Array(3) { HashMap<Int, Rational>() }
        var bestMask: Int? = null
        var bestNum = YatzyRules.score(state.dice, category).toLong()
        var bestDen = 1L
        // A normal turn has at most two rerolls left. Continue adds one, which is still one reroll.
        val depth = rollsLeft.coerceAtMost(2)
        for (keepMask in 0 until (1 shl YatzyState.DICE_COUNT)) {
            val (sum, ways) = expectedScaled(dice, keepMask, depth - 1, open, cache)
            val den = ways * SCALE
            if (greater(sum, den, bestNum, bestDen)) {
                bestNum = sum
                bestDen = den
                bestMask = keepMask
            }
        }
        return if (bestMask != null) YatzyAction.Roll(bestMask) else YatzyAction.Score(category)
    }

    private fun bestCategory(dice: List<Int>, open: List<YatzyCategory>): YatzyCategory =
        open.maxWith(compareBy<YatzyCategory> { YatzyRules.score(dice, it) }.thenBy { -it.ordinal })

    private fun value(
        key: Int,
        rollsLeft: Int,
        open: List<YatzyCategory>,
        cache: Array<HashMap<Int, Rational>>,
    ): Rational {
        cache[rollsLeft][key]?.let { return it }
        val dice = facesOf(key)
        val faces = dice.toList()
        var best = Rational(YatzyRules.score(faces, bestCategory(faces, open)).toLong(), 1L)
        if (rollsLeft > 0) {
            for (keepMask in 0 until (1 shl YatzyState.DICE_COUNT)) {
                val (sum, ways) = expectedScaled(dice, keepMask, rollsLeft - 1, open, cache)
                val candidate = reduce(sum, ways * SCALE)
                if (greater(candidate.num, candidate.den, best.num, best.den)) best = candidate
            }
        }
        cache[rollsLeft][key] = best
        return best
    }

    /** Sum of outcome values scaled by [SCALE], and the number of equally likely outcomes. */
    private fun expectedScaled(
        dice: IntArray,
        keepMask: Int,
        rollsLeftAfter: Int,
        open: List<YatzyCategory>,
        cache: Array<HashMap<Int, Rational>>,
    ): Pair<Long, Long> {
        var keptKey = 0
        var freeCount = 0
        for (index in dice.indices) {
            if (keepMask and (1 shl index) == 0) freeCount++ else keptKey += faceKeys[dice[index] - 1]
        }
        var sum = 0L
        var ways = 0L
        for (roll in rollsByDiceCount[freeCount]) {
            sum += roll.ways * scaled(value(keptKey + roll.key, rollsLeftAfter, open, cache))
            ways += roll.ways
        }
        return sum to ways
    }

    private fun scaled(value: Rational): Long {
        require(SCALE % value.den == 0L) { "Hint denominator ${value.den} does not divide $SCALE" }
        return value.num * (SCALE / value.den)
    }

    private fun reduce(num: Long, den: Long): Rational {
        val divisor = gcd(num, den)
        return Rational(num / divisor, den / divisor)
    }

    private fun greater(leftNum: Long, leftDen: Long, rightNum: Long, rightDen: Long): Boolean =
        leftNum * rightDen > rightNum * leftDen

    private fun gcd(left: Long, right: Long): Long {
        var a = kotlin.math.abs(left)
        var b = kotlin.math.abs(right)
        while (b != 0L) {
            val next = a % b
            a = b
            b = next
        }
        return if (a == 0L) 1L else a
    }

    private fun facesOf(key: Int): IntArray {
        val faces = ArrayList<Int>(YatzyState.DICE_COUNT)
        var rest = key
        for (face in 1..6) {
            repeat(rest % 6) { faces.add(face) }
            rest /= 6
        }
        return faces.toIntArray()
    }
}
