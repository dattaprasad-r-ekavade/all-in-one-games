package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.ads.flow.RewardedActionButton
import com.datathecodie.witgrid.billing.BillingUiState
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.components.ListRow
import com.datathecodie.witgrid.ui.components.WitgridCard
import com.datathecodie.witgrid.ui.layout.AdaptiveScreen
import com.datathecodie.witgrid.ui.layout.WitgridScreenFrame
import com.datathecodie.witgrid.ui.layout.WitgridTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MatchPacksScreenRoute(
    module: MatchGameModule<*, *, *>,
    progressRepository: GameProgressSummaryRepository,
    premiumEnabled: Boolean,
    billingState: BillingUiState,
    onPurchasePremium: () -> Unit,
    onEarnHintCredit: suspend () -> AdShowResult,
    onPlay: (LevelRef) -> Unit,
    onBack: () -> Unit,
) {
    val progress by produceState<List<LevelProgress>?>(null, module, progressRepository) {
        value = withContext(Dispatchers.IO) { progressRepository.getProgressForGame(module.id) }
    }
    var showPremiumOffer by remember { mutableStateOf(false) }
    if (showPremiumOffer) {
        PremiumOfferDialog(premiumEnabled, billingState, onPurchasePremium) { showPremiumOffer = false }
    }
    WitgridScreenFrame(
        topBar = { WitgridTopBar(title = stringResource(module.nameResourceId), onBack = onBack) },
    ) {
        AdaptiveScreen {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val saved = progress
                if (saved == null) {
                    CircularProgressIndicator()
                } else {
                    Pack.entries.forEach { pack ->
                        val level = module.nextPackLevel(pack, saved)
                        WitgridCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                            ListRow(
                                title = stringResource(packNameResource(pack)),
                                subtitle = stringResource(R.string.game_next_level, requireNotNull(level.levelNumber)),
                                onClick = { onPlay(level) },
                            )
                        }
                    }
                    if (!premiumEnabled) {
                        RewardedActionButton(
                            titleResource = R.string.ads_earn_hint_credit,
                            successResource = R.string.ads_hint_credit_added,
                            onReward = onEarnHintCredit,
                            onOpenPremiumOffer = { showPremiumOffer = true },
                        )
                    }
                }
            }
        }
    }
}
