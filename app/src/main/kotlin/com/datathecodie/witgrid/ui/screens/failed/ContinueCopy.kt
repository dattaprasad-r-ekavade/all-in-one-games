package com.datathecodie.witgrid.ui.screens.failed

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R

/** What Continue gives in one game, for each way to get it. */
internal data class ContinueCopy(
    @param:StringRes val rewarded: Int,
    @param:StringRes val premium: Int,
    @param:StringRes val credit: Int,
    @param:StringRes val explanation: Int,
) {
    @StringRes
    fun title(premiumEnabled: Boolean, creditAvailable: Boolean): Int = when {
        premiumEnabled -> premium
        creditAvailable -> credit
        else -> rewarded
    }
}

internal fun continueCopy(gameId: String?, isMatch: Boolean): ContinueCopy = when {
    isMatch -> ContinueCopy(
        R.string.match_continue_rewarded,
        R.string.failed_continue_premium,
        R.string.match_continue_credit,
        R.string.match_failed_explanation,
        )
    else -> when (gameId) {
        "coloursort" -> ContinueCopy(
            R.string.ads_continue_rewarded_tube,
            R.string.failed_continue_premium_tube,
            R.string.failed_continue_credit_tube,
            R.string.failed_explanation_tube,
        )
        "klondike", "spider", "freecell" -> ContinueCopy(
            R.string.ads_continue_rewarded_undo,
            R.string.failed_continue_premium_undo,
            R.string.failed_continue_credit_undo,
            R.string.failed_explanation_undo,
        )
        "nutsbolts" -> ContinueCopy(
            R.string.continue_rewarded_nutsbolts,
            R.string.continue_premium_nutsbolts,
            R.string.continue_credit_nutsbolts,
            R.string.continue_explanation_nutsbolts,
        )
        "minesweeper" -> ContinueCopy(
            R.string.continue_rewarded_minesweeper,
            R.string.continue_premium_minesweeper,
            R.string.continue_credit_minesweeper,
            R.string.continue_explanation_minesweeper,
        )
        "numbermerge" -> ContinueCopy(
            R.string.continue_rewarded_numbermerge,
            R.string.continue_premium_numbermerge,
            R.string.continue_credit_numbermerge,
            R.string.continue_explanation_numbermerge,
        )
        "yatzy" -> ContinueCopy(
            R.string.continue_rewarded_yatzy,
            R.string.continue_premium_yatzy,
            R.string.continue_credit_yatzy,
            R.string.continue_explanation_yatzy,
        )
        "memory" -> ContinueCopy(
            R.string.continue_rewarded_memory,
            R.string.continue_premium_memory,
            R.string.continue_credit_memory,
            R.string.continue_explanation_memory,
        )
        "hangman" -> ContinueCopy(
            R.string.continue_rewarded_hangman,
            R.string.continue_premium_hangman,
            R.string.continue_credit_hangman,
            R.string.continue_explanation_hangman,
        )
        else -> ContinueCopy(
            R.string.ads_continue_rewarded,
            R.string.failed_continue_premium,
            R.string.failed_continue_credit,
            R.string.failed_explanation,
        )
    }
}
