package com.datathecodie.witgrid.games.mancala

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.engine.mancala.MancalaState
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun MancalaBoard(
    state: MancalaState,
    enabled: Boolean,
    suggestedAction: MancalaAction?,
    onAction: (MancalaAction) -> Unit,
    options: MancalaBoardOptions = LocalMancalaBoardOptions.current,
    modifier: Modifier = Modifier,
    computerAction: MancalaAction? = null,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val topPits = (7..12).reversed()
    val bottomPits = (0..5).toList()
    val suggestedBoardIndex = suggestedAction?.let { action ->
        if (state.sideToMove == 0) action.pit else 7 + action.pit
    }
    val computerBoardIndex = mancalaComputerPitBoardIndex(computerAction)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paper)
            .padding(Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StoreCell(
            count = state.seeds[MancalaRules.NORTH_STORE],
            owner = mancalaStoreOwner(MancalaRules.NORTH_STORE),
            description = stringResource(
                R.string.mancala_store_accessibility,
                stringResource(mancalaStoreOwnerResource(mancalaStoreOwner(MancalaRules.NORTH_STORE))),
                state.seeds[MancalaRules.NORTH_STORE],
            ),
            modifier = Modifier.weight(0.8f),
        )
        Column(
            modifier = Modifier.weight(6f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                topPits.forEach { boardIndex ->
                    PitCell(
                        count = state.seeds[boardIndex],
                        label = stringResource(
                            R.string.mancala_north_pit_accessibility,
                            13 - boardIndex,
                            state.seeds[boardIndex],
                        ),
                        highlighted = suggestedBoardIndex == boardIndex || computerBoardIndex == boardIndex,
                        enabled = enabled && MancalaBoardInput.actionForPit(state, boardIndex, true) != null,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            MancalaBoardInput.actionForPit(state, boardIndex, enabled)?.let { action ->
                                haptics.placement()
                                onAction(action)
                            }
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                bottomPits.forEach { boardIndex ->
                    PitCell(
                        count = state.seeds[boardIndex],
                        label = stringResource(
                            R.string.mancala_south_pit_accessibility,
                            boardIndex + 1,
                            state.seeds[boardIndex],
                        ),
                        highlighted = suggestedBoardIndex == boardIndex || computerBoardIndex == boardIndex,
                        enabled = enabled && MancalaBoardInput.actionForPit(state, boardIndex, true) != null,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            MancalaBoardInput.actionForPit(state, boardIndex, enabled)?.let { action ->
                                haptics.placement()
                                onAction(action)
                            }
                        },
                    )
                }
            }
        }
        StoreCell(
            count = state.seeds[MancalaRules.SOUTH_STORE],
            owner = mancalaStoreOwner(MancalaRules.SOUTH_STORE),
            description = stringResource(
                R.string.mancala_store_accessibility,
                stringResource(mancalaStoreOwnerResource(mancalaStoreOwner(MancalaRules.SOUTH_STORE))),
                state.seeds[MancalaRules.SOUTH_STORE],
            ),
            modifier = Modifier.weight(0.8f),
        )
    }
}

internal fun mancalaComputerPitBoardIndex(action: MancalaAction?): Int? = action?.let { 7 + it.pit }

internal enum class MancalaStoreOwner { YOU, COMPUTER }

internal fun mancalaStoreOwner(store: Int): MancalaStoreOwner = when (store) {
    MancalaRules.SOUTH_STORE -> MancalaStoreOwner.YOU
    MancalaRules.NORTH_STORE -> MancalaStoreOwner.COMPUTER
    else -> throw IllegalArgumentException("Unknown Mancala store")
}

private fun mancalaStoreOwnerResource(owner: MancalaStoreOwner): Int = when (owner) {
    MancalaStoreOwner.YOU -> R.string.mancala_store_you
    MancalaStoreOwner.COMPUTER -> R.string.mancala_store_computer
}

@Composable
private fun PitCell(
    count: Int,
    label: String,
    highlighted: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    val fill = if (highlighted) colors.accentSoft else colors.card
    Box(
        modifier = modifier
            .heightIn(min = Spacing.minTouchTarget)
            .background(fill, RoundedCornerShape(50))
            .border(BorderStroke(1.dp, colors.ink), RoundedCornerShape(50))
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        FittedBoardText(
            text = count.toString(),
            color = colors.ink,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun StoreCell(count: Int, owner: MancalaStoreOwner, description: String, modifier: Modifier) {
    val colors = WitgridTheme.colors
    Column(
        modifier = modifier
            .heightIn(min = Spacing.minTouchTarget * 2 + Spacing.xs)
            .background(colors.card, RoundedCornerShape(Spacing.sm))
            .border(BorderStroke(1.dp, colors.ink), RoundedCornerShape(Spacing.sm))
            .semantics { contentDescription = description }
            .padding(Spacing.xxs),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FittedBoardText(
            text = stringResource(mancalaStoreOwnerResource(owner)),
            color = colors.ink,
            style = MaterialTheme.typography.labelMedium,
        )
        FittedBoardText(
            text = count.toString(),
            color = colors.ink,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
    }
}
