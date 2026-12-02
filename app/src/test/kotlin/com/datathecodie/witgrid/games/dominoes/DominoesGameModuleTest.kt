package com.datathecodie.witgrid.games.dominoes

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoPlacement
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesMatch
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesGameModuleTest {
    @Test
    fun dominoTileFaceProvidesCountablePipsAtLeastFortyEightDpTall() {
        assertTrue(TILE_HEIGHT >= 48)
        assertTrue(PIP_RADIUS_Y > 0.075f)
    }

    @Test
    fun exposesBoardMatchResourcesAndCoachesOnlyTheFirstEasyMatch() {
        val module = DominoesGameModule

        assertEquals("dominoes", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_dominoes, module.nameResourceId)
        assertEquals(R.string.play_rules_dominoes, module.rulesResourceId)
        assertEquals(R.string.intro_coach_dominoes, module.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_dominoes, module.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.EASY, 2L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.MEDIUM, 1L).introCoachLineResourceId)
    }

    @Test
    fun legalActionsPlaySeededFixtureToAnOutcome() {
        var state: DominoesState = DominoesEngine.initialState(DominoesEngine.newMatch(FIXTURE_SEED, Pack.EASY))
        var decisions = 0

        while (DominoesEngine.outcome(state) == MatchOutcome.ONGOING && decisions < MAX_DECISIONS) {
            val action = DominoesEngine.legalActions(state).first()
            state = DominoesEngine.applyAction(state, action)
            decisions += 1
        }

        assertTrue(decisions > 0)
        assertTrue(decisions < MAX_DECISIONS, "Fixture should reach a result")
        assertTrue(DominoesEngine.outcome(state) != MatchOutcome.ONGOING)
    }

    @Test
    fun boardInputSelectsLegalEndsAndCountsTheHiddenTiles() {
        val state = DominoesState(
            match = DominoesMatch(1L, Pack.EASY),
            hands = listOf(listOf(DominoTile(2, 5), DominoTile(4, 4)), listOf(DominoTile(1, 6))),
            chain = listOf(DominoPlacement(DominoTile(1, 2), 1, 2)),
            boneyard = listOf(DominoTile(0, 0), DominoTile(3, 3)),
            turn = 0,
        )

        assertTrue(DominoesBoardInput.humanCanAct(state, enabled = true))
        assertEquals(listOf(DominoTile(2, 5)), DominoesBoardInput.placements(state).map { it.tile }.distinct())
        assertTrue(DominoesBoardInput.placementsFor(state, DominoTile(4, 4)).isEmpty())
        assertEquals(
            listOf(DominoEnd.RIGHT),
            DominoesBoardInput.placementsFor(state, DominoTile(2, 5)).map { it.end },
        )
        assertFalse(DominoesBoardInput.canDraw(state))
        assertEquals(1, DominoesBoardInput.opponentTileCount(state))
        assertEquals(2, DominoesBoardInput.boneyardCount(state))
        assertEquals(R.string.dominoes_end_left, dominoEndLabel(DominoEnd.LEFT))
        assertEquals(R.string.dominoes_end_right, dominoEndLabel(DominoEnd.RIGHT))
        val place = describeDominoHint(DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))
        assertEquals(DominoesHint.Place(2, 5, DominoEnd.RIGHT), place)
        assertEquals(R.string.dominoes_place_tile, place.template)
        assertEquals(R.string.dominoes_hint_draw, describeDominoHint(DominoesAction.Draw).template)

        val computerTurn = state.copy(turn = 1)
        assertFalse(DominoesBoardInput.humanCanAct(computerTurn, enabled = true))
        assertTrue(DominoesBoardInput.placements(computerTurn).isEmpty())
        assertFalse(DominoesBoardInput.canDraw(computerTurn))

        val mustPass = state.copy(
            hands = listOf(listOf(DominoTile(4, 4)), listOf(DominoTile(1, 6))),
            boneyard = emptyList(),
        )
        assertFalse(DominoesBoardInput.humanCanAct(mustPass, enabled = true))
        assertTrue(DominoesBoardInput.placements(mustPass).isEmpty())

        val mustDraw = state.copy(
            hands = listOf(listOf(DominoTile(4, 4)), listOf(DominoTile(5, 5))),
            boneyard = listOf(DominoTile(3, 3)),
        )
        assertTrue(DominoesBoardInput.canDraw(mustDraw))
        assertTrue(DominoesBoardInput.placements(mustDraw).isEmpty())
    }

    private companion object {
        const val FIXTURE_SEED = 1L
        const val MAX_DECISIONS = 80
    }
}
