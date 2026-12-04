package com.datathecodie.witgrid.engine.core

/** A stable, translatable message template used by a puzzle hint. */
interface HintKey {
    val id: String
    val english: String
}

/** Typed values that can be inserted into a [HintText] template. */
sealed interface HintArg {
    data class Number(val value: Int) : HintArg

    /** Coordinates are zero-based in engine state and one-based in displayed hints. */
    data class CellRef(val row: Int, val column: Int) : HintArg {
        init {
            require(row >= 0) { "Cell row must be zero-based and non-negative" }
            require(column >= 0) { "Cell column must be zero-based and non-negative" }
        }
    }

    data class Nested(val text: HintText) : HintArg

    data class Joined(val parts: List<HintText>) : HintArg
}

/** Common wording shared across games. IDs are stable resource registry keys. */
enum class CommonHintKey(
    override val id: String,
    override val english: String,
) : HintKey {
    CELL("hint_common_cell", "row %1\$s, column %2\$s"),
    JOINER("hint_common_joiner", "; and "),
}

/** A hint template plus typed, ordered values for its positional placeholders. */
data class HintText(
    val key: HintKey,
    val args: List<HintArg> = emptyList(),
) {
    /** Renders the source English copy, including nested and joined arguments. */
    fun english(): String {
        val renderedArguments = args.map { it.english() }
        return POSITIONAL_PLACEHOLDER.replace(key.english) { match ->
            val argumentIndex = match.groupValues[1].toInt() - 1
            renderedArguments.getOrNull(argumentIndex) ?: match.value
        }
    }

    private fun HintArg.english(): String = when (this) {
        is HintArg.Number -> value.toString()
        is HintArg.CellRef -> HintText(
            CommonHintKey.CELL,
            listOf(HintArg.Number(row + 1), HintArg.Number(column + 1)),
        ).english()
        is HintArg.Nested -> text.english()
        is HintArg.Joined -> parts.joinToString(CommonHintKey.JOINER.english) { it.english() }
    }

    private companion object {
        // Matches "%1$s": the "$" must reach the regex escaped, so the Kotlin string holds "\\\$".
        val POSITIONAL_PLACEHOLDER = Regex("%([1-9][0-9]*)\\\$s")
    }
}

/** Stable wrapper for hints from solvers that have not yet migrated to keyed templates. */
data class RawEnglish(val text: String) : HintKey {
    override val id: String = "raw_english"
    override val english: String = text
}
