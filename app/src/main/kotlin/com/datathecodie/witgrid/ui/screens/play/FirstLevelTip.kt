package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef

/** The nine grid games with a short tip and a first-move spotlight on Easy level 1. */
internal fun firstLevelTipResource(levelRef: LevelRef): Int? {
    val levelNumber = levelRef.levelNumber ?: ((levelRef.bankIndex ?: 0) + 1L)
    if (levelRef.daily || levelRef.pack != Pack.EASY || levelNumber != 1L) return null
    return when (levelRef.gameId) {
        "crowns" -> R.string.level_tip_crowns
        "binary" -> R.string.level_tip_binary
        "nonogram" -> R.string.level_tip_nonogram
        "futoshiki" -> R.string.level_tip_futoshiki
        "killersudoku" -> R.string.level_tip_killersudoku
        "mosaic" -> R.string.level_tip_mosaic
        "shikaku" -> R.string.level_tip_shikaku
        "skyscrapers" -> R.string.level_tip_skyscrapers
        "path" -> R.string.level_tip_path
        else -> null
    }
}
