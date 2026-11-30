package com.datathecodie.witgrid.games.spider

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class SpiderGameModuleTest {
    @Test
    fun usesTheExpectedEngineCategoryIntroAndInterstitialInterval() {
        val module = SpiderGameModule
        val intro = puzzle("SP-INTRO-01")
        val regular = puzzle("SP-EASY-01")
        val bank = object : BankSource {
            override fun open(path: String) = when (path) {
                "bank/spider-intro.txt" -> SpiderEngine.encodePuzzle(intro)
                "bank/spider-easy.txt.gz" -> SpiderEngine.encodePuzzle(regular)
                else -> error("Unexpected bank path: $path")
            }.byteInputStream()
        }

        assertEquals("spider", module.id)
        assertSame(SpiderEngine, module.engine)
        assertEquals(GameCategory.CARDS, module.category)

        val first = module.firstLevelRef(Pack.EASY, bank)
        assertEquals("SP-INTRO-01", first.levelId)
        assertEquals(R.string.intro_coach_spider, first.introCoachLineResourceId)
        val level = module.loadLevel(first, bank)
        assertEquals(104, level.size)
        assertEquals(intro, level.puzzle)
        assertEquals(1, module.levelsPerInterstitial(level))

        val next = requireNotNull(module.nextLevelRef(first, bank))
        assertEquals("SP-EASY-01", next.levelId)
        assertEquals(1L, next.levelNumber)
        assertEquals(1, module.levelsPerInterstitial(module.loadLevel(next, bank)))
    }

    private fun puzzle(id: String) = SpiderPuzzle(
        bankId = id,
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 1L,
    )
}
