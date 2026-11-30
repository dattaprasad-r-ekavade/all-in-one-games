package com.datathecodie.witgrid.engine.ludo.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoEngine
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.HOME
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.YARD
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.allYard
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.moveTokens
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.state
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.withSeat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Hand-made Ludo rule checks.
 *
 * Plan 17.4 names only "4 players, dice, 3 computer players, offline". The rules below
 * (a token leaves base only on a six, a six gives an extra turn, home needs an exact roll,
 * a seat with no legal move passes) come from the lead's Ludo brief, not from plan text.
 */
class LudoRulesSpecTest {
    @Test
    fun rollComesFromTheStateSeedAndIsRepeatable() {
        // Same state plus Roll must give the same result: the dice are the state's SplitMix64.
        val initial = LudoEngine.initialState(LudoMatch(77L, Pack.HARD))

        val first = LudoEngine.applyAction(initial, LudoAction.Roll)
        val second = LudoEngine.applyAction(initial, LudoAction.Roll)

        assertEquals(first, second)
    }

    @Test
    fun rollsAreNotConstantAcrossSeeds() {
        // Over 200 seeds the first roll must sometimes be a six (token leaves base) and sometimes not
        // (the seat passes). A constant die would fail one of the two counts.
        var sixes = 0
        var passes = 0

        for (seed in 1L..200L) {
            val start = LudoEngine.initialState(LudoMatch(seed, Pack.EASY))
            val rolled = LudoEngine.applyAction(start, LudoAction.Roll)
            if (LudoEngine.sideToMove(rolled) == LudoEngine.sideToMove(start)) {
                sixes++
            } else {
                passes++
            }
        }

        assertTrue(sixes > 0, "no seed gave a six in 200 tries")
        assertTrue(passes > 0, "every seed gave a six in 200 tries")
    }

    @Test
    fun tokenInTheYardLeavesOnlyOnASix() {
        // Seat 0: token 0 on route at progress 10, tokens 1 to 3 in the yard.
        val fiveRolled = state(withSeat(0, listOf(10, YARD, YARD, YARD)), roll = 5)
        val sixRolled = state(withSeat(0, listOf(10, YARD, YARD, YARD)), roll = 6)

        // A five moves only the token on route; the yard needs a six.
        assertEquals(moveTokens(0), LudoEngine.legalActions(fiveRolled).toSet())
        // A six also lets each yard token leave base.
        assertEquals(moveTokens(0, 1, 2, 3), LudoEngine.legalActions(sixRolled).toSet())
    }

    @Test
    fun sixLaunchesAYardTokenOntoTheStartAndKeepsTheTurn() {
        // Plan-free rule from the brief: a six leaves base and gives an extra roll.
        val launch = state(allYard(), roll = 6)

        val moved = LudoEngine.applyAction(launch, LudoAction.MoveToken(2))

        assertEquals(0, moved.tokenProgress[0][2])
        assertEquals(listOf(YARD, YARD, YARD), moved.tokenProgress[0].filterIndexed { index, _ -> index != 2 })
        assertEquals(0, moved.currentPlayer)
        assertNull(moved.pendingRoll)
        assertEquals(setOf<LudoAction>(LudoAction.Roll), LudoEngine.legalActions(moved).toSet())
    }

    @Test
    fun moveAlongTheTrackByTheRolledAmount() {
        // Token 0 at progress 10, roll 4: it moves to 14. Other tokens do not move.
        val before = state(withSeat(0, listOf(10, YARD, YARD, YARD)), roll = 4)

        val moved = LudoEngine.applyAction(before, LudoAction.MoveToken(0))

        assertEquals(14, moved.tokenProgress[0][0])
        assertEquals(listOf(YARD, YARD, YARD), moved.tokenProgress[0].drop(1))
        // A non-six move ends the turn; seat 1 is next (standard Ludo turn order from the brief).
        assertEquals(1, moved.currentPlayer)
        assertNull(moved.pendingRoll)
    }

