package com.datathecodie.witgrid.games.freecell

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class FreeCellGameModuleTest {
    @Test
    fun usesTheExpectedEngineCategoryIntroAndInterstitialInterval() {
        val module = FreeCellGameModule
        val intro = puzzle("FC-INTRO-01")
        val regular = puzzle("FC-EASY-01")
        val bank = object : BankSource {
            override fun open(path: String) = when (path) {
                "bank/freecell-intro.txt" -> FreeCellEngine.encodePuzzle(intro)
                "bank/freecell-easy.txt.gz" -> FreeCellEngine.encodePuzzle(regular)
                else -> error("Unexpected bank path: $path")
            }.byteInputStream()
        }

        assertEquals("freecell", module.id)
        assertSame(FreeCellEngine, module.engine)
        assertEquals(GameCategory.CARDS, module.category)

        val first = module.firstLevelRef(Pack.EASY, bank)
        assertEquals("FC-INTRO-01", first.levelId)
        assertEquals(R.string.intro_coach_freecell, first.introCoachLineResourceId)
        val level = module.loadLevel(first, bank)
        assertEquals(52, level.size)
        assertEquals(intro, level.puzzle)
        assertEquals(1, module.levelsPerInterstitial(level))

        val next = requireNotNull(module.nextLevelRef(first, bank))
        assertEquals("FC-EASY-01", next.levelId)
        assertEquals(1L, next.levelNumber)
        assertEquals(1, module.levelsPerInterstitial(module.loadLevel(next, bank)))
    }

    private fun puzzle(id: String) = FreeCellPuzzle(
        bankId = id,
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 1L,
    )
}
