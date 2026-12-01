package com.datathecodie.witgrid.games.chess

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.chess.ChessMatch
import com.datathecodie.witgrid.engine.chess.ChessState
import com.datathecodie.witgrid.engine.chess.Move
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule

/** Unregistered match module for the offline chess board. */
object ChessGameModule : MatchGameModule<ChessMatch, ChessState, Move> {
    override val engine = ChessEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_chess
    override val rulesResourceId = R.string.play_rules_chess
    override val introCoachLineResourceId = R.string.intro_coach_chess

    @Composable
    override fun Board(state: ChessState, enabled: Boolean, suggestedAction: Move?, onAction: (Move) -> Unit) {
        ChessBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: ChessState,
        enabled: Boolean,
        suggestedAction: Move?,
        computerAction: Move?,
        onAction: (Move) -> Unit,
    ) = ChessBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: ChessState, action: Move): String =
        stringResource(R.string.hint_play_action_body)

    @Composable
    override fun Thumbnail(state: ChessState, modifier: Modifier) {
        ChessBoard(state, enabled = false, suggestedAction = null, onAction = {}, modifier = modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