    @Test
    fun aSixOnTheTrackGivesAnExtraTurn() {
        // Token 0 at 10, roll 6: it moves to 16 and seat 0 rolls again.
        val before = state(withSeat(0, listOf(10, YARD, YARD, YARD)), roll = 6)

        val moved = LudoEngine.applyAction(before, LudoAction.MoveToken(0))

        assertEquals(16, moved.tokenProgress[0][0])
        assertEquals(0, moved.currentPlayer)
        assertNull(moved.pendingRoll)
        assertEquals(setOf<LudoAction>(LudoAction.Roll), LudoEngine.legalActions(moved).toSet())
    }

    @Test
    fun homeStretchNeedsAnExactRoll() {
        // Token 0 at 55 needs exactly 2 to reach home (57). Token 1 at 10 is always movable.
        val threeRolled = state(withSeat(0, listOf(55, 10, YARD, YARD)), roll = 3)
        val twoRolled = state(withSeat(0, listOf(55, 10, YARD, YARD)), roll = 2)

        assertEquals(moveTokens(1), LudoEngine.legalActions(threeRolled).toSet())
        assertEquals(moveTokens(0, 1), LudoEngine.legalActions(twoRolled).toSet())

        val home = LudoEngine.applyAction(twoRolled, LudoAction.MoveToken(0))
        assertEquals(HOME, home.tokenProgress[0][0])
    }

    @Test
    fun homeStretchEdgeAtProgress56AcceptsOnlyARollOfOne() {
        // Edge: 56 is one step from home (57). Only a roll of 1 gets there.
        val oneRolled = state(withSeat(0, listOf(56, 10, YARD, YARD)), roll = 1)
        val twoRolled = state(withSeat(0, listOf(56, 10, YARD, YARD)), roll = 2)

        assertEquals(moveTokens(0, 1), LudoEngine.legalActions(oneRolled).toSet())
        assertEquals(moveTokens(1), LudoEngine.legalActions(twoRolled).toSet())
    }

    @Test
    fun aTokenAtHomeNeverMovesAgain() {
        // Edge: progress 57 is home. Only the token at 10 can move on a three.
        val before = state(withSeat(0, listOf(HOME, 10, YARD, YARD)), roll = 3)

        assertEquals(moveTokens(1), LudoEngine.legalActions(before).toSet())
    }

    @Test
    fun turnPassesWhenNoMoveIsPossible() {
        // From the all-yard start, a roll that is not a six has no legal token, so the
        // turn passes to another seat. The seed scan covers both outcomes.
        var passed = 0
        for (seed in 1L..200L) {
            val start = LudoEngine.initialState(LudoMatch(seed, Pack.MEDIUM))
            val startSeat = LudoEngine.sideToMove(start)
            val rolled = LudoEngine.applyAction(start, LudoAction.Roll)
            if (LudoEngine.sideToMove(rolled) != startSeat) {
                passed++
                assertNull(rolled.pendingRoll)
                // The next seat starts its own turn with a Roll.
                assertEquals(setOf<LudoAction>(LudoAction.Roll), LudoEngine.legalActions(rolled).toSet())
            }
        }
        assertTrue(passed > 0, "no seed passed the turn in 200 tries")
    }

    @Test
    fun illegalActionsThrowIllegalArgumentException() {
        val initial = LudoEngine.initialState(LudoMatch(9L, Pack.EASY))
        val pendingFive = state(withSeat(0, listOf(10, YARD, YARD, YARD)), roll = 5)
        val pendingThreeNearHome = state(withSeat(0, listOf(55, 10, YARD, YARD)), roll = 3)

        // A move before any roll.
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.applyAction(initial, LudoAction.MoveToken(0))
        }
        // A second roll while a roll is pending.
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.applyAction(pendingFive, LudoAction.Roll)
        }
        // A yard token on a five.
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.applyAction(pendingFive, LudoAction.MoveToken(1))
        }
        // Overshooting home with a roll of three from 55.
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.applyAction(pendingThreeNearHome, LudoAction.MoveToken(0))
        }
    }
}
