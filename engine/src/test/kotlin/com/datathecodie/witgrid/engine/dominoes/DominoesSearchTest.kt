package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesSearchTest {
    @Test
    fun doubleSixMasksCoverSevenTilesOfEachPip() {
        val seen = mutableSetOf<DominoTile>()
        for (index in 0 until DominoesTiles.COUNT) {
            val tile = DominoesTiles.tile(index)
            assertEquals(index, DominoesTiles.index(tile))
            assertTrue(seen.add(tile))
        }
        assertEquals(DominoesRules.fullSet.toSet(), seen)
        for (pip in 0 until DominoesTiles.PIP_COUNT) {
            assertEquals(7, DominoesTiles.matchCount(DominoesTiles.ALL_MASK, pip))
        }
    }

    @Test
    fun bitmaskPlayoutPassesBackAndPlaysTheLastTile() {
        val state = DominoesState(
            match = DominoesMatch(3L, Pack.HARD),
            hands = listOf(listOf(DominoTile(6, 6)), listOf(DominoTile(0, 0))),
            chain = listOf(DominoPlacement(DominoTile(1, 4), 1, 4)),
            boneyard = listOf(DominoTile(1, 6)),
            turn = 0,
        )

        assertEquals(DominoesAction.Draw, DominoesPolicy.preferredAction(state, Pack.HARD))
        assertEquals(DominoesAction.Draw, DominoesSearch.hardAction(state))

        val afterDraw = DominoesEngine.applyAction(state, DominoesAction.Draw)
        val connect = DominoesAction.Place(DominoTile(1, 6), DominoEnd.LEFT)
        assertEquals(connect, DominoesPolicy.preferredAction(afterDraw, Pack.HARD))
        assertEquals(connect, DominoesSearch.hardAction(afterDraw))

        val afterConnect = DominoesEngine.applyAction(afterDraw, connect)
        val finish = DominoesAction.Place(DominoTile(6, 6), DominoEnd.LEFT)
        assertEquals(finish, DominoesPolicy.preferredAction(afterConnect, Pack.HARD))
        assertEquals(finish, DominoesSearch.hardAction(afterConnect))
        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(DominoesEngine.applyAction(afterConnect, finish)))
        // A missed pass would block with 6|6 against 0|0 and award the seat that still holds 0|0.
        assertEquals(0, DominoesSearch.winnerOfKnownDeal(state))
    }

    @Test
    fun blockedDealUsesTheLowerPipTotal() {
        val humanWins = blocked(DominoTile(4, 4), DominoTile(5, 5))
        val drawn = blocked(DominoTile(4, 4), DominoTile(3, 5))

        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(humanWins))
        assertEquals(0, DominoesSearch.winnerOfKnownDeal(humanWins))
        assertEquals(MatchOutcome.DRAW, DominoesEngine.outcome(drawn))
        assertEquals(-1, DominoesSearch.winnerOfKnownDeal(drawn))
    }

    @Test
    fun knownDealAgreesWithHardPolicyOnTheEngine() {
        for (seed in longArrayOf(5L, 18L, 29L, 44L, 100L)) {
            val start = DominoesEngine.initialState(DominoesEngine.newMatch(seed, Pack.HARD))
            assertEquals(winnerByHardPolicy(start), DominoesSearch.winnerOfKnownDeal(start), "seed $seed")
        }
    }

    private fun winnerByHardPolicy(start: DominoesState): Int {
        var state = start
        var guard = 0
        while (DominoesEngine.outcome(state) == MatchOutcome.ONGOING) {
            val expected = DominoesPolicy.preferredAction(state, Pack.HARD)
            assertEquals(expected, DominoesSearch.hardAction(state), "step $guard")
            state = DominoesEngine.applyAction(state, expected)
            guard++
            check(guard < MOVE_LIMIT) { "Game did not end" }
        }
        return when (DominoesEngine.outcome(state)) {
            MatchOutcome.WIN -> 0
            MatchOutcome.LOSS -> 1
            MatchOutcome.DRAW -> -1
            MatchOutcome.ONGOING -> error("Unfinished match")
        }
    }

    private fun blocked(human: DominoTile, computer: DominoTile): DominoesState = DominoesState(
        match = DominoesMatch(1L, Pack.HARD),
        hands = listOf(listOf(human), listOf(computer)),
        chain = listOf(DominoPlacement(DominoTile(1, 2), 1, 2)),
        boneyard = emptyList(),
        turn = 0,
    )

    private companion object {
        const val MOVE_LIMIT = 80
    }
}
