package com.datathecodie.witgrid.games.hangman

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class HangmanGameModuleTest {
    @Test
    fun logicIntroAndAdEverySecondLevel() {
        assertEquals("hangman", HangmanGameModule.id)
        assertSame(HangmanEngine, HangmanGameModule.engine)
        assertEquals(GameCategory.LOGIC, HangmanGameModule.category)
        assertEquals("HM-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_hangman, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_hangman, R.string.intro_coach_hangman)
        assertNotEquals(R.string.play_rules_hangman, R.string.game_hangman)

        val easy = level(Pack.EASY, "PEAR")
        val expert = level(Pack.EXPERT, "STRAWBERRY")
        assertEquals(2, HangmanGameModule.levelsPerInterstitial(easy))
        assertEquals(2, HangmanGameModule.levelsPerInterstitial(expert))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawHangmanMotif
        val thumbnail: DrawScope.(HangmanState, WitgridColors) -> Unit = DrawScope::drawHangmanThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }

    private fun level(pack: Pack, word: String): GameLevel<HangmanPuzzle> {
        val puzzle = HangmanPuzzle("HM-${pack.name}", pack, "d1", word)
        return GameLevel(
            ref = LevelRef("hangman", puzzle.bankId, pack, levelNumber = 1L),
            size = word.length,
            puzzle = puzzle,
        )
    }
}
