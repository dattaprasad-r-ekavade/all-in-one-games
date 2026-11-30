package com.datathecodie.witgrid.games.mazepaint

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MazePaintModuleValuesTest {
    @Test
    fun moduleUsesSortCategoryIntroAndInterstitialEveryTwoLevels() {
        assertEquals(GameCategory.SORT_AND_MOVE, MazePaintGameModule.category)
        assertEquals("MP-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_mazepaint, Intro.definition.coachLineResourceId)
        val puzzle = MazePaintPuzzle(
            bankId = "MP-VALUES",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 4,
            height = 4,
            startCell = 0,
            wallCells = setOf(1),
        )
        val level = GameLevel(
            ref = LevelRef("mazepaint", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.width,
            puzzle = puzzle,
        )
        assertEquals(2, MazePaintGameModule.levelsPerInterstitial(level))
    }
}
