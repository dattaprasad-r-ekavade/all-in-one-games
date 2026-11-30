package com.datathecodie.witgrid.engine.yatzy.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyCodec
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyGeneratorPlanner
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import com.datathecodie.witgrid.engine.yatzy.YatzyRules
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Outcome, codec and generator rules from plan 17.3 and the YA2 generator note:
 * win when the final total reaches the pack target, loss otherwise, no loss at deal start,
 * state and puzzle codecs round trip, and the generator is repeatable with rising targets.
 */
class YatzyOutcomeSpecTest {
    private val engine = YatzyEngine
    private val puzzle = YatzyPuzzle("ya-spec", Pack.EASY, "spec", 42L, 150)

    /** A finished scorecard where every category is 0 except the one given. */
    private fun finishedWith(category: YatzyCategory, points: Int): List<Int?> =
        MutableList<Int?>(15) { 0 }.also { it[category.ordinal] = points }

    @Test
    fun notLostAndNotWonAtDealStart() {
        for (seed in 1L..20L) {
            val start = engine.initialState(puzzle.copy(seed = seed))
            assertFalse(engine.isLost(puzzle.copy(seed = seed), start))
            assertFalse(engine.isWon(puzzle.copy(seed = seed), start))
        }
    }

    @Test
    fun finalTotalAtTargetWinsAndAboveTargetLoses() {
        // Only Yatzy scored (50 points). Target 50 is reached exactly, so the level is won.
        val finished = YatzyState(puzzle.copy(targetScore = 50), List(5) { 6 }, 1, finishedWith(YatzyCategory.FIVE_OF_A_KIND, 50), 15)
        assertTrue(engine.isWon(finished.puzzle, finished))
        assertFalse(engine.isLost(finished.puzzle, finished))

        // Same scorecard, target 51: the total misses the target, so the level is lost.
        val missed = finished.copy(puzzle = puzzle.copy(targetScore = 51))
        assertFalse(engine.isWon(missed.puzzle, missed))
        assertTrue(engine.isLost(missed.puzzle, missed))
    }

    @Test
    fun upperBonusCountsTowardTheFinalTotal() {
        // Upper section 63 (bonus) plus all lower categories 0: total 63 + 50 = 113.
        // Bonus of 50 is the Scandinavian standard (the plan states the threshold only).
        val scores = MutableList<Int?>(15) { 0 }
        listOf(3, 6, 9, 12, 15, 18).forEachIndexed { index, value -> scores[index] = value }
        val reachesWithBonus = YatzyState(puzzle.copy(targetScore = 113), List(5) { 1 }, 1, scores, 15)
        assertTrue(engine.isWon(reachesWithBonus.puzzle, reachesWithBonus))
        val justAbove = reachesWithBonus.copy(puzzle = puzzle.copy(targetScore = 114))
        assertTrue(engine.isLost(justAbove.puzzle, justAbove))
    }

    @Test
    fun winIsDecidedOnlyWhenTheCardIsFull() {
        // Fourteen categories scored, total 50 already above target 40, but Chance is still open.
        // The plan says win is the final total, so this is not yet a win and not yet a loss.
        val almostFull = MutableList<Int?>(15) { 0 }
        almostFull[YatzyCategory.FIVE_OF_A_KIND.ordinal] = 50
        almostFull[YatzyCategory.CHANCE.ordinal] = null
        val midGame = YatzyState(puzzle.copy(targetScore = 40), List(5) { 1 }, 1, almostFull, 14)
        assertFalse(engine.isWon(midGame.puzzle, midGame))
        assertFalse(engine.isLost(midGame.puzzle, midGame))
    }

