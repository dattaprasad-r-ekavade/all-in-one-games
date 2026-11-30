package com.datathecodie.witgrid.games.minesweeper

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperPuzzle
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MinesweeperModuleValuesTest {
    @Test
    fun moduleUsesLogicCategoryIntroAndInterstitialEveryTwoLevels() {
        assertEquals(GameCategory.LOGIC, MinesweeperGameModule.category)
        assertEquals("MI-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_minesweeper, Intro.definition.coachLineResourceId)
        val puzzle = MinesweeperPuzzle(
            bankId = "MI-VALUES",
            pack = Pack.EASY,
            difficulty = "d1",
            seed = 1L,
            opening = Cell(0),
        )
        val level = GameLevel(
            ref = LevelRef("minesweeper", puzzle.bankId, Pack.EASY, levelNumber = 1L),
            size = puzzle.board.rows,
            puzzle = puzzle,
        )
        assertEquals(2, MinesweeperGameModule.levelsPerInterstitial(level))
    }
}
