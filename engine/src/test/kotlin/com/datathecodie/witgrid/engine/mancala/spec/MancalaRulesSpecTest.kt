package com.datathecodie.witgrid.engine.mancala.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaEngine
import com.datathecodie.witgrid.engine.mancala.MancalaMatch
import com.datathecodie.witgrid.engine.mancala.MancalaState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Plan 17.4: Kalah, 6 pits per side, 4 seeds per pit. Index layout from the state
// KDoc: 0..5 seat 0's pits, 6 seat 0's store, 7..12 seat 1's pits, 13 seat 1's store.
// Pit i sits opposite pit 12 - i. Every fixture below holds 48 seeds in total.
class MancalaRulesSpecTest {
    private val engine = MancalaEngine
    private val match = MancalaMatch(seed = 73L, strength = Pack.MEDIUM)

    private fun position(seeds: List<Int>, sideToMove: Int = 0): MancalaState =
        MancalaState(match, seeds, sideToMove)

    @Test
    fun startHasSixPitsOfFourSeedsOnEachSideAndEmptyStores() {
        val state = engine.initialState(match)

        assertEquals(listOf(4, 4, 4, 4, 4, 4, 0, 4, 4, 4, 4, 4, 4, 0), state.seeds)
        assertTrue(state.sideToMove in 0..1)
        assertNotNull(engine.sideToMove(state))
        assertEquals((0..5).map { MancalaAction(it) }, engine.legalActions(state))
        assertEquals(MatchOutcome.ONGOING, engine.outcome(state))
    }

    @Test
    fun sowingMovesOneSeedPerPitCounterClockwiseAndSkipsOpponentStore() {
        // Seat 0 sows 9 seeds from pit 5: store 6, pits 7..12, then the opponent store 13
        // is skipped, so the last two seeds land in pits 0 and 1. Pit 1 held 3 seeds before,
        // so the last seed does not capture. Store 13 stays 0, which shows the skip.
        val state = position(listOf(0, 3, 0, 0, 0, 9, 0, 6, 6, 6, 6, 6, 6, 0))
        val next = engine.applyAction(state, MancalaAction(5))

        assertEquals(listOf(1, 4, 0, 0, 0, 0, 1, 7, 7, 7, 7, 7, 7, 0), next.seeds)
        assertEquals(1, next.sideToMove)
    }

    @Test
    fun lastSeedInOwnStoreGivesTheSameSeatAnotherTurn() {
        // Pit 2 holds 4 seeds: pits 3, 4 and 5 each get one, and the fourth lands in store 6.
        val next = engine.applyAction(engine.initialState(match), MancalaAction(2))

        assertEquals(listOf(4, 4, 0, 5, 5, 5, 1, 4, 4, 4, 4, 4, 4, 0), next.seeds)
        assertEquals(0, next.sideToMove)
        assertEquals(listOf(0, 1, 3, 4, 5).map { MancalaAction(it) }, engine.legalActions(next))
    }

    @Test
    fun lastSeedInEmptyOwnPitCapturesOppositeSeedsIntoStore() {
        // Pit 2 has 1 seed and drops into empty pit 3. Pit 3 faces pit 9 (5 seeds), so both
        // go to store 6: 19 + 1 + 5 = 25. The turn then passes to seat 1.
        val state = position(listOf(1, 0, 1, 0, 0, 0, 19, 5, 0, 5, 0, 0, 0, 17))
        val next = engine.applyAction(state, MancalaAction(2))

        assertEquals(listOf(1, 0, 0, 0, 0, 0, 25, 5, 0, 0, 0, 0, 0, 17), next.seeds)
        assertEquals(1, next.sideToMove)
    }

    @Test
    fun emptyOppositePitMeansNoCapture() {
        // Pit 3 faces pit 9, which is empty. The single seed stays in pit 3, nothing moves
        // to the store, and the turn passes to seat 1.
        val state = position(listOf(1, 0, 1, 0, 0, 0, 19, 5, 0, 0, 0, 0, 0, 22))
        val next = engine.applyAction(state, MancalaAction(2))

        assertEquals(listOf(1, 0, 0, 1, 0, 0, 19, 5, 0, 0, 0, 0, 0, 22), next.seeds)
        assertEquals(1, next.sideToMove)
    }

