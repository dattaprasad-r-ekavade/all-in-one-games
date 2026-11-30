package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChainBurstEngineTest {
    @Test
    fun criticalMassAndNeighboursMatchBoardGeometry() {
        assertEquals(2, ChainBurstRules.criticalMass(0))
        assertEquals(3, ChainBurstRules.criticalMass(1))
        assertEquals(4, ChainBurstRules.criticalMass(7))
        assertEquals(listOf(1, 6), ChainBurstRules.neighbours(0))
        assertEquals(listOf(1, 6, 8, 13), ChainBurstRules.neighbours(7))
        assertThrows(IllegalArgumentException::class.java) { ChainBurstRules.neighbours(36) }
    }

    @Test
    fun placingAtCriticalMassExplodesAndConvertsEveryNeighbour() {
        val match = ChainBurstEngine.newMatch(42, Pack.MEDIUM)
        val first = ChainBurstEngine.initialState(match)
        val afterHuman = ChainBurstEngine.applyAction(first, Place(0))
        val afterComputer = ChainBurstEngine.applyAction(afterHuman, Place(35))
        val afterExplosion = ChainBurstEngine.applyAction(afterComputer, Place(0))

        assertEquals(0, afterExplosion.orbs[0])
        assertEquals(0, afterExplosion.owners[0])
        assertEquals(1, afterExplosion.orbs[1])
        assertEquals(1, afterExplosion.orbs[6])
        assertEquals(ChainBurstRules.HUMAN_PLAYER_ID, afterExplosion.owners[1])
        assertEquals(ChainBurstRules.HUMAN_PLAYER_ID, afterExplosion.owners[6])
        assertEquals(3, afterExplosion.orbs.sum())
        assertEquals(MatchOutcome.ONGOING, ChainBurstEngine.outcome(afterExplosion))
    }

    @Test
    fun legalActionsRequireEmptyOrOwnedCellAndRejectMovesAfterWin() {
        val initial = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(1, Pack.EASY))
        val afterHuman = ChainBurstEngine.applyAction(initial, Place(0))
        val afterComputer = ChainBurstEngine.applyAction(afterHuman, Place(35))
        assertFalse(ChainBurstEngine.legalActions(afterComputer).contains(Place(35)))
        assertTrue(ChainBurstEngine.legalActions(afterComputer).contains(Place(0)))
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(afterComputer, Place(35))
        }

        val won = afterComputer.copy(
            owners = afterComputer.owners.mapIndexed { cell, owner ->
                if (cell == 35) ChainBurstRules.HUMAN_PLAYER_ID else owner
            },
        )
        assertEquals(MatchOutcome.WIN, ChainBurstEngine.outcome(won))
        assertTrue(ChainBurstEngine.legalActions(won).isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(won, Place(0))
        }
    }

    @Test
    fun matchContractAndCodecPreserveTheCompletePosition() {
        val match = ChainBurstEngine.newMatch(-1234, Pack.HARD)
        val initial = ChainBurstEngine.initialState(match)
        val position = ChainBurstEngine.applyAction(
            ChainBurstEngine.applyAction(initial, Place(0)),
            Place(35),
        )
        val decoded = ChainBurstEngine.decodeState(ChainBurstEngine.encodeState(position))

        assertEquals(position, decoded)
        assertEquals(match, ChainBurstEngine.matchOf(decoded))
        assertEquals(listOf(1, 2), ChainBurstEngine.players(match).map { it.id })
        assertTrue(ChainBurstEngine.players(match).first().isHuman)
        assertEquals(1, ChainBurstEngine.sideToMove(decoded)?.id)
        assertTrue(
            ChainBurstEngine.legalActions(decoded).contains(
                checkNotNull(ChainBurstEngine.computerAction(decoded, Pack.HARD)),
            ),
        )
        val ended = decoded.copy(
            owners = List(36) { cell -> if (cell == 0 || cell == 1) 1 else 0 },
            orbs = List(36) { cell -> if (cell == 0 || cell == 1) 1 else 0 },
        )
        assertEquals(MatchOutcome.WIN, ChainBurstEngine.outcome(ended))
        assertNull(ChainBurstEngine.sideToMove(ended))
        assertNull(ChainBurstEngine.computerAction(ended, Pack.HARD))
        assertTrue(
            ChainBurstEngine.legalActions(initial).contains(checkNotNull(ChainBurstEngine.hintAction(initial))),
        )
    }

    @Test
    fun computerActionIsDeterministicLegalForEveryPackAndHintsUseExpert() {
        for (pack in Pack.values()) {
            val match = ChainBurstEngine.newMatch(7182, pack)
            var state = ChainBurstEngine.initialState(match)
            state = ChainBurstEngine.applyAction(state, Place(0))
            state = ChainBurstEngine.applyAction(state, Place(35))

            val chosen = ChainBurstEngine.computerAction(state, pack)
            assertTrue(ChainBurstEngine.legalActions(state).contains(checkNotNull(chosen)))
            assertEquals(chosen, ChainBurstEngine.computerAction(state, pack))

            assertEquals(
                ChainBurstEngine.computerAction(state, Pack.EXPERT),
                ChainBurstEngine.hintAction(state),
            )
            val humanTurn = ChainBurstEngine.applyAction(state, checkNotNull(chosen))
            assertNull(ChainBurstEngine.hintAction(humanTurn))
        }
    }

    @Test
    fun codecRejectsWrongGameAndInvalidBoardState() {
        val state = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(8, Pack.EASY))
        val bytes = ChainBurstEngine.encodeState(state)
        val wrongMagic = bytes.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
        assertThrows(IllegalArgumentException::class.java) { ChainBurstEngine.decodeState(wrongMagic) }
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.encodeState(state.copy(owners = listOf(0)))
        }
    }
}
