package com.datathecodie.witgrid.hints

import android.content.Context
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.binary.BinaryHintKey
import com.datathecodie.witgrid.engine.core.CommonHintKey
import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import java.text.NumberFormat
import java.util.Locale

/** Small Android boundary that keeps resolver behavior testable on the JVM. */
interface HintTextResources {
    fun getString(resourceId: Int, vararg arguments: String): String

    fun formatNumber(value: Int): String
}

/** Resolves engine hint keys and typed arguments using resources for the active app locale. */
class HintTextResolver(
    private val resources: HintTextResources,
    private val gameRegistries: Map<String, Map<String, Int>> = DEFAULT_GAME_REGISTRIES,
) {
    fun resolve(text: HintText): String {
        val resourceId = COMMON_REGISTRY[text.key.id]
            ?: gameRegistries.values.firstNotNullOfOrNull { registry -> registry[text.key.id] }
            ?: return text.english()

        val arguments = text.args.map(::resolveArgument).toTypedArray()
        return resources.getString(resourceId, *arguments)
    }

    private fun resolveArgument(argument: HintArg): String = when (argument) {
        is HintArg.Number -> resources.formatNumber(argument.value)
        is HintArg.CellRef -> resources.getString(
            COMMON_REGISTRY.getValue(CommonHintKey.CELL.id),
            resources.formatNumber(argument.row + 1),
            resources.formatNumber(argument.column + 1),
        )
        is HintArg.Nested -> resolve(argument.text)
        is HintArg.Joined -> argument.parts.joinToString(
            resources.getString(COMMON_REGISTRY.getValue(CommonHintKey.JOINER.id)),
        ) { resolve(it) }
    }

    companion object {
        private val COMMON_REGISTRY = mapOf(
            CommonHintKey.CELL.id to R.string.hint_common_cell,
            CommonHintKey.JOINER.id to R.string.hint_common_joiner,
        )

        /** Explicit per-game R references keep registered hint strings through resource shrinking. */
        val DEFAULT_GAME_REGISTRIES: Map<String, Map<String, Int>> = mapOf(
            "binary" to mapOf(
                BinaryHintKey.PAIR_CAP.id to R.string.hint_binary_pair_cap,
                BinaryHintKey.GAP_FILL.id to R.string.hint_binary_gap_fill,
                BinaryHintKey.COUNT_COMPLETION.id to R.string.hint_binary_count_completion,
                BinaryHintKey.LINE_COMPARISON.id to R.string.hint_binary_line_comparison,
                BinaryHintKey.ROW_LABEL.id to R.string.hint_binary_row_label,
                BinaryHintKey.COLUMN_LABEL.id to R.string.hint_binary_column_label,
                BinaryHintKey.ROW_POSITIONS.id to R.string.hint_binary_row_positions,
                BinaryHintKey.COLUMN_POSITIONS.id to R.string.hint_binary_column_positions,
                BinaryHintKey.SYMBOL_A.id to R.string.hint_binary_symbol_a,
                BinaryHintKey.SYMBOL_B.id to R.string.hint_binary_symbol_b,
                BinaryHintKey.SYMBOL_EMPTY.id to R.string.hint_binary_symbol_empty,
            ),
            "crowns" to crownsHintRegistry,
            "mosaic" to mosaicHintRegistry,
            "nonogram" to nonogramHintRegistry,
            "path" to pathHintRegistry,
            "shikaku" to shikakuHintRegistry,
            "skyscrapers" to skyscrapersHintRegistry,
            "tactics" to tacticsHintRegistry,
        )
        // LOC2B2 technique registries: crownsTechniqueNames, mosaicTechniqueNames, nonogramTechniqueNames, pathTechniqueNames, shikakuTechniqueNames, skyscrapersTechniqueNames, tacticsTechniqueNames
    }
}

/** Android resource and locale adapter for [HintTextResolver]. */
class AndroidHintTextResources(private val context: Context) : HintTextResources {
    private val locale: Locale = context.resources.configuration.locales[0]

    override fun getString(resourceId: Int, vararg arguments: String): String =
        context.getString(resourceId, *arguments)

    override fun formatNumber(value: Int): String = NumberFormat.getIntegerInstance(locale).format(value)
}
