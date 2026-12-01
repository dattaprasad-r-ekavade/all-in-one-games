package com.datathecodie.witgrid.games.dominoes

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesMatch
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

object DominoesGameModule : MatchGameModule<DominoesMatch, DominoesState, DominoesAction> {
    override val engine = DominoesEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_dominoes
    override val rulesResourceId = R.string.play_rules_dominoes
    override val introCoachLineResourceId = R.string.intro_coach_dominoes

    @Composable
    override fun Board(
        state: DominoesState,
        enabled: Boolean,
        suggestedAction: DominoesAction?,
        onAction: (DominoesAction) -> Unit,
    ) {
        DominoesBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: DominoesState,
        enabled: Boolean,
        suggestedAction: DominoesAction?,
        computerAction: DominoesAction?,
        onAction: (DominoesAction) -> Unit,
    ) = DominoesBoard(
        state = state,
        enabled = enabled,
        suggestedAction = suggestedAction,
        onAction = onAction,
        computerAction = computerAction,
    )

    @Composable
    override fun HintDescription(state: DominoesState, action: DominoesAction): String {
        val hint = describeDominoHint(action)
        return when (hint) {
            DominoesHint.Draw -> stringResource(hint.template)
            is DominoesHint.Place -> stringResource(
                hint.template,
                hint.low,
                hint.high,
                stringResource(dominoEndLabel(hint.end)),
            )
        }
    }

    @Composable
    override fun Thumbnail(state: DominoesState, modifier: Modifier) {
        val colors = WitgridTheme.colors
        Canvas(modifier = modifier) {
            drawRect(colors.paper)
            val tileWidth = size.width * 0.22f
            val tileHeight = size.height * 0.34f
            val gap = size.width * 0.04f
            val top = (size.height - tileHeight) / 2f
            repeat(3) { index ->
                val left = size.width * 0.18f + index * (tileWidth + gap)
                drawRoundRect(colors.card, Offset(left, top), Size(tileWidth, tileHeight), CornerRadius(tileWidth * 0.12f))
                drawRoundRect(colors.ink, Offset(left, top), Size(tileWidth, tileHeight), CornerRadius(tileWidth * 0.12f), style = Stroke(width = size.minDimension * 0.018f))
                drawLine(colors.ink.copy(alpha = 0.45f), Offset(left + tileWidth / 2f, top + tileHeight * 0.12f), Offset(left + tileWidth / 2f, top + tileHeight * 0.88f), size.minDimension * 0.012f)
                drawCircle(colors.ink, size.minDimension * 0.025f, Offset(left + tileWidth * 0.28f, top + tileHeight * 0.32f))
                drawCircle(colors.ink, size.minDimension * 0.025f, Offset(left + tileWidth * 0.72f, top + tileHeight * 0.68f))
            }
        }
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
