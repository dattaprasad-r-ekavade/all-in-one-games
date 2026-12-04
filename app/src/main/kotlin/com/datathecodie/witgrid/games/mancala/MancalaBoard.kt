package com.datathecodie.witgrid.games.mancala

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.engine.mancala.MancalaState
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.style.sticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor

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
    // Arrivals are worked out during composition, not in an effect: an effect runs after the new counts are
    // already on screen, so the pits would show one frame of the previous move's hops first.
    var previousState by remember(state.match.seed) { mutableStateOf(state) }
    val sowArrivals = remember(state, options.reduceMotion) {
        val before = previousState
        val startingPit = (if (before.sideToMove == 0) 0..5 else 7..12)
            .firstOrNull { before.seeds[it] > 0 && state.seeds[it] == 0 }
        if (startingPit == null || options.reduceMotion) {
            emptyMap()
        } else {
            MancalaMotion.sowOrder(startingPit, before.sideToMove, before.seeds[startingPit])
                .withIndex()
                .filter { (_, pit) -> pit in 0..5 || pit in 7..12 }
                .filter { (_, pit) -> state.seeds[pit] > before.seeds[pit] }
                .associate { (index, pit) -> pit to index }
        }
    }
    SideEffect { previousState = state }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val topPits = (7..12).reversed()
    val bottomPits = (0..5).toList()
    val suggestedBoardIndex = suggestedAction?.let { action ->
        if (state.sideToMove == 0) action.pit else 7 + action.pit
    }
    val computerBoardIndex = mancalaComputerPitBoardIndex(computerAction)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paper)
            .verticalScroll(rememberScrollState())
            .padding(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            for (store in listOf(MancalaRules.NORTH_STORE, MancalaRules.SOUTH_STORE)) {
                val label = stringResource(mancalaStoreOwnerResource(mancalaStoreOwner(store)))
                val count = state.seeds[store]
                StoreCell(
                    count = count,
                    label = label,
                    description = stringResource(R.string.mancala_store_accessibility, label, count),
                    ownerColor = if (store == MancalaRules.SOUTH_STORE) colors.accent else colors.ink,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
                    ownerColor = if (boardIndex in 0..5) colors.accent else colors.ink,
                    arrivalHopIndex = sowArrivals[boardIndex],
                    reduceMotion = options.reduceMotion,
                    arrivalState = state.seeds,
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
                    ownerColor = if (boardIndex in 0..5) colors.accent else colors.ink,
                    arrivalHopIndex = sowArrivals[boardIndex],
                    reduceMotion = options.reduceMotion,
                    arrivalState = state.seeds,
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
    ownerColor: Color,
    arrivalHopIndex: Int?,
    reduceMotion: Boolean,
    arrivalState: List<Int>,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    val arrivalProgress = remember { Animatable(1f) }
    LaunchedEffect(arrivalHopIndex, arrivalState, reduceMotion) {
        if (arrivalHopIndex == null || reduceMotion) {
            arrivalProgress.snapTo(1f)
        } else {
            arrivalProgress.snapTo(0f)
            delay(MancalaMotion.hopOffsetMillis(arrivalHopIndex).toLong())
            arrivalProgress.animateTo(1f, tween(MancalaMotion.hopDurationMillis(false)))
        }
    }
    Box(
        modifier = modifier
            .heightIn(min = Spacing.minTouchTarget)
            .sticker(stickerColorsFor(if (highlighted) colors.accentSoft else ownerColor), cornerRadius = 50.dp, outlineWidth = 2.dp, lipHeight = 3.dp)
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.weight(1f).heightIn(min = 32.dp)) {
                drawPitStones(count, ownerColor, colors.ink, arrivalProgress.value)
            }
            FittedBoardText(
                text = count.toString(),
                color = colors.ink,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(0.75f),
            )
        }
    }
}

@Composable
private fun StoreCell(count: Int, label: String, description: String, ownerColor: Color, modifier: Modifier) {
    val colors = WitgridTheme.colors
    Column(
        modifier = modifier
            .heightIn(min = Spacing.minTouchTarget)
            .sticker(stickerColorsFor(ownerColor), cornerRadius = Spacing.sm, outlineWidth = 2.dp, lipHeight = 3.dp)
            .semantics { contentDescription = description }
            .padding(Spacing.xxs),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FittedBoardText(
            text = label,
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

private fun DrawScope.drawPitStones(count: Int, ownerColor: Color, ink: Color, arrivalProgress: Float) {
    val shown = count.coerceAtMost(12)
    val columns = 3
    val rows = (shown + columns - 1) / columns
    val radius = minOf(size.width / 10f, size.height / 10f).coerceAtLeast(1f)
    val palette = stickerColorsFor(ownerColor)
    val lip = palette.lip
    for (index in 0 until shown) {
        val column = index % columns
        val row = index / columns
        val center = Offset(
            size.width * (0.25f + column * 0.25f),
            size.height * (0.5f - (rows - 1) * radius * 0.8f) + row * radius * 1.6f,
        )
        drawCircle(ink.copy(alpha = 0.22f), radius * 1.15f, center + Offset(0f, radius * 0.35f))
        drawCircle(lip, radius, center + Offset(0f, radius * 0.2f))
        drawCircle(palette.fill, radius, center)
        drawCircle(ink, radius, center, style = androidx.compose.ui.graphics.drawscope.Stroke(radius * 0.22f))
        drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.22f, center - Offset(radius * 0.25f, radius * 0.25f))
    }
    if (arrivalProgress in 0f..0.999f) {
        val radius = minOf(size.width / 10f, size.height / 10f).coerceAtLeast(1f)
        val center = Offset(size.width * 0.5f, size.height * (0.15f + 0.35f * arrivalProgress))
        drawCircle(ink.copy(alpha = 0.2f * (1f - arrivalProgress)), radius * arrivalProgress, center + Offset(0f, radius * 0.3f))
        drawCircle(ownerColor.copy(alpha = 1f - arrivalProgress), radius * (1f - arrivalProgress * 0.35f), center)
    }
}
