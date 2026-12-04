package com.datathecodie.witgrid.ui.howtoplay

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.games.EngineGameModule
import com.datathecodie.witgrid.games.EnginePlayGameModule
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry

data class HowToPlay(@StringRes val goal: Int, val steps: List<Int>) {
    init {
        require(steps.size in 2..5)
    }
}

enum class HowToPlayFamily { LOGIC, PLAY, MATCH }

fun howToPlayFamily(gameId: String): HowToPlayFamily? = when {
    MatchRegistry.find(gameId) != null -> HowToPlayFamily.MATCH
    GameRegistry.find(gameId) != null -> HowToPlayFamily.LOGIC
    PlayRegistry.find(gameId) != null -> HowToPlayFamily.PLAY
    else -> null
}

fun howToPlayFamilyLine(gameId: String): Int? = when (howToPlayFamily(gameId)) {
    HowToPlayFamily.LOGIC -> R.string.htp_family_logic
    HowToPlayFamily.MATCH -> R.string.htp_family_match
    HowToPlayFamily.PLAY, null -> null
}
