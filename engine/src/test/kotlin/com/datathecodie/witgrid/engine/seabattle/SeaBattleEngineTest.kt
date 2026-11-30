package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SeaBattleEngineTest {
    @Test
    fun matchSetupIsSeededAndExposesTheF2Seats() {
        val match = SeaBattleEngine.newMatch(712L, Pack.MEDIUM)
        val state = SeaBattleEngine.initialState(match)

        assertEquals("seabattle", SeaBattleEngine.id)
        assertEquals(match, SeaBattleEngine.matchOf(state))
        assertEquals(2, SeaBattleEngine.players(match).size)
        assertTrue(SeaBattleEngine.players(match)[0].isHuman)
        assertFalse(SeaBattleEngine.players(match)[1].isHuman)
        assertEquals(state.computerFleet, SeaBattleEngine.initialState(match).computerFleet)
        assertEquals(17, state.computerFleet.size)
        assertEquals(MatchOutcome.ONGOING, SeaBattleEngine.outcome(state))
        assertEquals(SeaBattleEngine.players(match)[0], SeaBattleEngine.sideToMove(state))
        assertEquals(1, SeaBattleEngine.legalActions(state).size)
    }

    @Test
    fun fleetPlacementValidatesLengthsBoundsAndOverlap() {
        val initial = SeaBattleEngine.initialState(SeaBattleEngine.newMatch(1L, Pack.EASY))
        val placed = SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet))

        assertEquals(17, placed.humanFleet?.size)
        assertEquals(100, SeaBattleEngine.legalActions(placed).size)
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet.dropLast(1)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(
                initial,
                SeaBattleAction.PlaceFleet(validFleet + ShipPlacement(2, 50, ShipOrientation.HORIZONTAL)),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(
                initial,
                SeaBattleAction.PlaceFleet(
                    validFleet.dropLast(1) + ShipPlacement(2, 4, ShipOrientation.HORIZONTAL),
                ),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(
                initial,
                SeaBattleAction.PlaceFleet(validFleet.dropLast(1) + ShipPlacement(2, 9, ShipOrientation.HORIZONTAL)),
            )
        }
    }

    @Test
    fun shotsAlternateAndRejectRepeatedCells() {
        val match = SeaBattleEngine.newMatch(19L, Pack.EASY)
        val placed = SeaBattleEngine.applyAction(
            SeaBattleEngine.initialState(match),
            SeaBattleAction.PlaceFleet(validFleet),
        )
        val afterHuman = SeaBattleEngine.applyAction(placed, SeaBattleAction.Fire(99))

        assertEquals(SeaBattleEngine.players(match)[1], SeaBattleEngine.sideToMove(afterHuman))
        assertEquals(100, SeaBattleEngine.legalActions(afterHuman).size)
        assertNotNull(SeaBattleEngine.computerAction(afterHuman, Pack.EASY))
        val afterComputer = SeaBattleEngine.applyAction(afterHuman, SeaBattleAction.Fire(0))
        assertEquals(SeaBattleEngine.players(match)[0], SeaBattleEngine.sideToMove(afterComputer))
        assertEquals(99, SeaBattleEngine.legalActions(afterComputer).size)
        assertEquals(SeaBattleAction.Fire(0), SeaBattleEngine.hintAction(afterComputer))
        assertNull(SeaBattleEngine.computerAction(afterComputer, Pack.EASY))
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(afterComputer, SeaBattleAction.Fire(99))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(afterComputer, SeaBattleAction.Fire(100))
        }
    }

    @Test
    fun outcomeEndsWhenEitherFleetIsCleared() {
        val initial = SeaBattleEngine.initialState(SeaBattleEngine.newMatch(23L, Pack.EXPERT))
        val fleet = checkNotNull(SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet)).humanFleet)
        val won = initial.copy(humanFleet = fleet, humanShots = initial.computerFleet)
        val lost = initial.copy(humanFleet = fleet, computerShots = fleet, humanToMove = false)

        assertEquals(MatchOutcome.WIN, SeaBattleEngine.outcome(won))
        assertEquals(MatchOutcome.LOSS, SeaBattleEngine.outcome(lost))
        assertNull(SeaBattleEngine.sideToMove(won))
        assertTrue(SeaBattleEngine.legalActions(won).isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(won, SeaBattleAction.Fire(0))
        }
    }

    @Test
    fun stateCodecPreservesEveryMatchFieldAndRejectsOtherGames() {
        val match = SeaBattleEngine.newMatch(-45L, Pack.HARD)
        val initial = SeaBattleEngine.initialState(match)
        val placed = SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet))
        val state = SeaBattleEngine.applyAction(placed, SeaBattleAction.Fire(38))
        val restored = SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(state))

        assertEquals(state, restored)
        assertEquals(state.match, SeaBattleEngine.matchOf(restored))
        assertEquals(MatchOutcome.ONGOING, SeaBattleEngine.outcome(restored))
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.decodeState(byteArrayOf(0, 0, 0, 0, 1))
        }
    }

    private companion object {
        val validFleet = listOf(
            ShipPlacement(5, 0, ShipOrientation.HORIZONTAL),
            ShipPlacement(4, 10, ShipOrientation.HORIZONTAL),
            ShipPlacement(3, 20, ShipOrientation.HORIZONTAL),
            ShipPlacement(3, 30, ShipOrientation.HORIZONTAL),
            ShipPlacement(2, 40, ShipOrientation.HORIZONTAL),
        )
    }
}
