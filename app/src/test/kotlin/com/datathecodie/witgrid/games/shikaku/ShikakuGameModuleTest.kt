package com.datathecodie.witgrid.games.shikaku

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.shikaku.ShikakuEngine
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class ShikakuGameModuleTest {
    @Test
    fun usesTheExpectedEngineCategoryIntroAndInterstitialInterval() {
        val module = ShikakuGameModule
        val intro = puzzle("SH-INTRO-01")
        val regular = puzzle("SH-EASY-01")
        val bank = object : BankSource {
            override fun open(path: String) = when (path) {
                "bank/shikaku-intro.txt" -> ShikakuEngine.encodePuzzle(intro)
                "bank/shikaku-easy.txt.gz" -> ShikakuEngine.encodePuzzle(regular)
                else -> error("Unexpected bank path: $path")
            }.byteInputStream()
        }

        assertEquals("shikaku", module.id)
        assertSame(ShikakuEngine, module.engine)
        assertEquals(GameCategory.LOGIC, module.category)

        val first = module.firstLevelRef(Pack.EASY, bank)
        assertEquals("SH-INTRO-01", first.levelId)
        assertEquals(R.string.intro_coach_shikaku, first.introCoachLineResourceId)
        val level = module.loadLevel(first, bank)
        assertEquals(7, level.size)
        assertEquals(intro, level.puzzle)
        assertEquals(2, module.levelsPerInterstitial(level))

        val next = requireNotNull(module.nextLevelRef(first, bank))
        assertEquals("SH-EASY-01", next.levelId)
        assertEquals(1L, next.levelNumber)
        assertEquals(2, module.levelsPerInterstitial(module.loadLevel(next, bank)))
    }

    private fun puzzle(id: String): ShikakuPuzzle {
        val size = 7
        return ShikakuPuzzle(
            id = id,
            size = size,
            clues = List(size * size) { index -> size.takeIf { index % size == 0 } },
            solution = List(size * size) { index -> index / size + 1 },
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:7",
        )
    }
}
