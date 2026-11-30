package com.datathecodie.witgrid.games.blockescape

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class BlockEscapeModuleConfigTest {
    @Test
    fun sortAndMoveIntroAndAdEverySecondLevel() {
        assertEquals("blockescape", BlockEscapeGameModule.id)
        assertEquals(GameCategory.SORT_AND_MOVE, BlockEscapeGameModule.category)
        assertEquals("BE-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_blockescape, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_blockescape, R.string.intro_coach_blockescape)
        assertNotEquals(R.string.play_rules_blockescape, R.string.game_blockescape)

        assertEquals(2, BlockEscapeGameModule.levelsPerInterstitial(level(Pack.EASY, boardSize = 6)))
        assertEquals(2, BlockEscapeGameModule.levelsPerInterstitial(level(Pack.EXPERT, boardSize = 7)))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawBlockEscapeMotif
        val thumbnail: DrawScope.(BlockEscapeState, WitgridColors) -> Unit = DrawScope::drawBlockEscapeThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }

    private fun level(pack: Pack, boardSize: Int): GameLevel<BlockEscapePuzzle> {
        val puzzle = BlockEscapePuzzle(
            bankId = "be-config",
            pack = pack,
            difficulty = "d1",
            boardSize = boardSize,
            blocks = listOf(
                BlockEscapeBlock(
                    id = 0,
                    row = 2,
                    column = 0,
                    length = 2,
                    orientation = BlockOrientation.HORIZONTAL,
                    isKey = true,
                ),
            ),
        )
        return GameLevel(
            ref = LevelRef("blockescape", puzzle.bankId, pack, levelNumber = 1L),
            size = boardSize,
            puzzle = puzzle,
        )
    }
}
