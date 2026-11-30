package com.datathecodie.witgrid.engine.chainburst.spec

import com.datathecodie.witgrid.engine.chainburst.ChainBurstEngine
import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/*
 * Independent spec tests for Chain Burst, written from plan section 17.4 and the
 * Family C rules in plan sections 8.4 and 17.2. Fixtures are hand-checked; each
 * expected value carries a comment with the arithmetic.
 *
 * Plan gaps (see handoff): plan 17.4 gives no board size and no critical-mass
 * paragraph. The tests assume the 6x6 board the engine exposes through
 * ChainBurstRules.ROWS and COLUMNS, and orthogonal neighbours only (critical mass =
 * neighbour count: corner 2, edge 3, inside 4). Player 1 is the human, player 2 the
 * computer, owner 0 means empty.
 *
 * Grid reference for 6x6 (cell = row * 6 + column):
 *   corners: 0, 5, 30, 35   edges: 1-4, 31-34, 6, 12, 18, 24, 11, 17, 23, 29
 *   inside: the 16 cells with row and column in 1..4, e.g. 7, 14, 20.
 */
class ChainBurstSpecTest {
    @Test
    fun engineIdAndSeatsMatchThePlan() {
        assertEquals("chainburst", ChainBurstEngine.id)
        val players = ChainBurstEngine.players(ChainBurstEngine.newMatch(1L, Pack.EASY))
        assertEquals(2, players.size)
        assertEquals(1, players.count { it.isHuman })
        assertEquals(1, players.single { it.isHuman }.id)
    }

    @Test
    fun criticalMassIsTheOrthogonalNeighbourCount() {
        // Corners have 2 neighbours, edge cells 3, inside cells 4.
        assertEquals(2, ChainBurstRules.criticalMass(0))
        assertEquals(2, ChainBurstRules.criticalMass(5))
        assertEquals(2, ChainBurstRules.criticalMass(30))
        assertEquals(2, ChainBurstRules.criticalMass(35))
        assertEquals(3, ChainBurstRules.criticalMass(1))
        assertEquals(3, ChainBurstRules.criticalMass(6))
        assertEquals(3, ChainBurstRules.criticalMass(31))
        assertEquals(4, ChainBurstRules.criticalMass(7))
        assertEquals(4, ChainBurstRules.criticalMass(14))
        for (cell in 0 until 36) {
            assertEquals(ChainBurstRules.neighbours(cell).size, ChainBurstRules.criticalMass(cell))
        }
    }

    @Test
    fun neighboursAreOnlyOrthogonalAndInsideTheBoard() {
        // Cell 0 touches 1 (right) and 6 (below). Cell 7 touches 1, 6, 8, 13.
        assertEquals(listOf(1, 6), ChainBurstRules.neighbours(0).sorted())
        assertEquals(listOf(0, 2, 7), ChainBurstRules.neighbours(1).sorted())
        assertEquals(listOf(1, 6, 8, 13), ChainBurstRules.neighbours(7).sorted())
        // Cell 35 is the bottom-right corner: 29 above and 34 to the left.
        assertEquals(listOf(29, 34), ChainBurstRules.neighbours(35).sorted())
        // Cell 5 is the top-right corner, so cell 6 (start of row 2) is NOT its neighbour.
        assertEquals(listOf(4, 11), ChainBurstRules.neighbours(5).sorted())
    }

