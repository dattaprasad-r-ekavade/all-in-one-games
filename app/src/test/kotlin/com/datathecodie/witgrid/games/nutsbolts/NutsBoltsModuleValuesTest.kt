package com.datathecodie.witgrid.games.nutsbolts

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NutsBoltsModuleValuesTest {
    @Test
    fun nutRegionMarksAreReadableLetters() {
        assertEquals(listOf('A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'), (1..8).map(::nutsBoltsRegionMark))
    }

    @Test
    fun moduleUsesSortCategoryIntroAndInterstitialEveryTwoLevels() {
        assertEquals(GameCategory.SORT_AND_MOVE, NutsBoltsGameModule.category)
        assertEquals("NB-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_nutsbolts, Intro.definition.coachLineResourceId)
        val puzzle = NutsBoltsPuzzle(
            bankId = "NB-VALUES",
            pack = Pack.EASY,
            difficulty = "d1",
            initialBolts = listOf(listOf(1), listOf(2), listOf(1), emptyList()),
        )
        val level = GameLevel(
            ref = LevelRef("nutsbolts", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.initialBolts.size,
            puzzle = puzzle,
        )
        assertEquals(2, NutsBoltsGameModule.levelsPerInterstitial(level))
    }
}
