package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.board.playDigitColumns
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlayScreenLayoutTest {

    @Test
    fun isLandscapeLayoutIdentifiesOrientation() {
        assertTrue(isLandscapeLayout(840.dp, 360.dp))
        assertTrue(isLandscapeLayout(1024.dp, 600.dp))
        assertFalse(isLandscapeLayout(360.dp, 780.dp))
        assertFalse(isLandscapeLayout(432.dp, 936.dp))
        assertFalse(isLandscapeLayout(600.dp, 600.dp))
        assertFalse(isLandscapeLayout(400.dp, 390.dp))
        assertTrue(isLandscapeLayout(1024.dp, 768.dp))
    }

    @Test
    fun isPlayHeaderCompactDistinguishesPhonePortraitFromLandscape() {
        assertTrue(isPlayHeaderCompact(360.dp, 1.0f))
        assertTrue(isPlayHeaderCompact(432.dp, 1.0f))
        assertFalse(isPlayHeaderCompact(480.dp, 1.0f))
        assertTrue(isPlayHeaderCompact(480.dp, 1.3f))
        assertFalse(isPlayHeaderCompact(840.dp, 1.3f))
        assertFalse(isPlayHeaderCompact(1024.dp, 1.0f))
    }

    @Test
    fun toolbarHeightKeepsCornerLabelsOnlyAtReadableScales() {
        assertEquals(64.dp, playToolbarHeight(1.0f))
        assertEquals(64.dp, playToolbarHeight(1.15f))
        assertEquals(64.dp, playToolbarHeight(1.3f))
        assertEquals(48.dp, playToolbarHeight(1.5f))
        assertEquals(48.dp, playToolbarHeight(2.0f))
    }

    @Test
    fun sixDigitPadBalancesRowsWhenSixTouchTargetsDoNotFit() {
        assertEquals(3, playDigitColumns(6, (320 - 32).dp))
        assertEquals(6, playDigitColumns(6, (363 - 32).dp))
        assertEquals(6, playDigitColumns(6, (411 - 32).dp))
        assertEquals(3, playDigitColumns(6, 317.dp))
        assertEquals(6, playDigitColumns(6, 318.dp))
    }

    @Test
    fun nineDigitPadKeepsThreeColumnsWhenSpaceAllows() {
        assertEquals(3, playDigitColumns(9, (320 - 32).dp))
        assertEquals(3, playDigitColumns(9, 156.dp))
        assertEquals(2, playDigitColumns(9, 155.dp))
    }

    @Test
    fun fullWidthKeypadUsesOneRowOnlyWhenAllNineTargetsFit() {
        assertEquals(5, playDigitColumns(9, 447.dp, gap = 2.dp, preferredColumns = 9))
        assertEquals(9, playDigitColumns(9, 448.dp, gap = 2.dp, preferredColumns = 9))
    }

    @Test
    fun zoomIsHiddenForBoardlessCardAndTubeGames() {
        assertFalse(supportsBoardZoom("coloursort"))
        assertFalse(supportsBoardZoom("klondike"))
        assertFalse(supportsBoardZoom("ludo"))
        assertFalse(supportsBoardZoom("sliding"))
        assertFalse(supportsBoardZoom("hangman"))
        assertTrue(supportsBoardZoom("wordsearch"))
        assertTrue(supportsBoardZoom("tictactoe"))
        assertTrue(supportsBoardZoom("crowns"))
        assertTrue(supportsBoardZoom("tactics"))
    }

    @Test
    fun zoomIsAvailableForReversiSeaBattleAndLargerShikakuPacks() {
        assertTrue(supportsBoardZoom("reversi"))
        assertTrue(supportsBoardZoom("seabattle"))
        assertFalse(supportsBoardZoom("shikaku", Pack.EASY))
        assertFalse(supportsBoardZoom("shikaku", Pack.MEDIUM))
        assertTrue(supportsBoardZoom("shikaku", Pack.HARD))
        assertTrue(supportsBoardZoom("shikaku", Pack.EXPERT))
    }

    @Test
    fun tallPlayBoardsAreUsedForKlondikeAndColourSort() {
        assertFalse(playBoardForcesSquare("klondike"))
        assertFalse(playBoardForcesSquare("coloursort"))
        assertFalse(playBoardForcesSquare("wordsearch"))
        assertFalse(playBoardForcesSquare("hangman"))
        assertTrue(playBoardForcesSquare("crowns"))
    }

    @Test
    fun hintBadgeDoesNotShowZeroWhenFreeDailyHintIsAvailable() {
        assertEquals(null, visibleHintBadge("0"))
        assertEquals("2", visibleHintBadge("2"))
        assertEquals(null, visibleHintBadge(null))
        assertEquals(null, visibleHintBadge(""))
    }

    @Test
    fun headerUsesNumberedAndDailyLabelsAndOmitsIntroLabel() {
        assertEquals(
            PlayHeaderLevelLabel.Numbered(7L),
            playHeaderLevelLabel(LevelRef("binary", "BI-MEDIUM-007", Pack.MEDIUM, levelNumber = 7L)),
        )
        assertEquals(
            PlayHeaderLevelLabel.Daily,
            playHeaderLevelLabel(LevelRef("binary", "BI-DAILY-001", Pack.EASY, daily = true)),
        )
        assertNull(
            playHeaderLevelLabel(LevelRef("binary", "BI-INTRO-001", Pack.EASY, introCoachLineResourceId = 1)),
        )
    }

    @Test
    fun timerIsOffForEveryGameByDefault() {
        assertFalse(gameShowsTimer("crowns"))
        assertFalse(gameShowsTimer("coloursort"))
        assertFalse(gameShowsTimer("dotsboxes"))
        assertFalse(gameShowsTimer("unknown-game"))
    }

    @Test
    fun tacticsMateRemainingUsesHorizonMinusCompletedMoves() {
        assertEquals(2, tacticsMateRemaining(mateIn = 2, completedPlayerMoves = 0))
        assertEquals(1, tacticsMateRemaining(mateIn = 2, completedPlayerMoves = 1))
        assertEquals(1, tacticsMateRemaining(mateIn = 1, completedPlayerMoves = 1))
    }

    @Test
    fun formatDurationFormatsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("1:05", formatDuration(65_000L))
        assertEquals("2:03", formatDuration(123_000L))
        assertEquals("61:05", formatDuration(3_665_000L))
    }

    @Test
    fun resourceMappingsResolveSupportedGamesAndPacks() {
        assertEquals(R.string.game_crowns, gameNameResource("crowns"))
        assertEquals(R.string.game_binary, gameNameResource("binary"))
        assertEquals(R.string.game_nonogram, gameNameResource("nonogram"))
        assertEquals(R.string.game_minisudoku, gameNameResource("minisudoku"))
        assertEquals(R.string.game_futoshiki, gameNameResource("futoshiki"))
        assertEquals(R.string.game_unknown, gameNameResource("unknown"))

        assertEquals(R.string.pack_easy, packNameResource(Pack.EASY))
        assertEquals(R.string.pack_medium, packNameResource(Pack.MEDIUM))
        assertEquals(R.string.pack_hard, packNameResource(Pack.HARD))
        assertEquals(R.string.pack_expert, packNameResource(Pack.EXPERT))

        assertEquals(R.string.play_rules_crowns, playRulesResource("crowns"))
        assertEquals(R.string.play_rules_binary, playRulesResource("binary"))
        assertEquals(R.string.play_rules_nonogram, playRulesResource("nonogram"))
        assertEquals(R.string.play_rules_minisudoku, playRulesResource("minisudoku"))
        assertEquals(R.string.play_rules_sudoku, playRulesResource("sudoku"))
        assertEquals(R.string.play_rules_skyscrapers, playRulesResource("skyscrapers"))
        assertEquals(R.string.play_rules_futoshiki, playRulesResource("futoshiki"))
        assertEquals(R.string.game_path, gameNameResource("path"))
        assertEquals(R.string.play_rules_path, playRulesResource("path"))
        assertEquals(R.string.game_killersudoku, gameNameResource("killersudoku"))
        assertEquals(R.string.play_rules_killersudoku, playRulesResource("killersudoku"))
        assertEquals(R.string.game_arrows, gameNameResource("arrows"))
        assertEquals(R.string.play_rules_arrows, playRulesResource("arrows"))
        assertEquals(R.string.game_coloursort, gameNameResource("coloursort"))
        assertEquals(R.string.play_rules_coloursort, playRulesResource("coloursort"))
        assertEquals(R.string.game_mosaic, gameNameResource("mosaic"))
        assertEquals(R.string.play_rules_mosaic, playRulesResource("mosaic"))
        assertEquals(R.string.game_klondike, gameNameResource("klondike"))
        assertEquals(R.string.play_rules_klondike, playRulesResource("klondike"))
        assertEquals(R.string.game_tactics, gameNameResource("tactics"))
        assertEquals(R.string.play_rules_tactics, playRulesResource("tactics"))
        assertEquals(R.string.game_wordsearch, gameNameResource("wordsearch"))
        assertEquals(R.string.play_rules_wordsearch, playRulesResource("wordsearch"))
        assertEquals(R.string.game_hangman, gameNameResource("hangman"))
        assertEquals(R.string.play_rules_hangman, playRulesResource("hangman"))
        assertEquals(R.string.play_rules_minisudoku, playRulesResource("unknown"))
    }
}
