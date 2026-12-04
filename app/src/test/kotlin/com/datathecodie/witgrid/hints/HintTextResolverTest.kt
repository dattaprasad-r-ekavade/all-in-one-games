package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.binary.BinaryHintKey
import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintKey
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.RawEnglish
import com.datathecodie.witgrid.engine.core.Technique
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HintTextResolverTest {
    private val resolver = HintTextResolver(FakeHintTextResources())

    @Test
    fun unknownKeysFallBackToSourceEnglish() {
        val key = object : HintKey {
            override val id = "unregistered_hint"
            override val english = "Keep %1\$s in the source language."
        }

        assertEquals("Keep 7 in the source language.", resolver.resolve(HintText(key, listOf(HintArg.Number(7)))))
    }

    @Test
    fun allTwelveFamilyAGameRegistriesAreExplicitlyRegistered() {
        assertEquals(
            setOf(
                "binary", "sudoku", "minisudoku", "killersudoku", "futoshiki",
                "crowns", "mosaic", "nonogram", "path", "shikaku", "skyscrapers", "tactics",
            ),
            HintTextResolver.DEFAULT_GAME_REGISTRIES.keys,
        )
        assertEquals(20, sudokuHintRegistry.size)
        assertEquals(15, miniSudokuHintRegistry.size)
        assertEquals(69, killerSudokuHintRegistry.size)
        assertEquals(22, futoshikiHintRegistry.size)
        assertEquals(27, crownsHintRegistry.size)
        assertEquals(8, mosaicHintRegistry.size)
        assertEquals(24, nonogramHintRegistry.size)
        assertEquals(9, pathHintRegistry.size)
        assertEquals(3, shikakuHintRegistry.size)
        assertEquals(21, tacticsHintRegistry.size)
        assertEquals(26, skyscrapersHintRegistry.size)
        assertEquals(7, sudokuTechniqueNames.size)
        assertEquals(4, miniSudokuTechniqueNames.size)
        assertEquals(10, killerSudokuTechniqueNames.size)
        assertEquals(5, futoshikiTechniqueNames.size)
        assertEquals(3, crownsTechniqueNames.size)
        assertEquals(4, mosaicTechniqueNames.size)
        assertEquals(3, nonogramTechniqueNames.size)
        assertEquals(4, pathTechniqueNames.size)
        assertEquals(3, shikakuTechniqueNames.size)
        assertEquals(8, tacticsTechniqueNames.size)
        assertEquals(4, skyscrapersTechniqueNames.size)
    }

    @Test
    fun nestedAndJoinedArgumentsResolveInOrder() {
        val text = HintText(
            BinaryHintKey.LINE_COMPARISON,
            listOf(
                HintArg.Nested(HintText(BinaryHintKey.ROW_LABEL, listOf(HintArg.Number(2)))),
                HintArg.Nested(HintText(BinaryHintKey.COLUMN_LABEL, listOf(HintArg.Number(1)))),
                HintArg.Joined(
                    listOf(
                        HintText(RawEnglish("first")),
                        HintText(RawEnglish("second")),
                    ),
                ),
            ),
        )

        assertEquals(
            "Row #2 matches Column #1 except at first|and|second, then keeps the lines distinct.",
            resolver.resolve(text),
        )
    }

    @Test
    fun cellReferencesUseTheCommonLocalizedTemplate() {
        val key = object : HintKey {
            override val id = "test_see_cell"
            override val english = "See %1\$s."
        }
        val customResolver = HintTextResolver(
            FakeHintTextResources(),
            gameRegistries = mapOf("test" to mapOf(key.id to TEST_CELL_RESOURCE_ID)),
        )
        val text = HintText(
            key,
            listOf(HintArg.CellRef(row = 1, column = 8)),
        )

        assertEquals("See row #2, column #9.", customResolver.resolve(text))
    }

    @Test
    fun techniqueNamesResolveByTechniqueValueAndFallBackToDisplayName() {
        assertEquals(
            "Localized Naked single",
            resolver.resolveTechnique(Technique("naked-single", "Naked single", 0)),
        )
        assertEquals(
            "New technique",
            resolver.resolveTechnique(Technique("new", "New technique", 0)),
        )
    }

    private class FakeHintTextResources : HintTextResources {
        private val values = mapOf(
            TEST_CELL_RESOURCE_ID to "See %1\$s.",
            R.string.hint_common_cell to "row %1\$s, column %2\$s",
            R.string.hint_common_joiner to "|and|",
            R.string.hint_binary_line_comparison to
                "%1\$s matches %2\$s except at %3\$s, then keeps the lines distinct.",
            R.string.hint_binary_row_label to "Row %1\$s",
            R.string.hint_binary_column_label to "Column %1\$s",
            R.string.hint_technique_binary_pair_cap to "Localized Pair cap",
            R.string.hint_technique_sudoku_naked_single to "Localized Naked single",
        )

        override fun getString(resourceId: Int, vararg arguments: String): String {
            var result = requireNotNull(values[resourceId])
            arguments.forEachIndexed { index, argument ->
                result = result.replace("%${index + 1}\$s", argument)
            }
            return result
        }

        override fun formatNumber(value: Int): String = "#$value"
    }

    private companion object {
        const val TEST_CELL_RESOURCE_ID = -1
    }
}
