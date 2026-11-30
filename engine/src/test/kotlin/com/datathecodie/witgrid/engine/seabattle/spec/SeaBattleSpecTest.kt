package com.datathecodie.witgrid.engine.seabattle.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAi
import com.datathecodie.witgrid.engine.seabattle.SeaBattleEngine
import com.datathecodie.witgrid.engine.seabattle.SeaBattleMatch
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState
import com.datathecodie.witgrid.engine.seabattle.ShipOrientation
import com.datathecodie.witgrid.engine.seabattle.ShipPlacement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Independent spec tests for Sea Battle (plan 17.4, Wave 2 against the computer).
 *
 * The plan fixes: hidden fleets, a 10x10 board, a seeded computer fleet, a hit-and-hunt AI
 * with probability counts, and the F2 match contract (illegal actions throw
 * IllegalArgumentException; a loss needs a human decision first).
 *
 * The plan does not fix the fleet list, the touching rule or the turn order after a hit.
 * Fleet sizes 5, 4, 3, 3, 2 below are the classic set chosen by the test author, not plan text.
 * Cell numbering: cell = row * 10 + column, row 0 at the top, column 0 at the left.
 */
class SeaBattleSpecTest {
    private companion object {
        const val CELLS = 100
        const val MAX_COMPUTER_TURNS = 500
    }

    // Five horizontal ships on rows 0, 2, 4, 6 and 8. Rows 1, 3, 5 and 7 stay empty, so no two
    // ships touch under any adjacency rule.
    private val validFleet = listOf(
        ShipPlacement(5, 0, ShipOrientation.HORIZONTAL),
        ShipPlacement(4, 20, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 40, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 60, ShipOrientation.HORIZONTAL),
        ShipPlacement(2, 80, ShipOrientation.HORIZONTAL),
    )

    private val validFleetCells = setOf(
        0, 1, 2, 3, 4,
        20, 21, 22, 23,
        40, 41, 42,
        60, 61, 62,
        80, 81,
    )

    // Same fleet, with the 5-ship turned vertical in column 9 (cells 9, 19, 29, 39, 49).
    private val verticalFleet = listOf(
        ShipPlacement(5, 9, ShipOrientation.VERTICAL),
        ShipPlacement(4, 20, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 40, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 60, ShipOrientation.HORIZONTAL),
        ShipPlacement(2, 80, ShipOrientation.HORIZONTAL),
    )

    private val verticalFleetCells = setOf(
        9, 19, 29, 39, 49,
        20, 21, 22, 23,
        40, 41, 42,
        60, 61, 62,
        80, 81,
    )

    // Bottom-right corner: the 2-ship runs down column 9 and ends at cell 99, the last board cell.
    private val cornerFleet = listOf(
        ShipPlacement(5, 0, ShipOrientation.HORIZONTAL),
        ShipPlacement(4, 20, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 40, ShipOrientation.HORIZONTAL),
        ShipPlacement(3, 60, ShipOrientation.HORIZONTAL),
        ShipPlacement(2, 89, ShipOrientation.VERTICAL),
    )

    private val cornerFleetCells = setOf(
        0, 1, 2, 3, 4,
        20, 21, 22, 23,
        40, 41, 42,
        60, 61, 62,
        89, 99,
    )

    private fun newInitialState(seed: Long, strength: Pack = Pack.EXPERT): SeaBattleState =
        SeaBattleEngine.initialState(SeaBattleEngine.newMatch(seed, strength))

    private fun settleComputerTurns(start: SeaBattleState): SeaBattleState {
        var state = start
        var turns = 0
        while (SeaBattleEngine.sideToMove(state)?.isHuman == false) {
            check(turns++ < MAX_COMPUTER_TURNS) { "Computer turns did not end" }
            val move = checkNotNull(SeaBattleEngine.computerAction(state, Pack.EXPERT))
            state = SeaBattleEngine.applyAction(state, move)
        }
        return state
    }

    private fun placedState(seed: Long = 7L, strength: Pack = Pack.EXPERT): SeaBattleState {
        val placed = SeaBattleEngine.applyAction(
            newInitialState(seed, strength),
            SeaBattleAction.PlaceFleet(validFleet),
        )
        return settleComputerTurns(placed)
    }

