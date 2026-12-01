package com.datathecodie.witgrid.games.wordsearch

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.wordsearch.WordSearchDirection
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class WordSearchGameModuleTest {
    @Test
    fun logicIntroAndAdEverySecondLevel() {
        assertEquals("wordsearch", WordSearchGameModule.id)
        assertSame(WordSearchEngine, WordSearchGameModule.engine)
        assertEquals(GameCategory.LOGIC, WordSearchGameModule.category)
        assertEquals("WS-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_wordsearch, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_wordsearch, R.string.intro_coach_wordsearch)
        assertNotEquals(R.string.play_rules_wordsearch, R.string.game_wordsearch)

        val easy = puzzle(Pack.EASY)
        val expert = puzzle(Pack.EXPERT)
        assertEquals(2, WordSearchGameModule.levelsPerInterstitial(level(easy)))
        assertEquals(2, WordSearchGameModule.levelsPerInterstitial(level(expert)))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawWordSearchMotif
        val thumbnail: DrawScope.(WordSearchState, WitgridColors) -> Unit = DrawScope::drawWordSearchThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }

    private fun puzzle(pack: Pack): WordSearchPuzzle = WordSearchPuzzle(
        bankId = "ws-config",
        pack = pack,
        difficulty = "d1",
        rows = listOf("CAT", "XXX", "XXX"),
        words = listOf("CAT"),
        allowedDirections = setOf(WordSearchDirection.EAST),
    )

    private fun level(puzzle: WordSearchPuzzle): GameLevel<WordSearchPuzzle> = GameLevel(
        ref = LevelRef("wordsearch", puzzle.bankId, puzzle.pack, levelNumber = 1L),
        size = puzzle.cellCount,
        puzzle = puzzle,
    )
}
