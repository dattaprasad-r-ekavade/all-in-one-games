package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.ai.compareStrengths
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
        assertEquals(SeaBattleEngine.legalActions(state).single(), SeaBattleEngine.hintAction(state))
        assertEquals(
            SeaBattleEngine.legalActions(state),
            SeaBattleEngine.legalActions(SeaBattleEngine.initialState(match)),
        )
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
        assertTrue(checkNotNull(SeaBattleEngine.hintAction(afterComputer)) in SeaBattleEngine.legalActions(afterComputer))
        assertEquals(
            SeaBattleEngine.hintAction(afterComputer),
            SeaBattleEngine.hintAction(afterComputer),
        )
        assertNotNull(SeaBattleEngine.computerAction(afterComputer, Pack.EASY))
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
        val lost = initial.copy(
            humanFleet = fleet,
            humanShots = setOf(0),
            computerShots = fleet,
            humanToMove = false,
        )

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

        val omittedHumanHit = placed.copy(
            humanShots = setOf(initial.computerFleet.first()),
            humanHits = emptySet(),
            humanToMove = false,
        )
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(omittedHumanHit))
        }

        val omittedComputerHit = placed.copy(
            humanShots = setOf((0 until SeaBattleState.BOARD_CELLS).first { it !in initial.computerFleet }),
            computerShots = setOf(checkNotNull(placed.humanFleet).first()),
            computerHits = emptySet(),
            humanToMove = true,
        )
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(omittedComputerHit))
        }
    }

    @Test
    fun shotFeedbackIsRecordedAndRoundTrips() {
        val match = SeaBattleEngine.newMatch(19L, Pack.EXPERT)
        val initial = SeaBattleEngine.initialState(match)
        val placed = SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet))
        val computerFleetHit = initial.computerFleet.first()
        val afterHuman = SeaBattleEngine.applyAction(placed, SeaBattleAction.Fire(computerFleetHit))
        val computerShot = checkNotNull(SeaBattleEngine.computerAction(afterHuman, Pack.EXPERT)) as SeaBattleAction.Fire
        val afterComputer = SeaBattleEngine.applyAction(afterHuman, computerShot)
        val restored = SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(afterComputer))

        assertEquals(setOf(computerFleetHit), afterHuman.humanHits)
        assertEquals(computerShot.cell in validFleet.flatMap { ship ->
            (0 until ship.length).map { offset ->
                if (ship.orientation == ShipOrientation.HORIZONTAL) ship.startCell + offset
                else ship.startCell + offset * SeaBattleState.BOARD_SIZE
            }
        }, afterComputer.computerHits.contains(computerShot.cell))
        assertEquals(afterComputer.humanHits, restored.humanHits)
        assertEquals(afterComputer.computerHits, restored.computerHits)
        assertEquals(afterComputer, restored)
    }

    @Test
    fun huntAndTargetUsesRevealedHitAndReturnsOnlyUnfiredCells() {
        val hitCell = 44
        val possibleTargetCells = setOf(34, 43, 45, 54)
        val shots = (0 until SeaBattleState.BOARD_CELLS).toSet() - possibleTargetCells - hitCell
        val shot = checkNotNull(SeaBattleAi.chooseShot(shots + hitCell, setOf(hitCell), Pack.EXPERT, seed = 811L))

        assertTrue(shot in possibleTargetCells)
        assertTrue(shot !in shots + hitCell)
        assertEquals(
            shot,
            SeaBattleAi.chooseShot(shots + hitCell, setOf(hitCell), Pack.EXPERT, seed = 811L),
        )
        assertNull(SeaBattleAi.chooseShot((0 until 100).toSet(), emptySet(), Pack.EXPERT, seed = 1L))
    }

    @Test
    fun strongerPacksBeatThePreviousPackAcrossOneHundredSeededMatches() {
        for ((weaker, stronger) in Pack.entries.zipWithNext()) {
            val result = compareStrengths(
                engine = SeaBattleEngine,
                first = stronger,
                second = weaker,
                games = 100,
                seed = 52_001L,
            )

            assertEquals(100, result.firstWins + result.secondWins + result.draws)
            assertTrue(result.firstWins > 60) { "$stronger over $weaker: $result" }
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