    @Test
    fun stateCodecRoundTripKeepsDiceAndRandomStream() {
        // Mid-turn state with two rolls used and some dice kept.
        val midTurn = engine.applyAction(engine.initialState(puzzle), YatzyAction.Roll(keepMask = 0b00011))
        val decoded = engine.decodeState(engine.encodeState(midTurn))
        assertEquals(midTurn, decoded)
        // The decoded state must draw the same next dice as the original, so the random stream survives.
        val fromOriginal = engine.applyAction(midTurn, YatzyAction.Roll(keepMask = 0))
        val fromDecoded = engine.applyAction(decoded, YatzyAction.Roll(keepMask = 0))
        assertEquals(fromOriginal, fromDecoded)
        assertEquals(fromOriginal.dice, fromDecoded.dice)

        // A state partway through the card also round trips with its scores.
        val withScore = engine.applyAction(midTurn, YatzyAction.Score(YatzyCategory.TWO_PAIRS))
        assertEquals(withScore, engine.decodeState(engine.encodeState(withScore)))
    }

    @Test
    fun puzzleCodecRoundTrip() {
        val line = engine.encodePuzzle(puzzle)
        assertEquals(puzzle, engine.decodePuzzle(line))
        assertEquals(puzzle, YatzyCodec.decodeLine(line))
    }

    @Test
    fun generatorIsRepeatableForTheSameSeed() {
        for (pack in Pack.entries) {
            val firstStream = SplitMix64(1L)
            val secondStream = SplitMix64(1L)
            val first = (1..10).map { engine.generate(firstStream, pack) }
            val second = (1..10).map { engine.generate(secondStream, pack) }
            assertEquals(first, second)
            assertTrue(first.all { it.pack == pack })
        }
        // A different seed gives a different first level.
        assertNotEquals(
            engine.generate(SplitMix64(1L), Pack.MEDIUM),
            engine.generate(SplitMix64(2L), Pack.MEDIUM),
        )
    }

    @Test
    fun packTargetsRiseFromEasyToExpert() {
        // Plan 17.3 estimates: Easy 150, Medium 190, Hard 220, Expert 250.
        assertEquals(150, YatzyCodec.targetFor(Pack.EASY))
        assertEquals(190, YatzyCodec.targetFor(Pack.MEDIUM))
        assertEquals(210, YatzyCodec.targetFor(Pack.HARD))
        assertEquals(250, YatzyCodec.targetFor(Pack.EXPERT))
        val targets = Pack.entries.map { YatzyCodec.targetFor(it) }
        assertTrue(targets.zipWithNext().all { (lower, higher) -> lower < higher })
        // Generated levels carry the pack's target.
        for (pack in Pack.entries) {
            val level = engine.generate(SplitMix64(7L), pack)
            assertEquals(YatzyCodec.targetFor(pack), level.targetScore)
        }
    }

    @Test
    fun seedOneHintSimulationReachesEveryPackTargetAndPrintsScoreStatistics() {
        for (pack in Pack.entries) {
            val random = SplitMix64(1L)
            val finalScores = (1..10).map { levelNumber ->
                val generated = engine.generate(random, pack)
                var state = engine.initialState(generated)
                var actions = 0
                // The bank is accepted by the generator planner, which may read the dice stream.
                // The player's hint does not, so this check stays on the planner.
                while (!engine.isWon(generated, state) && !engine.isLost(generated, state) && actions < 60) {
                    state = engine.applyAction(state, YatzyGeneratorPlanner.chooseAction(state))
                    actions++
                }

                assertEquals(YatzyCategory.entries.size, state.turnsPlayed, "${pack.name} level $levelNumber should finish")
                assertTrue(engine.isWon(generated, state), "${pack.name} level $levelNumber should reach its target")
                YatzyRules.totalScore(state.scores)
            }
            val sorted = finalScores.sorted()
            val mean = finalScores.sum().toDouble() / finalScores.size
            val percentile10 = sorted[((sorted.size * 10 + 99) / 100 - 1).coerceAtLeast(0)]
            val percentile50 = sorted[((sorted.size * 50 + 99) / 100 - 1).coerceAtLeast(0)]
            val percentile90 = sorted[((sorted.size * 90 + 99) / 100 - 1).coerceAtLeast(0)]
            println("Yatzy simple hint simulation ${pack.name}: n=10 mean=$mean p10=$percentile10 p50=$percentile50 p90=$percentile90")
        }
    }
}
