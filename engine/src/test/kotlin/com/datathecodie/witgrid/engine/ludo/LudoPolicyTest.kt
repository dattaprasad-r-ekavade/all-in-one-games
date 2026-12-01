package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LudoPolicyTest {
    @Test
    fun capturedProgressesListsEveryTokenOnAnUnsafeSquareAndSkipsASafeOne() {
        val capture = state(
            listOf(
                listOf(0, -1, -1, -1),
                listOf(41, -1, -1, -1),
                listOf(28, -1, -1, -1),
                yard,
            ),
            roll = 2,
        )

        assertEquals(listOf(41, 28), LudoPolicy.capturedProgresses(capture.tokenProgress, player = 0, destination = 2))
        val captured = LudoEngine.applyAction(capture, LudoAction.MoveToken(0))
        assertEquals(-1, captured.tokenProgress[1][0])
        assertEquals(-1, captured.tokenProgress[2][0])

        val safeLanding = state(
            listOf(
                listOf(12, -1, -1, -1),
                listOf(0, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 1,
        )
        assertEquals(emptyList<Int>(), LudoPolicy.capturedProgresses(safeLanding.tokenProgress, 0, 13))
        assertEquals(0, LudoEngine.applyAction(safeLanding, LudoAction.MoveToken(0)).tokenProgress[1][0])
    }

    @Test
    fun arrivalThreatsCountsOnlyARollThatStaysOnTheSharedTrack() {
        // Seat 1 at progress 50 can step one square onto seat 0's progress 12, then its next
        // steps turn into its own home column and cannot reach progress 14.
        val turnsHome = state(
            listOf(
                listOf(10, -1, -1, -1),
                listOf(50, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 1,
        )
        assertEquals(1, LudoPolicy.arrivalThreats(turnsHome.tokenProgress, player = 0, tokenProgress = 12))
        assertEquals(0, LudoPolicy.arrivalThreats(turnsHome.tokenProgress, player = 0, tokenProgress = 14))

        // The start square is safe, so a token one step behind it is not a capture.
        val safeStart = state(
            listOf(
                listOf(10, -1, -1, -1),
                listOf(38, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 1,
        )
        assertEquals(0, LudoPolicy.arrivalThreats(safeStart.tokenProgress, player = 0, tokenProgress = 0))
        assertEquals(1, LudoPolicy.arrivalThreats(safeStart.tokenProgress, player = 0, tokenProgress = 1))
    }

    @Test
    fun scoreRatesAnAdvancedCaptureAboveAQuietStep() {
        val state = advancedCapture()
        for (strength in listOf(Pack.EASY, Pack.MEDIUM, Pack.HARD, Pack.EXPERT)) {
            val capture = LudoPolicy.score(state, LudoAction.MoveToken(0), strength)
            val quiet = LudoPolicy.score(state, LudoAction.MoveToken(1), strength)
            assertTrue(capture > quiet) { strength.name }
            assertEquals(LudoAction.MoveToken(0), choose(state, strength))
        }
    }

    @Test
    fun everyStrengthFinishesInsteadOfMovingTheOtherToken() {
        val state = state(
            listOf(
                listOf(56, 57, 57, 10),
                yard,
                yard,
                yard,
            ),
            roll = 1,
        )
        assertEquals(
            listOf(LudoAction.MoveToken(0), LudoAction.MoveToken(3)),
            LudoEngine.legalActions(state),
        )
        for (strength in Pack.entries) {
            assertEquals(LudoAction.MoveToken(0), choose(state, strength)) { strength.name }
        }
    }

    @Test
    fun mediumRacesTheLeaderWhileHardAndExpertKeepTheSafeSquare() {
        // Roll 3: token 0 goes 20 to 23, token 1 goes 10 to 13. 13 is a safe square.
        val state = state(
            listOf(
                listOf(20, 10, -1, -1),
                yard,
                yard,
                yard,
            ),
            roll = 3,
        )
        assertEquals(LudoAction.MoveToken(0), choose(state, Pack.MEDIUM))
        assertEquals(LudoAction.MoveToken(1), choose(state, Pack.HARD))
        assertEquals(LudoAction.MoveToken(1), choose(state, Pack.EXPERT))
    }

    @Test
    fun expertWillNotStepTheLeaderOntoASquareOneOpponentCanReach() {
        // Token 0 sits at 36 and a 6 would land on 42. Seat 1 at 25 can reach 42 and cannot
        // reach 36 or the other token's landing at 15. The other two tokens are already home.
        val state = state(
            listOf(
                listOf(36, 9, 57, 57),
                listOf(25, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 6,
        )
        assertEquals(
            listOf(LudoAction.MoveToken(0), LudoAction.MoveToken(1)),
            LudoEngine.legalActions(state),
        )
        assertEquals(1, LudoPolicy.arrivalThreats(state.tokenProgress, 0, 42))
        assertEquals(0, LudoPolicy.arrivalThreats(state.tokenProgress, 0, 36))
        assertEquals(0, LudoPolicy.arrivalThreats(state.tokenProgress, 0, 15))
        assertEquals(LudoAction.MoveToken(0), choose(state, Pack.MEDIUM))
        assertEquals(LudoAction.MoveToken(0), choose(state, Pack.HARD))
        assertEquals(LudoAction.MoveToken(1), choose(state, Pack.EXPERT))
    }

    @Test
    fun easyBringsATokenOutWhileMediumAdvances() {
        val state = state(
            listOf(
                listOf(24, -1, -1, -1),
                yard,
                yard,
                yard,
            ),
            roll = 6,
        )
        assertEquals(LudoAction.MoveToken(1), choose(state, Pack.EASY))
        assertEquals(LudoAction.MoveToken(0), choose(state, Pack.MEDIUM))
    }

    @Test
    fun easyStillCapturesATokenNearHomeAndPassesUpASmallOneToLeaveTheYard() {
        val nearHome = state(
            listOf(
                listOf(43, -1, -1, -1),
                listOf(36, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 6,
        )
        assertEquals(listOf(36), LudoPolicy.capturedProgresses(nearHome.tokenProgress, 0, 49))
        assertEquals(LudoAction.MoveToken(0), choose(nearHome, Pack.EASY))

        // Landing on 22 captures seat 1 at progress 9. That is a real capture, and a weak
        // seat still prefers to bring its own token out.
        val small = state(
            listOf(
                listOf(16, -1, -1, -1),
                listOf(9, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 6,
        )
        assertEquals(listOf(9), LudoPolicy.capturedProgresses(small.tokenProgress, 0, 22))
        assertEquals(LudoAction.MoveToken(1), choose(small, Pack.EASY))
        assertEquals(LudoAction.MoveToken(0), choose(small, Pack.MEDIUM))
    }

    @Test
    fun aDifferentMatchSeedDoesNotChangeTheMove() {
        val state = state(
            listOf(
                listOf(36, 9, 57, 57),
                listOf(25, -1, -1, -1),
                yard,
                yard,
            ),
            roll = 6,
            seed = 1L,
        )
        val otherSeed = state.copy(match = state.match.copy(seed = 9_001L))
        for (strength in Pack.entries) {
            assertEquals(choose(state, strength), choose(otherSeed, strength)) { strength.name }
        }
    }

    private fun advancedCapture(): LudoState = state(
        listOf(
            listOf(0, 10, -1, -1),
            listOf(41, -1, -1, -1),
            yard,
            yard,
        ),
        roll = 2,
    )

    private fun choose(state: LudoState, strength: Pack): LudoAction =
        checkNotNull(LudoAi.chooseAction(state, strength))

    private fun state(
        progress: List<List<Int>>,
        roll: Int,
        seed: Long = 1L,
    ): LudoState = LudoState(
        match = LudoMatch(seed = seed, strength = Pack.HARD),
        tokenProgress = progress,
        currentPlayer = 0,
        diceRollCount = 4,
        pendingRoll = roll,
        winner = null,
    )

    private val yard = listOf(-1, -1, -1, -1)
}
