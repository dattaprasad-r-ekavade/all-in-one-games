package com.datathecodie.witgrid.games.checkers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPosition
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule

/** Checkers match presentation and engine wiring. */
object CheckersGameModule : MatchGameModule<CheckersMatch, CheckersPosition, CheckersMove> {
    override val engine = CheckersEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_checkers
    override val rulesResourceId = R.string.play_rules_checkers
    override val introCoachLineResourceId = R.string.intro_coach_checkers
    override fun scores(state: CheckersPosition): Pair<Int, Int> =
        state.board.count { it == CheckersPiece.HUMAN_MAN || it == CheckersPiece.HUMAN_KING } to
            state.board.count { it == CheckersPiece.COMPUTER_MAN || it == CheckersPiece.COMPUTER_KING }

    @Composable
    override fun Board(
        state: CheckersPosition,
        enabled: Boolean,
        suggestedAction: CheckersMove?,
        onAction: (CheckersMove) -> Unit,
    ) {
        CheckersBoard(
            state = state,
            enabled = enabled,
            suggestedAction = suggestedAction,
            onAction = onAction,
        )
    }

    @Composable
    override fun BoardWithHighlight(
        state: CheckersPosition,
        enabled: Boolean,
        suggestedAction: CheckersMove?,
        computerAction: CheckersMove?,
        onAction: (CheckersMove) -> Unit,
    ) = Board(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: CheckersPosition, action: CheckersMove): String =
        stringResource(R.string.hint_play_action_body)

    @Composable
    override fun Thumbnail(state: CheckersPosition, modifier: Modifier) {
        CheckersBoard(
            state = state,
            enabled = false,
            suggestedAction = null,
            onAction = {},
            modifier = modifier,
        )
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
