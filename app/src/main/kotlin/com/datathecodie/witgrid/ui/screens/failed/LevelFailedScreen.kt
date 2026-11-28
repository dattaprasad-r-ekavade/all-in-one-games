package com.datathecodie.witgrid.ui.screens.failed

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.ads.flow.RewardedActionButton
import com.datathecodie.witgrid.billing.BillingUiState
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.ui.components.SecondaryButton
import com.datathecodie.witgrid.ui.screens.result.BoardThumbnail
import com.datathecodie.witgrid.ui.screens.result.FinishLevelLabel
import com.datathecodie.witgrid.ui.screens.result.FinishScreenFrame

@Composable
fun LevelFailedScreen(
    onContinue: suspend () -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit,
    levelRef: LevelRef? = null,
    boardState: Any? = null,
    premiumEnabled: Boolean = false,
    continueCreditAvailable: Boolean = false,
    onRewardedContinue: suspend () -> AdShowResult = { AdShowResult.Unavailable },
    billingState: BillingUiState = BillingUiState(),
    onPurchasePremium: () -> Unit = {},
    matchThumbnail: (@Composable (Modifier) -> Unit)? = null,
) {
    val isMatch = levelRef?.let { MatchRegistry.find(it.gameId) } != null
    var showPremiumOffer by rememberSaveable { mutableStateOf(false) }
    if (showPremiumOffer) {
        PremiumOfferDialog(
            premiumEnabled = premiumEnabled,
            billingState = billingState,
            onPurchasePremium = onPurchasePremium,
            onDismiss = { showPremiumOffer = false },
        )
    }

    FinishScreenFrame(onClose) {
        if (matchThumbnail == null) BoardThumbnail(boardState, Modifier.size(168.dp))
        else matchThumbnail(Modifier.size(168.dp))
        Text(
            stringResource(if (isMatch) R.string.match_lost else R.string.screen_level_failed),
            style = MaterialTheme.typography.headlineLarge,
        )
        levelRef?.let { FinishLevelLabel(it) }
        val explanation = if (isMatch) R.string.match_failed_explanation else failedExplanationResource(levelRef?.gameId)
        Text(stringResource(explanation), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.weight(1f))
        RewardedActionButton(
            titleResource = continueTitleResource(
                gameId = levelRef?.gameId,
                isMatch = isMatch,
                premiumEnabled = premiumEnabled,
                continueCreditAvailable = continueCreditAvailable,
            ),
            successResource = R.string.ads_continue_granted,
            onReward = {
                if (premiumEnabled || continueCreditAvailable) {
                    onContinue()
                    AdShowResult.RewardGranted
                } else {
                    val result = onRewardedContinue()
                    if (result == AdShowResult.RewardGranted) onContinue()
                    result
                }
            },
            onOpenPremiumOffer = { showPremiumOffer = true },
            alwaysShowPremiumOffer = !premiumEnabled,
            primaryStyle = true,
        )
        SecondaryButton(stringResource(R.string.button_restart), onRestart, Modifier.fillMaxWidth())
    }
}

private fun failedExplanationResource(gameId: String?): Int = when (gameId) {
    "coloursort" -> R.string.failed_explanation_tube
    "klondike" -> R.string.failed_explanation_undo
    else -> R.string.failed_explanation
}

private fun continueTitleResource(
    gameId: String?,
    isMatch: Boolean,
    premiumEnabled: Boolean,
    continueCreditAvailable: Boolean,
): Int {
    val extraTube = gameId == "coloursort"
    val extraUndo = gameId == "klondike"
    return when {
        premiumEnabled && extraTube -> R.string.failed_continue_premium_tube
        premiumEnabled && extraUndo -> R.string.failed_continue_premium_undo
        premiumEnabled -> R.string.failed_continue_premium
        continueCreditAvailable && isMatch -> R.string.match_continue_credit
        continueCreditAvailable && extraTube -> R.string.failed_continue_credit_tube
        continueCreditAvailable && extraUndo -> R.string.failed_continue_credit_undo
        continueCreditAvailable -> R.string.failed_continue_credit
        isMatch -> R.string.match_continue_rewarded
        extraTube -> R.string.ads_continue_rewarded_tube
        extraUndo -> R.string.ads_continue_rewarded_undo
        else -> R.string.ads_continue_rewarded
    }
}
