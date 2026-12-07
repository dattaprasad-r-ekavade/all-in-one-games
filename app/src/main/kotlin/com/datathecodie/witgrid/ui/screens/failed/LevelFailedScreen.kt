package com.datathecodie.witgrid.ui.screens.failed

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.ads.flow.RewardedActionButton
import com.datathecodie.witgrid.audio.SoundCue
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
    val gameAudio = (LocalContext.current.applicationContext as? WitgridApp)?.gameAudio
    // Saved so that a rotation does not play the sound again.
    var losePlayed by rememberSaveable(levelRef) { mutableStateOf(false) }
    LaunchedEffect(levelRef) {
        if (!losePlayed) {
            losePlayed = true
            gameAudio?.playCue(SoundCue.LOSE)
        }
    }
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
        val copy = continueCopy(levelRef?.gameId, isMatch)
        RewardedActionButton(
            titleResource = copy.title(premiumEnabled, continueCreditAvailable),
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
        levelRef?.let { FinishLevelLabel(it) }
        Text(stringResource(copy.explanation), style = MaterialTheme.typography.bodyLarge)
        SecondaryButton(stringResource(R.string.button_restart), onRestart, Modifier.fillMaxWidth())
    }
}
