package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class YatzyEngineTest {
    private val engine = YatzyEngine
    private val puzzle = YatzyPuzzle("ya-fixture", Pack.EASY, "d1", 123456L, 150)

    @Test
    fun scoringCategoriesFollowScandinavianRules() {
        val dice = listOf(2, 2, 3, 3, 3)
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.ONES))
        assertEquals(4, YatzyRules.score(dice, YatzyCategory.TWOS))
        assertEquals(9, YatzyRules.score(dice, YatzyCategory.THREES))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.FOURS))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.FIVES))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.SIXES))
        assertEquals(6, YatzyRules.score(dice, YatzyCategory.ONE_PAIR))
        assertEquals(10, YatzyRules.score(dice, YatzyCategory.TWO_PAIRS))
        assertEquals(9, YatzyRules.score(dice, YatzyCategory.THREE_OF_A_KIND))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.FOUR_OF_A_KIND))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.SMALL_STRAIGHT))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.LARGE_STRAIGHT))
        assertEquals(13, YatzyRules.score(dice, YatzyCategory.FULL_HOUSE))
        assertEquals(13, YatzyRules.score(dice, YatzyCategory.CHANCE))
        assertEquals(0, YatzyRules.score(dice, YatzyCategory.FIVE_OF_A_KIND))

        assertEquals(15, YatzyRules.score(listOf(1, 2, 3, 4, 5), YatzyCategory.SMALL_STRAIGHT))
        assertEquals(20, YatzyRules.score(listOf(2, 3, 4, 5, 6), YatzyCategory.LARGE_STRAIGHT))
        assertEquals(50, YatzyRules.score(List(5) { 6 }, YatzyCategory.FIVE_OF_A_KIND))
        assertThrows(IllegalArgumentException::class.java) {
            YatzyRules.score(listOf(1, 2), YatzyCategory.CHANCE)
        }
    }

    @Test
    fun scorecardBonusAndCompletion() {
        val scores = MutableList<Int?>(15) { null }
        for (index in 0..5) scores[index] = index + 1
        assertEquals(21, YatzyRules.upperScore(scores))
        assertEquals(21, YatzyRules.totalScore(scores))
        assertFalse(YatzyRules.isComplete(scores))
        for (index in 0..5) scores[index] = 3 * (index + 1)
        assertEquals(63, YatzyRules.upperScore(scores))
        assertEquals(113, YatzyRules.totalScore(scores))
        assertTrue(YatzyRules.isComplete(List(15) { 0 }))
        assertThrows(IllegalArgumentException::class.java) { YatzyRules.totalScore(listOf(1, 2)) }
        assertThrows(IllegalArgumentException::class.java) {
            YatzyState(puzzle, List(5) { 1 }, 1, listOf(6) + List(14) { null }, 1)
        }
    }

    @Test
    fun dealAndRerollsAreSeededAndKeepSelectedDice() {
        val start = engine.initialState(puzzle)
        assertEquals("yatzy", engine.id)
        assertFalse(engine.isLost(puzzle, start))
        assertFalse(engine.isWon(puzzle, start))
        assertTrue(engine.hintAction(puzzle, start) != null)
        assertEquals(1, start.rollsUsed)
        assertEquals(start, engine.initialState(puzzle))

        val next = engine.applyAction(start, YatzyAction.Roll(keepMask = 0b00101))
        assertEquals(start.dice[0], next.dice[0])
        assertEquals(start.dice[2], next.dice[2])
        assertEquals(2, next.rollsUsed)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, YatzyAction.Roll(keepMask = 1 shl 5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(engine.applyAction(next, YatzyAction.Roll(0)), YatzyAction.Roll(0))
        }
    }

    @Test
    fun scoringMovesToNextTurnAndRejectsScoredCategory() {
        val start = engine.initialState(puzzle)
        val scored = engine.applyAction(start, YatzyAction.Score(YatzyCategory.CHANCE))
        assertEquals(YatzyRules.score(start.dice, YatzyCategory.CHANCE), scored.scores[YatzyCategory.CHANCE.ordinal])
        assertEquals(1, scored.turnsPlayed)
        assertEquals(1, scored.rollsUsed)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(scored, YatzyAction.Score(YatzyCategory.CHANCE))
        }
    }

    @Test
    fun finalScoreSetsWinOrLossAndContinueAddsOneReroll() {
        val wonScores = MutableList<Int?>(15) { 0 }
        wonScores[YatzyCategory.FIVE_OF_A_KIND.ordinal] = 50
        val won = YatzyState(puzzle.copy(targetScore = 50), List(5) { 1 }, 1, wonScores, 15)
        assertTrue(engine.isWon(won.puzzle, won))
        assertFalse(engine.isLost(won.puzzle, won))

        val lost = YatzyState(
            puzzle,
            List(5) { 1 },
            1,
            List(15) { 0 },
            15,
            lastScored = YatzyCategory.FIVE_OF_A_KIND,
        )
        assertFalse(engine.isWon(puzzle, lost))
        assertTrue(engine.isLost(puzzle, lost))
        val continued = engine.applyContinue(lost)
        assertFalse(engine.isLost(puzzle, continued))
        assertEquals(14, continued.turnsPlayed)
        assertEquals(3, continued.rollsUsed)
        val extraRoll = engine.applyAction(continued, YatzyAction.Roll(0))
        assertEquals(4, extraRoll.rollsUsed)
        val failedAgain = engine.applyAction(extraRoll, YatzyAction.Score(YatzyCategory.FIVE_OF_A_KIND))
        assertTrue(engine.isLost(puzzle, failedAgain))
        val continuedAgain = engine.applyContinue(failedAgain)
        assertEquals(null, continuedAgain.scores[YatzyCategory.FIVE_OF_A_KIND.ordinal])
        assertThrows(IllegalArgumentException::class.java) { engine.applyContinue(engine.initialState(puzzle)) }
    }

    @Test
    fun continueClearsTheCategoryScoredLastRatherThanHighestFilledCategory() {
        val scores = MutableList<Int?>(15) { 0 }
        scores[YatzyCategory.FIVE_OF_A_KIND.ordinal] = 50
        val lostAfterScoringOnes = YatzyState(
            puzzle,
            List(5) { 1 },
            1,
            scores,
            15,
            lastScored = YatzyCategory.ONES,
        )

        val continued = engine.applyContinue(lostAfterScoringOnes)

        assertEquals(null, continued.scores[YatzyCategory.ONES.ordinal])
        assertEquals(50, continued.scores[YatzyCategory.FIVE_OF_A_KIND.ordinal])
        assertEquals(YatzyCategory.entries.size - 1, continued.turnsPlayed)
    }

    @Test
    fun puzzleAndStateCodecsRoundTripAndValidate() {
        val line = engine.encodePuzzle(puzzle)
        assertEquals("ya-fixture|5|123456|EASY|d1", line)
        assertEquals(puzzle, engine.decodePuzzle(line))
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("ya-bad|4|12|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("ya-bad|5|seed|EASY|d1")
        }

        val midTurn = engine.applyAction(engine.initialState(puzzle), YatzyAction.Roll(0b00011))
        assertEquals(midTurn, engine.decodeState(engine.encodeState(midTurn)))
        val afterScore = engine.applyAction(midTurn, YatzyAction.Score(YatzyCategory.CHANCE))
        assertEquals(afterScore, engine.decodeState(engine.encodeState(afterScore)))
        assertEquals(YatzyCategory.CHANCE, engine.decodeState(engine.encodeState(afterScore)).lastScored)
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun generationUsesSuppliedSeedAndPackTargets() {
        for (pack in Pack.entries) {
            val first = engine.generate(SplitMix64(99), pack)
            val second = engine.generate(SplitMix64(99), pack)
            assertEquals(first, second)
            assertEquals(pack, first.pack)
            assertEquals(YatzyCodec.targetFor(pack), first.targetScore)
            assertEquals(first, engine.decodePuzzle(engine.encodePuzzle(first)))
        }
        assertEquals(listOf(150, 190, 210, 250), Pack.entries.map(YatzyCodec::targetFor))
    }

    @Test
    fun hintsAreDeterministicAndCanPlayACompleteScorecard() {
        val hintPuzzle = puzzle.copy(targetScore = 100)
        var state = engine.initialState(hintPuzzle)
        var actions = 0

        while (!engine.isWon(hintPuzzle, state) && actions < 60) {
            val hint = engine.hintAction(hintPuzzle, state)
            assertTrue(hint != null, "A live scorecard should have a hint")
            assertEquals(hint, engine.hintAction(hintPuzzle, state))
            state = engine.applyAction(state, requireNotNull(hint))
            actions++
        }

        assertTrue(engine.isWon(hintPuzzle, state), "Following hints should finish the scorecard")
        assertEquals(YatzyCategory.entries.size, state.turnsPlayed)
        assertEquals(null, engine.hintAction(hintPuzzle, state))
    }

    @Test
    fun generationIsRepeatableAcrossAStreamOfLevelsInEveryPack() {
        for (pack in Pack.entries) {
            val firstRandom = SplitMix64(1)
            val firstLevels = (1..10).map { engine.generate(firstRandom, pack) }
            val secondRandom = SplitMix64(1)
            val secondLevels = (1..10).map { engine.generate(secondRandom, pack) }

            assertEquals(firstLevels, secondLevels)
            assertTrue(firstLevels.all { it.pack == pack && it.targetScore == YatzyCodec.targetFor(pack) })
        }
    }
}
