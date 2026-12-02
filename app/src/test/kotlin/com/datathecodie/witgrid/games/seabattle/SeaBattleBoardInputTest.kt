package com.datathecodie.witgrid.games.seabattle

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleEngine
import com.datathecodie.witgrid.engine.seabattle.SeaBattleMatch
import com.datathecodie.witgrid.engine.seabattle.ShipOrientation
import com.datathecodie.witgrid.engine.seabattle.ShipPlacement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SeaBattleBoardInputTest {
    @Test
    fun onlyAnActiveTargetCellExposesATapAction() {
        assertTrue(seaBattleCellIsInteractive(SeaBattleBoardSide.COMPUTER, enabled = true))
        assertFalse(seaBattleCellIsInteractive(SeaBattleBoardSide.COMPUTER, enabled = false))
        assertFalse(seaBattleCellIsInteractive(SeaBattleBoardSide.HUMAN, enabled = false))
    }

    @Test
    fun humanTargetTapsPlayASeededMatchFixtureToTheEnd() {
        val fixtureMatch = SeaBattleMatch(seed = 87L, strength = Pack.EASY)
        val baseState = SeaBattleEngine.initialState(fixtureMatch)
        val fixtureFleet = listOf(
            ShipPlacement(5, 0, ShipOrientation.HORIZONTAL),
            ShipPlacement(4, 10, ShipOrientation.HORIZONTAL),
            ShipPlacement(3, 20, ShipOrientation.HORIZONTAL),
            ShipPlacement(3, 30, ShipOrientation.HORIZONTAL),
            ShipPlacement(2, 40, ShipOrientation.HORIZONTAL),
        )
        var state = SeaBattleEngine.applyAction(baseState, SeaBattleAction.PlaceFleet(fixtureFleet))

        for (target in state.computerFleet) {
            val action = SeaBattleBoardInput.fireAction(state, target)
            assertEquals(SeaBattleAction.Fire(target), action)
            state = SeaBattleEngine.applyAction(state, checkNotNull(action))
            if (SeaBattleEngine.outcome(state) == MatchOutcome.ONGOING) {
                val computerAction = checkNotNull(SeaBattleEngine.computerAction(state, Pack.EASY))
                state = SeaBattleEngine.applyAction(state, computerAction)
            }
        }

        assertEquals(MatchOutcome.WIN, SeaBattleEngine.outcome(state))
        assertNull(SeaBattleBoardInput.fireAction(state, state.computerFleet.first()))
    }

    @Test
    fun onlyHumanTurnAndUnfiredCellsProduceActions() {
        val initial = SeaBattleEngine.initialState(SeaBattleEngine.newMatch(5L, Pack.EASY))
        assertTrue(SeaBattleBoardInput.placeFleetAction(initial) is SeaBattleAction.PlaceFleet)
        assertNull(SeaBattleBoardInput.fireAction(initial, 0))
        val placed = SeaBattleEngine.applyAction(initial, checkNotNull(SeaBattleBoardInput.placeFleetAction(initial)))
        val fired = SeaBattleEngine.applyAction(placed, checkNotNull(SeaBattleBoardInput.fireAction(placed, 0)))

        assertNull(SeaBattleBoardInput.fireAction(fired, 1))
        val computerAction = checkNotNull(SeaBattleEngine.computerAction(fired, Pack.EASY))
        val computerTurn = SeaBattleEngine.applyAction(fired, computerAction)
        assertNull(SeaBattleBoardInput.fireAction(computerTurn, 0))
        assertTrue(SeaBattleBoardInput.fireAction(computerTurn, 1) is SeaBattleAction.Fire)
    }
}
