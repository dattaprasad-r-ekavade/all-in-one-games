package com.datathecodie.witgrid.ui.screens.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.ads.flow.PremiumOfferDialog
import com.datathecodie.witgrid.billing.BillingUiState
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.AssetBankSource
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.ui.layout.AdaptiveScreen
import com.datathecodie.witgrid.ui.screens.home.gameNameResource
import com.datathecodie.witgrid.ui.screens.home.packNameResource
import com.datathecodie.witgrid.ui.screens.play.playRulesResource
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun shouldResumeLevel(selectedLevel: LevelRef, continueLevelRef: LevelRef?): Boolean =
    selectedLevel == continueLevelRef

internal fun shouldShowEnglishWordsNotice(gameId: String, languageCode: String): Boolean =
    languageCode != "en" && gameId in ENGLISH_WORD_GAME_IDS

private val ENGLISH_WORD_GAME_IDS = setOf("wordsearch", "hangman")

@Composable
fun GameScreenRoute(
    gameId: String,
    levelRefsByPack: Map<Pack, List<LevelRef>>,
    progressRepository: GameProgressSummaryRepository,
    onContinue: (LevelRef) -> Unit,
    onSelectPack: (LevelRef) -> Unit,
    onOpenDaily: () -> Unit,
    dailyCompletedToday: Boolean = false,
    premiumEnabled: Boolean = false,
    onEarnHintCredit: suspend () -> AdShowResult = { AdShowResult.Unavailable },
    onEarnCheckCredit: suspend () -> AdShowResult = { AdShowResult.Unavailable },
    hintCredits: Int = 0,
    checkCredits: Int = 0,
    billingState: BillingUiState = BillingUiState(),
    onPurchasePremium: () -> Unit = {},
) {
    val assets = LocalContext.current.assets
    val viewModel = remember(gameId, levelRefsByPack, progressRepository, assets) {
        GameViewModel(gameId, levelRefsByPack, progressRepository, AssetBankSource(assets))
    }
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    GameScreen(state, onContinue, onSelectPack, onOpenDaily, dailyCompletedToday, premiumEnabled,
        onEarnHintCredit, onEarnCheckCredit, hintCredits, checkCredits, billingState, onPurchasePremium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    onContinue: (LevelRef) -> Unit,
    onSelectPack: (LevelRef) -> Unit,
    onOpenDaily: () -> Unit,
    dailyCompletedToday: Boolean = false,
    premiumEnabled: Boolean = false,
    onEarnHintCredit: suspend () -> AdShowResult = { AdShowResult.Unavailable },
    onEarnCheckCredit: suspend () -> AdShowResult = { AdShowResult.Unavailable },
    hintCredits: Int = 0,
    checkCredits: Int = 0,
    billingState: BillingUiState = BillingUiState(),
    onPurchasePremium: () -> Unit = {},
) {
    var showPremiumOffer by rememberSaveable { mutableStateOf(false) }
    var selectedPackName by rememberSaveable(state.gameId) { mutableStateOf<String?>(null) }
    val availablePacks = state.packs.filter { it.nextLevelRef != null }
    val selectedPack = availablePacks.firstOrNull { it.pack.name == selectedPackName }?.pack
        ?: state.defaultPack.takeIf { pack -> availablePacks.any { it.pack == pack } }
        ?: availablePacks.firstOrNull()?.pack
    val selectedLevel = availablePacks.firstOrNull { it.pack == selectedPack }?.nextLevelRef
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var rewardPending by rememberSaveable { mutableStateOf(false) }
    var rewardMessage by rememberSaveable { mutableStateOf<Int?>(null) }
    var showRewardPremium by rememberSaveable { mutableStateOf(false) }
    val colors = WitgridTheme.colors
    val fontScale = LocalDensity.current.fontScale
    val largeFontScale = fontScale >= 1.3f
    if (showPremiumOffer) {
        PremiumOfferDialog(premiumEnabled, billingState, onPurchasePremium, { showPremiumOffer = false })
    }
    AdaptiveScreen {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pageWidth = maxWidth
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    val languageCode = requireNotNull(LocalConfiguration.current.locales[0]).language
                    if (shouldShowEnglishWordsNotice(state.gameId, languageCode)) {
                        Text(
                            stringResource(R.string.word_games_english_notice),
                            color = colors.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    (gameDescriptorResource(state.gameId) ?: state.coachLineResourceId)?.let { ruleLine ->
                        Text(stringResource(ruleLine), color = colors.mutedInk, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!largeFontScale) Spacer(Modifier.weight(1f))
                    if (availablePacks.isNotEmpty() && selectedPack != null && selectedLevel != null) {
                        val packNames = availablePacks.map { stringResource(packNameResource(it.pack)) }
                        val chipStyle = MaterialTheme.typography.labelLarge
                        val textMeasurer = rememberTextMeasurer()
                        val widestLabel = packNames.maxOf { textMeasurer.measure(it, chipStyle).size.width }
                        val columns = with(LocalDensity.current) {
                            packChipColumnCount(
                                availableWidth = (pageWidth - 32.dp).roundToPx(),
                                chipWidth = widestLabel + 24.dp.roundToPx(),
                                spacing = 4.dp.roundToPx(),
                                packCount = availablePacks.size,
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            maxItemsInEachRow = columns,
                        ) {
                            availablePacks.forEachIndexed { index, packProgress ->
                                val pack = packProgress.pack
                                val isSelected = pack == selectedPack
                                val packName = packNames[index]
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedPackName = pack.name },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = packName
                                            selected = isSelected
                                        },
                                    label = {
                                        Text(packName, style = chipStyle)
                                    },
                                )
                            }
                        }
                        val level = selectedLevel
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
                            onClick = {
                                if (shouldResumeLevel(level, state.continueLevelRef)) onContinue(level)
                                else onSelectPack(level)
                            },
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
                                        } finally {
                                            rewardPending = false
                                        }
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

internal fun packChipColumnCount(availableWidth: Int, chipWidth: Int, spacing: Int, packCount: Int): Int =
    when {
        availableWidth >= packCount * chipWidth + (packCount - 1) * spacing -> packCount
        availableWidth >= 2 * chipWidth + spacing -> 2
        else -> 1
    }

private fun gameDescriptorResource(gameId: String): Int? = when (gameId) {
    "binary" -> R.string.game_descriptor_binary
    "futoshiki" -> R.string.game_descriptor_futoshiki
    "mosaic" -> R.string.game_descriptor_mosaic
    "path" -> R.string.game_descriptor_path
    "tactics" -> R.string.game_descriptor_tactics
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameRulesSheet(gameId: String, onDismiss: () -> Unit) {
    val colors = WitgridTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.card) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text(
                stringResource(R.string.play_rules_title, stringResource(gameNameResource(gameId))),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                stringResource(playRulesResource(gameId)),
                Modifier.padding(top = 16.dp, bottom = 32.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}


internal data class GamePagePlayLabel(
    val buttonResourceId: Int,
    val levelNumber: Long?,
)

internal fun gamePagePlayLabel(levelRef: LevelRef): GamePagePlayLabel = GamePagePlayLabel(
    buttonResourceId = R.string.gamepage_play,
    levelNumber = levelRef.levelNumber.takeUnless { levelRef.isIntro || it == null },
)
