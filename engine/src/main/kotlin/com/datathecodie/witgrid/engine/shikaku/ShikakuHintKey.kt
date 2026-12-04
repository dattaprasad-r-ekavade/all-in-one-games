package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class ShikakuHintKey(override val id: String, override val english: String) : HintKey {
    SINGLE("hint_shikaku_single", "Clue %1\$s has only one fitting rectangle, so assign its remaining cells to rectangle %1\$s."),
    REACHABILITY("hint_shikaku_reachability", "Cell %1\$s can be reached only by clue %2\$s, so assign it to rectangle %2\$s."),
    OVERLAP("hint_shikaku_overlap", "Every fitting rectangle for clue %1\$s covers %2\$s, so assign it to rectangle %1\$s.");
}