    @Test
    fun emptyPitIsNotALegalAction() {
        // Pit 0 is empty, so only pits 1..5 are offered and sowing from pit 0 is refused.
        val state = position(listOf(0, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 0))

        assertEquals(listOf(1, 2, 3, 4, 5).map { MancalaAction(it) }, engine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, MancalaAction(0))
        }
    }

    @Test
    fun pitOutsideTheSeatIsRejected() {
        // Seat 0 owns pits 0..5 only. Pit 6 is a store and is not a legal sow.
        val state = engine.initialState(match)

        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, MancalaAction(6))
        }
    }

    @Test
    fun sowingThirteenSeedsLapsTheBoardAndCapturesIntoTheOriginPit() {
        // Pit 0 holds 13 seeds. Thirteen positions are visited: pits 1..5, store 6,
        // pits 7..12, skip store 13, then pit 0 itself. That pit was emptied at pick-up,
        // so the last seed captures pit 12 (3 + 1 = 4) and itself: store 6 = 1 + 4 + 1 = 6.
        val state = position(listOf(13, 0, 0, 0, 0, 0, 0, 3, 3, 3, 3, 3, 3, 17))
        val next = engine.applyAction(state, MancalaAction(0))

        assertEquals(listOf(0, 1, 1, 1, 1, 1, 6, 4, 4, 4, 4, 4, 0, 17), next.seeds)
        assertEquals(1, next.sideToMove)
    }

    @Test
    fun gameEndsWhenASideIsEmptyAndTheOtherSideSweepsIntoItsStore() {
        // Seat 0's only seed drops into store 6 (21), which empties seat 0's side. The game
        // ends at once, and seat 1's 10 seeds go to seat 1's store (17 + 10 = 27).
        val state = position(listOf(0, 0, 0, 0, 0, 1, 20, 10, 0, 0, 0, 0, 0, 17))
        val finished = engine.applyAction(state, MancalaAction(5))

        assertEquals(listOf(0, 0, 0, 0, 0, 0, 21, 0, 0, 0, 0, 0, 0, 27), finished.seeds)
        assertNull(engine.sideToMove(finished))
        assertTrue(engine.legalActions(finished).isEmpty())
        assertEquals(MatchOutcome.LOSS, engine.outcome(finished))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(finished, MancalaAction(0))
        }
    }

    @Test
    fun captureThatEmptiesOpponentSideSendsSeatZerosRemainingSeedsToItsStore() {
        // Seat 0 drops its seed from pit 2 into empty pit 3 and captures pit 9 (5 seeds).
        // That empties seat 1's side, so the game ends. Seat 0's remaining seed in pit 0
        // goes to store 6: 20 + 6 + 1 = 27. Seat 1 keeps store 13 = 21.
        val state = position(listOf(1, 0, 1, 0, 0, 0, 20, 0, 0, 5, 0, 0, 0, 21))
        val finished = engine.applyAction(state, MancalaAction(2))

        assertEquals(listOf(0, 0, 0, 0, 0, 0, 27, 0, 0, 0, 0, 0, 0, 21), finished.seeds)
        assertNull(engine.sideToMove(finished))
        assertEquals(MatchOutcome.WIN, engine.outcome(finished))
    }

    @Test
    fun moreSeedsWinsForTheHumanAndEqualSeedsDraw() {
        // Win: seat 0 ends with 31 in store 6 against 17 in store 13.
        val win = engine.applyAction(
            position(listOf(0, 0, 0, 0, 0, 1, 30, 2, 0, 0, 0, 0, 0, 15)),
            MancalaAction(5),
        )
        assertEquals(MatchOutcome.WIN, engine.outcome(win))

        // Draw: 24 against 24 once the last seed lands and seat 1 sweeps its 4 seeds.
        val draw = engine.applyAction(
            position(listOf(0, 0, 0, 0, 0, 1, 23, 4, 0, 0, 0, 0, 0, 20)),
            MancalaAction(5),
        )
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 24, 0, 0, 0, 0, 0, 0, 24), draw.seeds)
        assertEquals(MatchOutcome.DRAW, engine.outcome(draw))
    }
}
