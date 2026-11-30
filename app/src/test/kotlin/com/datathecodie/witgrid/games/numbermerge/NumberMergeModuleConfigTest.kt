package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class NumberMergeModuleConfigTest {
    @Test
    fun sortAndMoveIntroAndAdEveryLevel() {
        assertEquals("numbermerge", NumberMergeGameModule.id)
        assertEquals(GameCategory.SORT_AND_MOVE, NumberMergeGameModule.category)
        assertEquals("NM-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_numbermerge, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_numbermerge, R.string.intro_coach_numbermerge)
        assertNotEquals(R.string.play_rules_numbermerge, R.string.game_numbermerge)

        val puzzle = NumberMergePuzzle(bankId = "nm-config", pack = Pack.EASY, difficulty = "d1", seed = 1L)
        val easy = GameLevel(
            ref = LevelRef("numbermerge", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = 5,
            puzzle = puzzle,
        )
        val hard = easy.copy(
            ref = easy.ref.copy(pack = Pack.HARD),
            size = 4,
            puzzle = puzzle.copy(pack = Pack.HARD),
        )
        assertEquals(1, NumberMergeGameModule.levelsPerInterstitial(easy))
        assertEquals(1, NumberMergeGameModule.levelsPerInterstitial(hard))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawNumberMergeMotif
        val thumbnail: DrawScope.(NumberMergeState, WitgridColors) -> Unit = DrawScope::drawNumberMergeThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }
}
