package com.datathecodie.witgrid.games.spades

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesMatch
import com.datathecodie.witgrid.engine.spades.SpadesState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.games.klondike.rankLabelRes
import com.datathecodie.witgrid.games.klondike.suitLabelRes

object SpadesGameModule : MatchGameModule<SpadesMatch, SpadesState, SpadesAction> {
    override val engine = SpadesEngine
    override val category = GameCategory.CARDS
    override val nameResourceId = R.string.game_spades
    override val rulesResourceId = R.string.play_rules_spades
    override val introCoachLineResourceId = R.string.intro_coach_spades

    @Composable
    override fun Board(
        state: SpadesState,
        enabled: Boolean,
        suggestedAction: SpadesAction?,
        onAction: (SpadesAction) -> Unit,
    ) {
        SpadesBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: SpadesState,
        enabled: Boolean,
        suggestedAction: SpadesAction?,
        computerAction: SpadesAction?,
        onAction: (SpadesAction) -> Unit,
    ) = SpadesBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: SpadesState, action: SpadesAction): String =
        when (action) {
            is SpadesAction.Bid -> action.tricks.toString()
            is SpadesAction.Play -> stringResource(
                R.string.klondike_card_accessibility,
                stringResource(rankLabelRes(action.card.rank)),
                stringResource(suitLabelRes(action.card.suit)),
            )
        }

    @Composable
    override fun Thumbnail(state: SpadesState, modifier: Modifier) {
        SpadesThumbnail(state, modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