    private fun fireAndSettle(state: SeaBattleState, cell: Int): SeaBattleState =
        settleComputerTurns(SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(cell)))

    private fun firableCells(state: SeaBattleState): Set<Int> =
        SeaBattleEngine.legalActions(state)
            .filterIsInstance<SeaBattleAction.Fire>()
            .mapTo(mutableSetOf()) { it.cell }

    // ---- Fleet placement: valid case -------------------------------------------------------

    @Test
    fun validFleetIsAcceptedAndRecordedAsTheHumanFleet() {
        val initial = newInitialState(1L)

        val placed = SeaBattleEngine.applyAction(initial, SeaBattleAction.PlaceFleet(validFleet))

        assertEquals(validFleetCells, placed.humanFleet)
    }

    @Test
    fun horizontalAndVerticalShipsAreBothAcceptedAndPlacedOnTheRightCells() {
        val placed = SeaBattleEngine.applyAction(
            newInitialState(1L),
            SeaBattleAction.PlaceFleet(verticalFleet),
        )

        assertEquals(verticalFleetCells, placed.humanFleet)
    }

    @Test
    fun fleetOnTheBottomRightCornerIsAcceptedAndCellNinetyNineIsUsed() {
        val placed = SeaBattleEngine.applyAction(
            newInitialState(1L),
            SeaBattleAction.PlaceFleet(cornerFleet),
        )

        assertEquals(cornerFleetCells, placed.humanFleet)
        assertTrue(99 in checkNotNull(placed.humanFleet))
    }

    // ---- Fleet placement: rejected cases ---------------------------------------------------

    @Test
    fun overlappingShipsAreRejected() {
        // The 2-ship is moved to start at cell 40, which the 3-ship at 40 already covers.
        val overlapping = validFleet.dropLast(1) + ShipPlacement(2, 40, ShipOrientation.VERTICAL)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(newInitialState(1L), SeaBattleAction.PlaceFleet(overlapping))
        }
    }

    @Test
    fun horizontalShipRunningOffTheRightEdgeIsRejected() {
        // Starting at column 8 with length 5 needs columns 8 to 12. Columns 10 to 12 do not exist.
        val offBoard = validFleet.drop(1) + ShipPlacement(5, 8, ShipOrientation.HORIZONTAL)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(newInitialState(1L), SeaBattleAction.PlaceFleet(offBoard))
        }
    }

    @Test
    fun verticalShipRunningOffTheBottomEdgeIsRejected() {
        // Cell 90 is row 9. A length-2 vertical ship needs row 10, which does not exist.
        val offBoard = validFleet.dropLast(1) + ShipPlacement(2, 90, ShipOrientation.VERTICAL)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(newInitialState(1L), SeaBattleAction.PlaceFleet(offBoard))
        }
    }

    @Test
    fun fleetWithOneShipMissingIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(
                newInitialState(1L),
                SeaBattleAction.PlaceFleet(validFleet.dropLast(1)),
            )
        }
    }

    @Test
    fun fleetWithAnExtraShipIsRejected() {
        val tooMany = validFleet + ShipPlacement(2, 90, ShipOrientation.HORIZONTAL)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(newInitialState(1L), SeaBattleAction.PlaceFleet(tooMany))
        }
    }

    @Test
    fun fleetWithAWrongShipLengthIsRejected() {
        // The 5-ship is replaced by a 4-ship, so the fleet is 4, 4, 3, 3, 2 instead of 5, 4, 3, 3, 2.
        val wrongLength = listOf(ShipPlacement(4, 0, ShipOrientation.HORIZONTAL)) + validFleet.drop(1)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(newInitialState(1L), SeaBattleAction.PlaceFleet(wrongLength))
        }
    }

    // ---- Hidden computer fleet and seeding -------------------------------------------------

    @Test
    fun computerFleetIsTheSameForTheSameSeed() {
        val first = newInitialState(42L, Pack.MEDIUM)
        val second = newInitialState(42L, Pack.MEDIUM)

        assertEquals(first.computerFleet, second.computerFleet)
    }

    @Test
    fun computerFleetIsOnTheBoardAndHasSeventeenCells() {
        // 17 is the sum of the classic fleet 5, 4, 3, 3, 2 (see the note at the top of this file).
        val fleet = newInitialState(42L).computerFleet

        assertEquals(17, fleet.size)
        assertTrue(fleet.all { it in 0 until CELLS })
    }

    @Test
    fun computerFleetIsNotRevealedInTheShotHistoryBeforeAnyShotIsFired() {
        // The plan says fleets are hidden. The state exposes computerFleet as a property, and no
        // separate human-view helper exists, so this asserts only the shot history.
        val state = placedState()

        assertTrue(state.humanShots.isEmpty())
        assertTrue(state.humanHits.isEmpty())
        assertTrue(state.humanHits.none { it in state.computerFleet })
    }

    // ---- Firing: legality, hits and misses -------------------------------------------------

    @Test
    fun humanMayFireAtEveryCellOfAnUntouchedBoard() {
        val state = placedState()

        assertEquals((0 until CELLS).toSet(), firableCells(state))
    }

    @Test
    fun firingAtAnAlreadyFiredCellIsNotLegalAndThrows() {
        val state = placedState()
        val after = fireAndSettle(state, 0)

        assertTrue(SeaBattleEngine.sideToMove(after)?.isHuman == true)
        assertFalse(0 in firableCells(after))
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(after, SeaBattleAction.Fire(0))
        }
    }

    @Test
    fun hitIsRecordedAsHitAndAlsoAsShot() {
        val state = placedState()
        val hitCell = state.computerFleet.sorted().first()

        val after = SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(hitCell))

        assertTrue(hitCell in after.humanShots)
        assertTrue(hitCell in after.humanHits)
    }

    @Test
    fun missIsRecordedAsShotButNotAsHit() {
        val state = placedState()
        val missCell = (0 until CELLS).first { it !in state.computerFleet }

        val after = SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(missCell))

        assertTrue(missCell in after.humanShots)
        assertFalse(missCell in after.humanHits)
    }

    @Test
    fun firingAtEdgeCellsZeroNineNinetyAndNinetyNineIsLegal() {
        val state = placedState()
        val edges = setOf(0, 9, 90, 99)

        assertTrue(edges.all { it in firableCells(state) })
        edges.forEach { cell ->
            val after = SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(cell))
            assertTrue(cell in after.humanShots)
        }
    }

    @Test
    fun firingOffTheBoardThrowsAtMinusOneAndOneHundred() {
        val state = placedState()

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(-1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(state, SeaBattleAction.Fire(CELLS))
        }
    }

    @Test
    fun firingBeforeTheFleetIsPlacedThrows() {
        val initial = newInitialState(7L)

        assertThrows(IllegalArgumentException::class.java) {
            SeaBattleEngine.applyAction(initial, SeaBattleAction.Fire(0))
        }
    }

    // ---- Winning, sinking and outcome ------------------------------------------------------

    @Test
    fun hittingEveryComputerShipCellEndsTheMatchAsAWinForTheHuman() {
        // Plan: all ships sunk ends the match. Sinking one ship is not visible in the public
        // state, so this checks the whole fleet. The computer fires between human shots and
        // must not sink the human fleet first, which is a fixed result for this seed.
        var state = placedState(seed = 11L, strength = Pack.EASY)
        for (cell in state.computerFleet.sorted()) {
            if (SeaBattleEngine.outcome(state) != MatchOutcome.ONGOING) break
            state = fireAndSettle(state, cell)
        }

        assertEquals(MatchOutcome.WIN, SeaBattleEngine.outcome(state))
        assertNull(SeaBattleEngine.sideToMove(state))
        assertTrue(SeaBattleEngine.legalActions(state).isEmpty())
    }

    @Test
    fun freshMatchIsOngoingAndTheHumanIsOnTheMoveAfterPlacement() {
        val state = placedState()

        assertEquals(MatchOutcome.ONGOING, SeaBattleEngine.outcome(state))
        assertTrue(SeaBattleEngine.sideToMove(state)?.isHuman == true)
    }

    @Test
    fun outcomeIsWinWhenTheHumanHasHitEveryComputerCell() {
        // Built directly: the human has hit all 17 computer cells.
        val won = SeaBattleState(
            match = SeaBattleMatch(3L, Pack.EASY),
            computerFleet = validFleetCells,
            humanFleet = verticalFleetCells,
            humanShots = validFleetCells,
            humanHits = validFleetCells,
            humanToMove = true,
        )

        assertEquals(MatchOutcome.WIN, SeaBattleEngine.outcome(won))
    }

    @Test
    fun outcomeIsLossWhenTheComputerHasHitEveryHumanCellAfterAHumanShot() {
        // Built directly: one human shot missed, and the computer has hit all 17 human cells.
        val lost = SeaBattleState(
            match = SeaBattleMatch(3L, Pack.EASY),
            computerFleet = validFleetCells,
            humanFleet = validFleetCells,
            humanShots = setOf(5),
            humanHits = emptySet(),
            computerShots = validFleetCells,
            computerHits = validFleetCells,
            humanToMove = true,
        )

        assertEquals(MatchOutcome.LOSS, SeaBattleEngine.outcome(lost))
    }

    @Test
    fun lossCannotHappenBeforeAnyHumanDecision() {
        // Plan 17.1 and F2: a loss needs a human decision first, so Continue can rewind it.
        val notYetLost = SeaBattleState(
            match = SeaBattleMatch(3L, Pack.EASY),
            computerFleet = validFleetCells,
            humanFleet = validFleetCells,
            humanShots = emptySet(),
            humanHits = emptySet(),
            computerShots = validFleetCells,
            computerHits = validFleetCells,
            humanToMove = true,
        )

        assertEquals(MatchOutcome.ONGOING, SeaBattleEngine.outcome(notYetLost))
    }

    // ---- Computer AI: hunt and target ------------------------------------------------------

    @Test
    fun afterAHitTheExpertAiFiresNextToTheHit() {
        // Cell 44 is row 4, column 4. Its orthogonal neighbours are 34, 54, 43 and 45.
        val shot = checkNotNull(
            SeaBattleAi.chooseShot(
                shots = setOf(44),
                hits = setOf(44),
                strength = Pack.EXPERT,
                seed = 9L,
            ),
        )

        assertTrue(shot in setOf(34, 54, 43, 45))
    }

    @Test
    fun afterAHitInACornerTheExpertAiFiresAtAOneOrTen() {
        // Cell 0 is the top-left corner. Its only neighbours are 1 (right) and 10 (below).
        val shot = checkNotNull(
            SeaBattleAi.chooseShot(
                shots = setOf(0),
                hits = setOf(0),
                strength = Pack.EXPERT,
                seed = 9L,
            ),
        )

        assertTrue(shot in setOf(1, 10))
    }

    @Test
    fun whenOnlyOneNeighbourOfTheHitIsUnfiredTheExpertAiFiresThere() {
        // Neighbours of 44 are 34, 54, 43 and 45. Three are already fired and 44 is the hit.
        // Only 45 is left next to the hit, so the target rule has one answer.
        val shot = SeaBattleAi.chooseShot(
            shots = setOf(44, 34, 54, 43),
            hits = setOf(44),
            strength = Pack.EXPERT,
            seed = 9L,
        )

        assertEquals(45, shot)
    }

    @Test
    fun aiNeverFiresAtAnAlreadyFiredCell() {
        val shots = setOf(44, 45, 34)
        val shot = checkNotNull(
            SeaBattleAi.chooseShot(
                shots = shots,
                hits = setOf(44, 45),
                strength = Pack.EXPERT,
                seed = 13L,
            ),
        )

        assertFalse(shot in shots)
        assertTrue(shot in 0 until CELLS)
    }

    @Test
    fun sameSeedAndSameShotHistoryGiveTheSameAiShot() {
        val first = SeaBattleAi.chooseShot(setOf(44), setOf(44), Pack.EXPERT, 21L)
        val second = SeaBattleAi.chooseShot(setOf(44), setOf(44), Pack.EXPERT, 21L)

        assertEquals(first, second)
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerAction() {
        val firstState = placedState(seed = 21L)
        val secondState = placedState(seed = 21L)

        val firstMove = checkNotNull(SeaBattleEngine.computerAction(firstState, Pack.EXPERT))
        val secondMove = checkNotNull(SeaBattleEngine.computerAction(secondState, Pack.EXPERT))

        assertEquals(firstMove, secondMove)
        assertTrue(firstMove in SeaBattleEngine.legalActions(firstState))
    }

    @Test
    fun hintAtExpertIsAlwaysALegalActionOnTheHumanTurn() {
        val state = placedState(seed = 33L)

        val hint = checkNotNull(SeaBattleEngine.hintAction(state))

        assertTrue(hint in SeaBattleEngine.legalActions(state))
    }

    // ---- Codec -----------------------------------------------------------------------------

    @Test
    fun encodedInitialStateDecodesToAnEqualState() {
        val state = newInitialState(55L)

        val decoded = SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(state))

        assertEquals(state, decoded)
    }

    @Test
    fun midGameStateSurvivesAnEncodeDecodeRoundTrip() {
        var state = placedState(seed = 61L)
        state = fireAndSettle(state, 0)
        state = fireAndSettle(state, 99)

        val decoded = SeaBattleEngine.decodeState(SeaBattleEngine.encodeState(state))

        assertEquals(state, decoded)
        assertEquals(state.match, SeaBattleEngine.matchOf(decoded))
    }

    @Test
    fun malformedBytesAreRejectedByTheCodec() {
        assertThrows(Exception::class.java) {
            SeaBattleEngine.decodeState(byteArrayOf(1, 2, 3))
        }
    }
}
