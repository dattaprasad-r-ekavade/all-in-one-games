package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.billing.BillingUiState
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.layout.AdaptiveScreen
import com.datathecodie.witgrid.ui.layout.TopBarAction
import com.datathecodie.witgrid.ui.layout.WitgridScreenFrame
import com.datathecodie.witgrid.ui.layout.WitgridTopBar
import com.datathecodie.witgrid.ui.screens.game.defaultGamePack
import com.datathecodie.witgrid.ui.screens.game.gamePagePlayLabel
import com.datathecodie.witgrid.ui.screens.home.packNameResource
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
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
    var showRules by rememberSaveable(module.id) { mutableStateOf(false) }
    var selectedPackName by rememberSaveable(module.id) { mutableStateOf<String?>(null) }
    var rewardPending by rememberSaveable { mutableStateOf(false) }
    var rewardMessage by rememberSaveable { mutableStateOf<Int?>(null) }
    var showRewardPremium by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val colors = WitgridTheme.colors
    val availablePacks = Pack.entries
    val continueLevel = progress?.let(module::nextGameLevel)
    val defaultPack = defaultGamePack(availablePacks, continueLevel)
    val selectedPack = availablePacks.firstOrNull { it.name == selectedPackName } ?: defaultPack
    val selectedLevel = progress?.let { module.nextPackLevel(selectedPack, it) }
    if (showPremiumOffer) {
        PremiumOfferDialog(premiumEnabled, billingState, onPurchasePremium) { showPremiumOffer = false }
    }
    WitgridScreenFrame(
        topBar = {
            WitgridTopBar(
                title = stringResource(module.nameResourceId), onBack = onBack,
                actions = listOf(TopBarAction(R.drawable.ic_info, stringResource(R.string.play_rules)) { showRules = true }),
            )
        },
    ) {
        if (showRules) {
            ModalBottomSheet(onDismissRequest = { showRules = false }, containerColor = colors.card) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
                    Text(stringResource(R.string.play_rules_title, stringResource(module.nameResourceId)),
                        style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(module.rulesResourceId), Modifier.padding(top = 16.dp, bottom = 32.dp),
                        style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        AdaptiveScreen {
            val largeFontScale = LocalDensity.current.fontScale >= 1.3f
            val pageModifier = if (largeFontScale) {
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
            } else {
                Modifier.fillMaxSize().padding(16.dp)
            }
            Column(
                pageModifier,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val saved = progress
                if (saved == null) {
                    CircularProgressIndicator()
                } else {
                    module.introCoachLineResourceId?.let { coachLine ->
                        HintMessage(stringResource(coachLine), Modifier.fillMaxWidth())
                    }
                    if (!largeFontScale) Spacer(Modifier.weight(1f))
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        availablePacks.forEach { pack ->
                            val isSelected = selectedPack == pack
                            val packDescription = stringResource(packNameResource(pack))
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPackName = pack.name },
                                modifier = Modifier.heightIn(min = 48.dp).semantics {
                                    contentDescription = packDescription
                                    selected = isSelected
                                },
                                label = { Text(packDescription, maxLines = 2) },
                            )
                        }
                    }
                    selectedLevel?.let { level ->
                        val playLabel = gamePagePlayLabel(level)
                        val levelLabel = playLabel.levelNumber?.let {
                            stringResource(R.string.gamepage_level, it)
                        }
                        val playDescription = if (levelLabel == null) {
                            stringResource(playLabel.buttonResourceId)
                        } else {
                            stringResource(
                                R.string.gamepage_play_content_description,
                                stringResource(playLabel.buttonResourceId),
                                levelLabel,
                                stringResource(packNameResource(level.pack)),
                            )
                        }
                        Button(
                            onClick = { onPlay(level) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                                .semantics { contentDescription = playDescription },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(playLabel.buttonResourceId), style = MaterialTheme.typography.titleLarge)
                                levelLabel?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                    if (!premiumEnabled) {
                        TextButton(
                            onClick = {
                                if (!rewardPending) {
                                    rewardPending = true
                                    rewardMessage = null
                                    scope.launch {
                                        try {
                                            when (onEarnHintCredit()) {
                                                AdShowResult.RewardGranted -> rewardMessage = R.string.ads_hint_credit_added
                                                AdShowResult.DismissedWithoutReward, AdShowResult.Shown ->
                                                    rewardMessage = R.string.ads_reward_not_completed
                                                AdShowResult.Unavailable, AdShowResult.Failed -> {
                                                    rewardMessage = R.string.ads_reward_unavailable
                                                    showRewardPremium = true
                                                }
                                            }
                                        } catch (exception: CancellationException) {
                                            throw exception
                                        } catch (_: Exception) {
                                            rewardMessage = R.string.ads_reward_unavailable
                                            showRewardPremium = true
                                        } finally { rewardPending = false }
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
                            enabled = !rewardPending,
                        ) {
                            if (rewardPending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.ads_earn_hint_credit))
                        }
                        rewardMessage?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedInk, modifier = Modifier.align(Alignment.CenterHorizontally)) }
                        if (showRewardPremium) TextButton(onClick = { showPremiumOffer = true }) {
                            Text(stringResource(R.string.ads_view_premium_offer))
                        }
                    }
                }
            }
        }
    }
}
