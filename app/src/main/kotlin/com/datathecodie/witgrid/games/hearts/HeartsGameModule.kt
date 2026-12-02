package com.datathecodie.witgrid.games.hearts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsMatch
import com.datathecodie.witgrid.engine.hearts.HeartsState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule

object HeartsGameModule : MatchGameModule<HeartsMatch, HeartsState, HeartsAction> {
    override val engine = HeartsEngine
    override val category = GameCategory.CARDS
    override val nameResourceId = R.string.game_hearts
    override val rulesResourceId = R.string.play_rules_hearts
    override val introCoachLineResourceId = R.string.intro_coach_hearts

    @Composable
    override fun Board(state: HeartsState, enabled: Boolean, suggestedAction: HeartsAction?, onAction: (HeartsAction) -> Unit) {
        HeartsBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: HeartsState,
        enabled: Boolean,
        suggestedAction: HeartsAction?,
        computerAction: HeartsAction?,
        onAction: (HeartsAction) -> Unit,
    ) = HeartsBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: HeartsState, action: HeartsAction): String = when (action) {
        is HeartsAction.Pass -> action.cards.joinToString { card -> "${card.rankEnum.symbol}${card.suit.symbol}" }
        is HeartsAction.Play -> "${action.card.rankEnum.symbol}${action.card.suit.symbol}"
    }

    @Composable
    override fun Thumbnail(state: HeartsState, modifier: Modifier) {
        HeartsThumbnail(state, modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