    @Test
    fun emptyBoardOffersEveryCellAndTheHumanMovesFirst() {
        val initial = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM))
        assertEquals((0 until 36).toList(), ChainBurstEngine.legalActions(initial).map { it.cell }.sorted())
        val mover = ChainBurstEngine.sideToMove(initial)
        assertNotNull(mover)
        assertTrue(mover != null && mover.isHuman)
        assertEquals(MatchOutcome.ONGOING, ChainBurstEngine.outcome(initial))
    }

    @Test
    fun placingOnAnEmptyCellPlacesOneOrbAndPassesTheTurn() {
        val initial = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM))
        val after = ChainBurstEngine.applyAction(initial, Place(7))
        // Cell 7 is inside the board (critical mass 4), so 1 orb does not explode.
        assertEquals(1, after.orbs[7])
        assertEquals(1, after.owners[7])
        assertEquals(1, after.orbs.sum())
        assertEquals(2, ChainBurstEngine.sideToMove(after)?.id)
    }

    @Test
    fun placingOnAnOwnCellAddsOneOrbBelowCriticalMass() {
        // Cell 2 is an edge cell (critical mass 3). One orb plus one is 2, below 3.
        val state = position(owners = mapOf(2 to HUMAN), orbs = mapOf(2 to 1))
        val after = ChainBurstEngine.applyAction(state, Place(2))
        assertEquals(2, after.orbs[2])
        assertEquals(HUMAN, after.owners[2])
        assertEquals(2, after.orbs.sum())
    }

    @Test
    fun opponentCellIsNotLegalAndPlacingOnItThrows() {
        // Cell 5 belongs to the computer, so the human may not place there.
        val state = position(owners = mapOf(5 to COMPUTER), orbs = mapOf(5 to 1))
        assertFalse(ChainBurstEngine.legalActions(state).map { it.cell }.contains(5))
        assertTrue(ChainBurstEngine.legalActions(state).map { it.cell }.contains(0))
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(state, Place(5))
        }
    }

    @Test
    fun placingOffTheBoardThrowsIllegalArgument() {
        val initial = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM))
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(initial, Place(36))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(initial, Place(-1))
        }
    }

    @Test
    fun placingOnTheComputersTurnWithHumanCellThrows() {
        // After the human's move it is the computer's turn; the human's cell 0 is then an opponent cell.
        val afterHuman = ChainBurstEngine.applyAction(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM)),
            Place(0),
        )
        assertFalse(ChainBurstEngine.legalActions(afterHuman).map { it.cell }.contains(0))
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(afterHuman, Place(0))
        }
    }

    @Test
    fun placingAtCriticalMassExplodesTheCellAndConvertsEachNeighbour() {
        // Corner 0 holds 1 human orb. Placing makes 2, which is its critical mass.
        // It empties; cells 1 and 6 each gain one orb and become human.
        val state = position(owners = mapOf(0 to HUMAN), orbs = mapOf(0 to 1))
        val after = ChainBurstEngine.applyAction(state, Place(0))
        assertEquals(0, after.orbs[0])
        assertEquals(1, after.orbs[1])
        assertEquals(HUMAN, after.owners[1])
        assertEquals(1, after.orbs[6])
        assertEquals(HUMAN, after.owners[6])
        assertEquals(2, after.orbs.sum())
    }

    @Test
    fun neighbourOfTheOtherColourTurnsToTheExploderColour() {
        // Cell 1 belongs to the computer with 1 orb. The human's explosion at 0 adds one
        // orb to cell 1, making 2 (below its critical mass 3). Cell 1 turns human.
        val state = position(owners = mapOf(0 to HUMAN, 1 to COMPUTER), orbs = mapOf(0 to 1, 1 to 1))
        val after = ChainBurstEngine.applyAction(state, Place(0))
        assertEquals(2, after.orbs[1])
        assertEquals(HUMAN, after.owners[1])
        assertEquals(1, after.orbs[6])
        assertEquals(HUMAN, after.owners[6])
        assertTrue(after.owners.none { it == COMPUTER })
    }

    @Test
    fun chainReactionRunsUntilTheBoardIsStable() {
        // Hand-checked chain. Critical masses: 0=2, 1=3, 6=3, 2=3, 7=4, 12=3.
        // Start: o0=1, o1=2, o6=2. Human places on 0, so o0=2.
        //   explode 0 (2 of 2): o0=0, o1=3, o6=3
        //   explode 1 (3 of 3): o1=0, o0=1, o2=1, o7=1
        //   explode 6 (3 of 3): o6=0, o0=2, o7=2, o12=1
        //   explode 0 (2 of 2): o0=0, o1=1, o6=1
        //   stable: o1=1, o2=1, o6=1, o7=2, o12=1 (all below their critical mass)
        // Four explosions in total: the placed one and three chained ones.
        val after = ChainBurstEngine.applyAction(chainFixture(), Place(0))
        val expectedOrbs = mapOf(1 to 1, 2 to 1, 6 to 1, 7 to 2, 12 to 1)
        for (cell in 0 until 36) {
            assertEquals(expectedOrbs[cell] ?: 0, after.orbs[cell], "orbs on cell $cell")
            assertTrue(after.orbs[cell] < ChainBurstRules.criticalMass(cell))
        }
        // Orbs are conserved: 1 + 2 + 2 before the placement, plus 1 placed, makes 6.
        assertEquals(6, after.orbs.sum())
        for (cell in expectedOrbs.keys) {
            assertEquals(HUMAN, after.owners[cell])
        }
        assertEquals(2, ChainBurstEngine.sideToMove(after)?.id)
    }

    @Test
    fun chainReactionOnAFullBoardEndsWithoutLooping() {
        // Every cell is human with 1 orb, so the board is full and all placements are own-cell moves.
        // Placing on corner 0 makes 2 (critical mass 2): it explodes. Cells 1 and 6 each get one
        // orb to 2, below their critical mass 3, so the chain stops. Total 36 + 1 placed = 37.
        val owners = (0 until 36).associateWith { HUMAN }
        val orbs = (0 until 36).associateWith { 1 }
        val full = position(owners = owners, orbs = orbs)
        assertEquals(36, ChainBurstEngine.legalActions(full).size)
        val after = ChainBurstEngine.applyAction(full, Place(0))
        assertEquals(0, after.orbs[0])
        assertEquals(2, after.orbs[1])
        assertEquals(2, after.orbs[6])
        assertEquals(37, after.orbs.sum())
        for (cell in 0 until 36) {
            assertTrue(after.orbs[cell] < ChainBurstRules.criticalMass(cell))
        }
    }

    @Test
    fun crowdedBoardStopsExplodingWhenTheOtherPlayerHasNoCells() {
        val owners = List(36) { cell ->
            when (cell) {
                1 -> HUMAN
                35 -> 0
                else -> COMPUTER
            }
        }
        val orbs = List(36) { cell -> if (owners[cell] == 0) 0 else ChainBurstRules.criticalMass(cell) - 1 }
        val state = ChainBurstState(
            match = ChainBurstEngine.newMatch(3L, Pack.MEDIUM),
            owners = owners,
            orbs = orbs,
            turnPlayerId = COMPUTER,
            moveCount = orbs.sum(),
        )

        val ended = ChainBurstEngine.applyAction(state, Place(0))

        assertEquals(MatchOutcome.LOSS, ChainBurstEngine.outcome(ended))
        assertNull(ChainBurstEngine.sideToMove(ended))
        // Corner 0 converts the final human cell and leaves both edge neighbours at their threshold.
        assertEquals(0, ended.orbs[0])
        assertEquals(COMPUTER, ended.owners[1])
        assertEquals(3, ended.orbs[1])
        assertEquals(3, ended.orbs[6])
        assertEquals(orbs.sum() + 1, ended.orbs.sum())
        assertEquals(ended, ChainBurstEngine.decodeState(ChainBurstEngine.encodeState(ended)))
    }

    @Test
    fun firstHumanMoveDoesNotEndTheMatchWhileTheComputerHasNoOrbs() {
        // Both seats start with no orbs. The computer has not moved yet, so the empty
        // computer side cannot be a loss after the human's first move (first-turn exception,
        // brief rule; not stated in plan 17.4).
        val afterHuman = ChainBurstEngine.applyAction(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM)),
            Place(0),
        )
        assertEquals(MatchOutcome.ONGOING, ChainBurstEngine.outcome(afterHuman))
        assertNotNull(ChainBurstEngine.sideToMove(afterHuman))
    }

    @Test
    fun playerWithNoOrbsLosesOnceBothHaveMoved() {
        // Both have moved (moveCount 2) and the computer has no orbs: the human wins.
        val humanWins = position(owners = mapOf(0 to HUMAN), orbs = mapOf(0 to 1), moveCount = 2)
        assertEquals(MatchOutcome.WIN, ChainBurstEngine.outcome(humanWins))
        assertNull(ChainBurstEngine.sideToMove(humanWins))
        assertTrue(ChainBurstEngine.legalActions(humanWins).isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            ChainBurstEngine.applyAction(humanWins, Place(1))
        }

        // Both have moved and the human has no orbs: the computer wins, which is a loss for the human.
        val humanLoses = position(owners = mapOf(20 to COMPUTER), orbs = mapOf(20 to 1), moveCount = 2)
        assertEquals(MatchOutcome.LOSS, ChainBurstEngine.outcome(humanLoses))
        assertNull(ChainBurstEngine.sideToMove(humanLoses))
        assertTrue(ChainBurstEngine.legalActions(humanLoses).isEmpty())
    }

    @Test
    fun expertTakesTheMoveThatWinsImmediately() {
        // Human has one orb on 0 (critical mass 2). Computer has 2 orbs on 1 (critical mass 3).
        // Computer places on 1: it explodes, and 0 turns computer with 2 orbs, which explodes too.
        // The human owns nothing, so Place(1) is the only immediate win.
        val state = position(
            owners = mapOf(0 to HUMAN, 1 to COMPUTER),
            orbs = mapOf(0 to 1, 1 to 2),
            turnPlayerId = COMPUTER,
            moveCount = 1,
        )
        assertEquals(Place(1), ChainBurstEngine.computerAction(state, Pack.EXPERT))
        val after = ChainBurstEngine.applyAction(state, Place(1))
        assertEquals(MatchOutcome.LOSS, ChainBurstEngine.outcome(after))
    }

    @Test
    fun hintOnTheHumanTurnIsALegalAction() {
        val initial = ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM))
        val hint = ChainBurstEngine.hintAction(initial)
        assertTrue(hint != null && ChainBurstEngine.legalActions(initial).contains(hint))
    }

    @Test
    fun hintIsNullOnTheComputerTurn() {
        val afterHuman = ChainBurstEngine.applyAction(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(42L, Pack.MEDIUM)),
            Place(7),
        )
        assertNull(ChainBurstEngine.hintAction(afterHuman))
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        val first = ChainBurstEngine.applyAction(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(7L, Pack.HARD)),
            Place(0),
        )
        val second = ChainBurstEngine.applyAction(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(7L, Pack.HARD)),
            Place(0),
        )
        assertEquals(first, second)
        val moveA = ChainBurstEngine.computerAction(first, Pack.HARD)
        val moveB = ChainBurstEngine.computerAction(second, Pack.HARD)
        assertNotNull(moveA)
        assertEquals(moveA, moveB)
        assertTrue(moveA != null && ChainBurstEngine.legalActions(first).contains(moveA))
    }

    @Test
    fun stateCodecRoundTripsPositionsExactly() {
        val states: List<ChainBurstState> = listOf(
            ChainBurstEngine.initialState(ChainBurstEngine.newMatch(99L, Pack.EXPERT)),
            chainFixture(),
            position(owners = mapOf(20 to COMPUTER), orbs = mapOf(20 to 1), moveCount = 2),
        )
        for (state in states) {
            val bytes = ChainBurstEngine.encodeState(state)
            assertTrue(bytes.contentEquals(ChainBurstEngine.encodeState(state)))
            val decoded = ChainBurstEngine.decodeState(bytes)
            assertEquals(state, decoded)
            assertEquals(state.match, ChainBurstEngine.matchOf(decoded))
        }
    }

    @Test
    fun decodeRejectsMalformedBytes() {
        assertThrows(Exception::class.java) {
            ChainBurstEngine.decodeState(byteArrayOf(0, 1, 2))
        }
    }

    private companion object {
        const val HUMAN = ChainBurstRules.HUMAN_PLAYER_ID
        const val COMPUTER = ChainBurstRules.COMPUTER_PLAYER_ID
    }

    /** Builds a 36-cell position from sparse owner and orb maps; empty cells use owner 0 and 0 orbs. */
    private fun position(
        owners: Map<Int, Int> = emptyMap(),
        orbs: Map<Int, Int> = emptyMap(),
        turnPlayerId: Int = HUMAN,
        moveCount: Int = 0,
    ): ChainBurstState = ChainBurstState(
        match = ChainBurstEngine.newMatch(1L, Pack.MEDIUM),
        owners = List(36) { cell -> owners[cell] ?: 0 },
        orbs = List(36) { cell -> orbs[cell] ?: 0 },
        turnPlayerId = turnPlayerId,
        moveCount = moveCount,
    )

    /** Human owns 0 (1 orb), 1 (2 orbs) and 6 (2 orbs); the human to move. Placing on 0 starts a chain. */
    private fun chainFixture(): ChainBurstState = position(
        owners = mapOf(0 to HUMAN, 1 to HUMAN, 6 to HUMAN),
        orbs = mapOf(0 to 1, 1 to 2, 6 to 2),
    )
}
