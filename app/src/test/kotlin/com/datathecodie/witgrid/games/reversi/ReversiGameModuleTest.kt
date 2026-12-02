package com.datathecodie.witgrid.games.reversi

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.screens.play.playBoardAnchorsToHeader
import com.datathecodie.witgrid.ui.theme.ColorMath
import com.datathecodie.witgrid.ui.theme.Colourway
import com.datathecodie.witgrid.ui.theme.witgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReversiGameModuleTest {
    @Test
    fun exposesBoardCategoryAndMatchResources() {
        val module = ReversiGameModule

        assertSame(ReversiEngine, module.engine)
        assertEquals("reversi", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_reversi, module.nameResourceId)
        assertEquals(R.string.play_rules_reversi, module.rulesResourceId)
        assertEquals(R.string.intro_coach_reversi, module.introCoachLineResourceId)

        val opening = module.levelRef(Pack.EASY, 1L)
        assertEquals(R.string.intro_coach_reversi, opening.introCoachLineResourceId)
        assertNull(module.nextLevelRef(opening).introCoachLineResourceId)
        for (pack in Pack.entries - Pack.EASY) {
            assertNull(module.levelRef(pack, 1L).introCoachLineResourceId)
        }
    }

    @Test
    fun openingFixtureCanBePlayedToItsTerminalResult() {
        var state = ReversiEngine.initialState(ReversiEngine.newMatch(seed = 7L, strength = Pack.EASY))
        var turns = 0
        while (ReversiEngine.outcome(state) == MatchOutcome.ONGOING && turns < 200) {
            val actions = ReversiEngine.legalActions(state)
            assertTrue(actions.isNotEmpty())
            val action = actions.firstOrNull { it is ReversiAction.Place } ?: ReversiAction.Pass
            state = ReversiEngine.applyAction(state, action)
            turns += 1
        }

        assertTrue(turns < 200)
        assertNotEquals(MatchOutcome.ONGOING, ReversiEngine.outcome(state))
    }

    @Test
    fun forcedPassAndSquareContentsProvideTheBoardAccessibilityState() {
        val board = MutableList(64) { ReversiDisc.EMPTY }
        board[0] = ReversiDisc.WHITE
        board[1] = ReversiDisc.BLACK
        val state = ReversiState(
            match = ReversiEngine.newMatch(seed = 9L, strength = Pack.MEDIUM),
            board = board,
            currentPlayerId = 0,
        )

        assertTrue(isReversiForcedPass(state))
        assertTrue(shouldShowReversiPass(state))
        assertFalse(shouldShowReversiPass(state.copy(currentPlayerId = 1)))
        assertTrue(isReversiPassHinted(forcedPass = true, suggestedAction = ReversiAction.Pass))
        assertFalse(isReversiPassHinted(forcedPass = false, suggestedAction = ReversiAction.Pass))
        assertEquals(ReversiSquareContent.WHITE, reversiSquareContent(ReversiDisc.WHITE, legal = false))
        assertEquals(ReversiSquareContent.BLACK, reversiSquareContent(ReversiDisc.BLACK, legal = false))
        assertEquals(ReversiSquareContent.LEGAL_MOVE, reversiSquareContent(ReversiDisc.EMPTY, legal = true))
        assertEquals(ReversiSquareContent.EMPTY, reversiSquareContent(ReversiDisc.EMPTY, legal = false))
    }

    @Test
    fun openingShowsDiscCountsAndDiscFillsKeepTheirRulesAcrossThemes() {
        val state = ReversiEngine.initialState(
            ReversiEngine.newMatch(seed = 12L, strength = Pack.EASY),
        )

        assertEquals(ReversiDiscCounts(you = 2, computer = 2), reversiDiscCounts(state))
        assertEquals(Color(0xFF161616), reversiDiscColor(ReversiDisc.BLACK))
        assertEquals(Color(0xFFFFFEF8), reversiDiscColor(ReversiDisc.WHITE))
        assertEquals(Color.Transparent, reversiDiscColor(ReversiDisc.EMPTY))
        assertEquals(2 to 2, ReversiGameModule.scores(state))
    }

    @Test
    fun portraitLayoutAnchorsOnlyTheCrownsBoardToItsHeader() {
        assertTrue(playBoardAnchorsToHeader("crowns"))
        assertFalse(playBoardAnchorsToHeader("reversi"))
    }

    @Test
    fun hintedPassButtonContrastsWithItsFillAndDiffersFromUnhintedStateAcrossAllThemes() {
        for (colourway in Colourway.entries) {
            for (darkTheme in listOf(false, true)) {
                val colors = witgridColors(colourway, darkTheme)
                val unhinted = reversiPassVisualColors(colors, passHinted = false)
                val hinted = reversiPassVisualColors(colors, passHinted = true)

                assertNull(unhinted.borderColor)
                val borderColor = requireNotNull(hinted.borderColor)
                assertNotEquals(hinted.containerColor, unhinted.containerColor)
                assertNotEquals(borderColor, hinted.containerColor)

                val borderRgb = borderColor.toArgb() and 0xFFFFFF
                val hintedFillRgb = hinted.containerColor.toArgb() and 0xFFFFFF
                val hintedTextRgb = hinted.contentColor.toArgb() and 0xFFFFFF
                val unhintedFillRgb = unhinted.containerColor.toArgb() and 0xFFFFFF
                val unhintedTextRgb = unhinted.contentColor.toArgb() and 0xFFFFFF
                val boardCardRgb = colors.card.toArgb() and 0xFFFFFF

                assertTrue(
                    ColorMath.contrastRatio(borderRgb, hintedFillRgb) >= 4.5,
                    "hint border vs fill contrast too low for ${colourway.id} dark=$darkTheme",
                )
                assertTrue(
                    ColorMath.contrastRatio(borderRgb, boardCardRgb) >= 4.5,
                    "hint border vs board contrast too low for ${colourway.id} dark=$darkTheme",
                )
                assertTrue(
                    ColorMath.contrastRatio(hintedTextRgb, hintedFillRgb) >= 4.5,
                    "hint text vs fill contrast too low for ${colourway.id} dark=$darkTheme",
                )
                assertTrue(
                    ColorMath.contrastRatio(unhintedTextRgb, unhintedFillRgb) >= 4.5,
                    "unhinted text vs fill contrast too low for ${colourway.id} dark=$darkTheme",
                )
            }
        }
    }
}
