package com.datathecodie.witgrid.games.yatzy

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class YatzyGameModuleTest {
    @Test
    fun usesTheExpectedEngineCategoryIntroAndInterstitialInterval() {
        val module = YatzyGameModule
        val intro = puzzle("YA-INTRO-01")
        val regular = puzzle("YA-EASY-01")
        val bank = object : BankSource {
            override fun open(path: String) = when (path) {
                "bank/yatzy-intro.txt" -> YatzyEngine.encodePuzzle(intro)
                "bank/yatzy-easy.txt.gz" -> YatzyEngine.encodePuzzle(regular)
                else -> error("Unexpected bank path: $path")
            }.byteInputStream()
        }

        assertEquals("yatzy", module.id)
        assertSame(YatzyEngine, module.engine)
        assertEquals(GameCategory.BOARD, module.category)

        val first = module.firstLevelRef(Pack.EASY, bank)
        assertEquals("YA-INTRO-01", first.levelId)
        assertEquals(R.string.intro_coach_yatzy, first.introCoachLineResourceId)
        val level = module.loadLevel(first, bank)
        assertEquals(5, level.size)
        assertEquals(intro, level.puzzle)
        assertEquals(1, module.levelsPerInterstitial(level))

        val next = requireNotNull(module.nextLevelRef(first, bank))
        assertEquals("YA-EASY-01", next.levelId)
        assertEquals(1L, next.levelNumber)
        assertEquals(1, module.levelsPerInterstitial(module.loadLevel(next, bank)))
    }

    private fun puzzle(id: String) = YatzyPuzzle(
        bankId = id,
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 1L,
        targetScore = 150,
    )
}
