package com.datathecodie.witgrid.games.memory

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class MemoryModuleConfigTest {
    @Test
    fun sortAndMoveIntroAndAdEverySecondLevel() {
        assertEquals("memory", MemoryGameModule.id)
        assertEquals(GameCategory.SORT_AND_MOVE, MemoryGameModule.category)
        assertEquals("ME-INTRO-01", Intro.definition.levelId)
        assertEquals(R.string.intro_coach_memory, Intro.definition.coachLineResourceId)
        assertNotEquals(R.string.game_memory, R.string.intro_coach_memory)
        assertNotEquals(R.string.play_rules_memory, R.string.game_memory)

        val easy = puzzle(Pack.EASY, width = 4, height = 4, flipLimit = null)
        val expert = puzzle(Pack.EXPERT, width = 6, height = 6, flipLimit = 42)
        assertEquals(2, MemoryGameModule.levelsPerInterstitial(level(easy)))
        assertEquals(2, MemoryGameModule.levelsPerInterstitial(level(expert)))

        val motif: DrawScope.(WitgridColors) -> Unit = DrawScope::drawMemoryMotif
        val thumbnail: DrawScope.(MemoryState, WitgridColors) -> Unit = DrawScope::drawMemoryThumbnail
        assertNotNull(motif)
        assertNotNull(thumbnail)
    }

    private fun puzzle(pack: Pack, width: Int, height: Int, flipLimit: Int?): MemoryPuzzle = MemoryPuzzle(
        bankId = "memory-config",
        pack = pack,
        difficulty = "d1",
        width = width,
        height = height,
        seed = 1L,
        flipLimit = flipLimit,
    )

    private fun level(puzzle: MemoryPuzzle): GameLevel<MemoryPuzzle> = GameLevel(
        ref = LevelRef("memory", puzzle.bankId, puzzle.pack, levelNumber = 1L),
        size = puzzle.cellCount,
        puzzle = puzzle,
    )
}
