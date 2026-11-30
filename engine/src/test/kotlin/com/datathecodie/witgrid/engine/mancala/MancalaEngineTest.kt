package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MancalaEngineTest {
    private val engine = MancalaEngine
    private val match = engine.newMatch(seed = 73L, strength = Pack.MEDIUM)

    @Test
    fun initialStateHasKalahSetupAndHumanStarts() {
        val state = engine.initialState(match)

        assertEquals("mancala", engine.id)
        assertEquals(match, engine.matchOf(state))
        assertEquals(0, state.sideToMove)
        assertEquals(List(14) { index -> if (index == 6 || index == 13) 0 else 4 }, state.seeds)
        assertEquals((0..5).map(::MancalaAction), engine.legalActions(state))
        assertEquals(0, engine.sideToMove(state)?.id)
        assertEquals(MatchOutcome.ONGOING, engine.outcome(state))
        assertEquals(listOf(true, false), engine.players(match).map { it.isHuman })
        assertTrue(checkNotNull(engine.computerAction(state, Pack.EXPERT)) in engine.legalActions(state))
    }

    @Test
    fun lastSeedInOwnStoreGrantsAnotherTurn() {
        val next = engine.applyAction(engine.initialState(match), MancalaAction(2))

        assertEquals(1, next.seeds[3])
        assertEquals(1, next.seeds[4])
        assertEquals(1, next.seeds[5])
        assertEquals(1, next.seeds[6])
        assertEquals(0, next.sideToMove)
    }

    @Test
    fun emptyLandingPitCapturesOppositeSeeds() {
        val state = MancalaState(match, listOf(0, 42, 1, 0, 0, 0, 0, 0, 0, 5, 0, 0, 0, 0), 0)
        val next = engine.applyAction(state, MancalaAction(2))

        assertEquals(6, next.seeds[6])
        assertEquals(0, next.seeds[3])
        assertEquals(0, next.seeds[9])
        assertEquals(1, next.sideToMove)
    }

    @Test
    fun finishingAnEmptySideSweepsRemainingSeedsAndSetsOutcome() {
        val state = MancalaState(match, listOf(0, 0, 0, 0, 0, 1, 20, 10, 0, 0, 0, 0, 0, 17), 0)
        val finished = engine.applyAction(state, MancalaAction(5))

        assertTrue(MancalaRules.isTerminal(finished))
        assertEquals(21, finished.seeds[6])
        assertEquals(27, finished.seeds[13])
        assertTrue(finished.seeds.slice(0..5).all { it == 0 })
        assertTrue(finished.seeds.slice(7..12).all { it == 0 })
        assertEquals(MatchOutcome.LOSS, engine.outcome(finished))
        assertEquals(21, MancalaRules.finalScore(finished, 0))
        assertEquals(27, MancalaRules.finalScore(finished, 1))
        assertNull(engine.sideToMove(finished))
        assertTrue(engine.legalActions(finished).isEmpty())
        assertNull(engine.computerAction(finished, Pack.EXPERT))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(finished, MancalaAction(0))
        }
    }

    @Test
    fun tiedFinishedGameIsADraw() {
        val tied = MancalaState(match, listOf(0, 0, 0, 0, 0, 0, 24, 0, 0, 0, 0, 0, 0, 24), 0)

        assertTrue(MancalaRules.isTerminal(tied))
        assertEquals(MatchOutcome.DRAW, engine.outcome(tied))
    }

    @Test
    fun illegalEmptyPitAndInvalidActionsAreRejected() {
        val state = engine.initialState(match)
        assertThrows(IllegalArgumentException::class.java) { MancalaAction(6) }
        val emptyPitState = MancalaState(match, listOf(0, 42, 1, 0, 0, 0, 0, 0, 0, 5, 0, 0, 0, 0), 0)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(emptyPitState, MancalaAction(0))
        }
        assertFalse(engine.legalActions(state).isEmpty())
    }

    @Test
    fun stateCodecRoundTripsAllPositionFields() {
        val state = engine.applyAction(engine.initialState(match), MancalaAction(2))
        val restored = engine.decodeState(engine.encodeState(state))

        assertEquals(state, restored)
        assertEquals(state.match.seed, restored.match.seed)
        assertEquals(state.match.strength, restored.match.strength)
        assertEquals(state.sideToMove, restored.sideToMove)
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(byteArrayOf(1, 2, 3)) }
    }

    @Test
    fun stateRejectsInvalidSeedTotalsAndSide() {
        assertThrows(IllegalArgumentException::class.java) {
            MancalaState(match, List(14) { 0 }, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            MancalaState(match, MancalaState.initial(match).seeds, 2)
        }
        assertThrows(IllegalArgumentException::class.java) {
            MancalaState(match, listOf(0, 0, 0, 0, 0, 0, 20, 28, 0, 0, 0, 0, 0, 0), 0)
        }
    }
}
