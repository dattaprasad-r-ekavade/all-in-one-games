package com.datathecodie.witgrid.games.sliding

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.sliding.SlidingPuzzle
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class SlidingModuleConfigTest {
    @Test
    fun sortAndMoveIntroAndAdEverySecondLevel() {
        assertEquals("sliding", SlidingGameModule.id)
        assertEquals(GameCategory.SORT_AND_MOVE, SlidingGameModule.category)
        assertEquals("SL-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_sliding, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_sliding, R.string.intro_coach_sliding)
        assertNotEquals(R.string.play_rules_sliding, R.string.game_sliding)

        val easyPuzzle = solvedPuzzle(Pack.EASY, 3)
        val expertPuzzle = solvedPuzzle(Pack.EXPERT, 6)
        assertEquals(2, SlidingGameModule.levelsPerInterstitial(level(easyPuzzle)))
        assertEquals(2, SlidingGameModule.levelsPerInterstitial(level(expertPuzzle)))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawSlidingMotif
        val thumbnail: DrawScope.(SlidingState, WitgridColors) -> Unit = DrawScope::drawSlidingThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }

    private fun solvedPuzzle(pack: Pack, size: Int): SlidingPuzzle {
        val last = size * size
        val tiles = (1 until last).toList() + 0
        return SlidingPuzzle(bankId = "sl-config", pack = pack, difficulty = "d1", size = size, initialTiles = tiles)
    }

    private fun level(puzzle: SlidingPuzzle): GameLevel<SlidingPuzzle> = GameLevel(
        ref = LevelRef("sliding", puzzle.bankId, puzzle.pack, levelNumber = 1L),
        size = puzzle.size,
        puzzle = puzzle,
    )
}
