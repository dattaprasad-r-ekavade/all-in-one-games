package com.datathecodie.witgrid.games.ludo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoEngine
import com.datathecodie.witgrid.engine.ludo.LudoState
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme

/** A code-drawn four-player track. The board reports actions; the match host owns the state. */
@Composable
fun LudoBoard(
    state: LudoState,
    enabled: Boolean,
    suggestedAction: LudoAction?,
    onAction: (LudoAction) -> Unit,
    options: LudoBoardOptions = LocalLudoBoardOptions.current,
    modifier: Modifier = Modifier,
    computerAction: LudoAction? = null,
) {
    val previousPlayer = remember(state.match) { mutableIntStateOf(state.currentPlayer) }
    val computerPlayer = previousPlayer.intValue
    SideEffect { previousPlayer.intValue = state.currentPlayer }
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val track = LudoBoardGeometry.track
    val playerColors = listOf(
        colors.regions[0].color,
        colors.regions[1].color,
        colors.regions[2].color,
        colors.regions[3].color,
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp),
    ) {
        val cellWidth = maxWidth / LudoBoardGeometry.GRID_SIZE
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val cellSize = size.width / LudoBoardGeometry.GRID_SIZE
                drawRect(colors.paper)
                drawRect(colors.ink, style = Stroke(width = 2.dp.toPx()))

                track.forEachIndexed { index, cell ->
                    val owner = LudoBoardGeometry.startOwner(index)
                    drawRoundRect(
                        color = if (owner == null) colors.card else playerColors[owner].copy(alpha = 0.24f),
                        topLeft = androidx.compose.ui.geometry.Offset(cell.x * cellSize, cell.y * cellSize),
                        size = androidx.compose.ui.geometry.Size(cellSize, cellSize),
                    )
                    if (index in LudoBoardGeometry.safeTrackIndices) {
                        drawCircle(
                            colors.accent,
                            radius = cellSize * SAFE_MARK_RADIUS,
                            center = androidx.compose.ui.geometry.Offset(
                                (cell.x + 0.5f) * cellSize,
                                (cell.y + 0.5f) * cellSize,
                            ),
                        )
                    }
                    drawRoundRect(
                        color = colors.mutedInk,
                        topLeft = androidx.compose.ui.geometry.Offset(cell.x * cellSize, cell.y * cellSize),
                        size = androidx.compose.ui.geometry.Size(cellSize, cellSize),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                for (player in 0..3) {
                    val homeLane = LudoBoardGeometry.homeLane(player)
                    homeLane.forEach { cell ->
                        drawRect(
                            color = playerColors[player].copy(alpha = 0.45f),
                            topLeft = androidx.compose.ui.geometry.Offset(cell.x * cellSize, cell.y * cellSize),
                            size = androidx.compose.ui.geometry.Size(cellSize, cellSize),
                        )
                    }
                    val yard = LudoBoardGeometry.yardBounds(player)
                    drawRoundRect(
                        color = playerColors[player].copy(alpha = 0.20f),
                        topLeft = androidx.compose.ui.geometry.Offset(yard.left * cellSize, yard.top * cellSize),
                        size = androidx.compose.ui.geometry.Size(yard.width * cellSize, yard.height * cellSize),
                    )
                    drawRoundRect(
                        color = playerColors[player],
                        topLeft = androidx.compose.ui.geometry.Offset(yard.left * cellSize, yard.top * cellSize),
                        size = androidx.compose.ui.geometry.Size(yard.width * cellSize, yard.height * cellSize),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                val center = cellSize * LudoBoardGeometry.DIE_CENTER
                drawCircle(colors.card, radius = cellSize * 2.35f, center = androidx.compose.ui.geometry.Offset(center, center))
                drawCircle(
                    colors.ink,
                    radius = cellSize * 2.35f,
                    center = androidx.compose.ui.geometry.Offset(center, center),
                    style = Stroke(width = 2.dp.toPx()),
                )
                state.pendingRoll?.let { roll ->
                    val pipRadius = cellSize * LudoBoardGeometry.DIE_PIP_RADIUS
                    LudoBoardGeometry.diePips(roll).forEach { pip ->
                        drawCircle(
                            colors.ink,
                            radius = pipRadius,
                            center = androidx.compose.ui.geometry.Offset(
                                center + pip.x * cellSize,
                                center + pip.y * cellSize,
                            ),
                        )
                    }
                }
            }

            val legalTokens = if (enabled && state.pendingRoll != null) {
                LudoEngine.legalActions(state)
                    .filterIsInstance<LudoAction.MoveToken>()
                    .map { it.token }
                    .toSet()
            } else {
                emptySet()
            }
            val tokenLayouts = orderLudoTokenLayoutsForDrawing(
                layouts = LudoBoardGeometry.layoutTokens(state.tokenProgress),
                currentPlayer = state.currentPlayer,
                legalTokens = legalTokens,
                suggestedAction = suggestedAction,
            )
            tokenLayouts.forEach { layout ->
                val player = layout.player
                val token = layout.token
                val progress = state.tokenProgress[player][token]
                val isLegal = player == state.currentPlayer && token in legalTokens
                val isComputerMove = computerAction == LudoAction.MoveToken(token) && player == computerPlayer
                val isSuggested = suggestedAction == LudoAction.MoveToken(token) && player == state.currentPlayer
                val locationDescription = ludoTokenLocationDescription(
                    LudoBoardGeometry.tokenLocation(player, progress),
                )
                val movementDescription = stringResource(
                    if (isLegal) R.string.ludo_token_movable else R.string.ludo_token_not_movable,
                )
                val tokenDescription = stringResource(
                    R.string.ludo_token_accessibility_with_location,
                    player + 1,
                    token + 1,
                    locationDescription,
                    movementDescription,
                )
                val tokenColor = playerColors[player]
                val tokenSize = cellWidth * layout.sizeFraction
                val touchSize = ludoTokenTouchSize(tokenSize)
                Box(
                    modifier = Modifier
                        .offset(
                            x = cellWidth * layout.point.x - touchSize / 2,
                            y = cellWidth * layout.point.y - touchSize / 2,
                        )
                        .size(touchSize)
                        .zIndex(
                            if (isComputerMove) 3f else ludoTokenDrawPriority(
                                layout,
                                state.currentPlayer,
                                legalTokens,
                                suggestedAction,
                            ).toFloat(),
                        )
                        .clip(CircleShape)
                        .clickable(enabled = isLegal) {
                            haptics.placement()
                            onAction(LudoAction.MoveToken(token))
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = tokenDescription
                        }
                        .testTag("ludo-token-$player-$token"),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .size(tokenSize)
                            .clip(CircleShape)
                            .background(if (isSuggested || isComputerMove) colors.accent else tokenColor),
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                            drawCircle(colors.ink, style = Stroke(width = 1.5.dp.toPx()))
                            if (isSuggested || isComputerMove) {
                                drawCircle(colors.onAccent, style = Stroke(width = 2.dp.toPx()))
                            }
                            if (isLegal) {
                                drawCircle(colors.accent, style = Stroke(width = 2.dp.toPx()))
                            }
                            drawLudoPlayerPattern(player, colors.ink)
                        }
                    }
                }
            }

            ludoDisplayedDieValue(state)?.let { roll ->
                val dieDescription = stringResource(R.string.ludo_die_value_accessibility, roll)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(cellWidth * 1.5f)
                        .zIndex(10f)
                        .background(colors.card, CircleShape)
                        .then(
                            if (computerAction == LudoAction.Roll) {
                                Modifier.border(2.dp, colors.ink, CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .semantics { contentDescription = dieDescription }
                        .testTag("ludo-die"),
                ) {
                    Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                        drawCircle(colors.ink, style = Stroke(width = 2.dp.toPx()))
                        LudoBoardGeometry.diePips(roll).forEach { pip ->
                            drawCircle(
                                colors.ink,
                                radius = size.minDimension * LudoBoardGeometry.DIE_PIP_RADIUS / DIE_FACE_WIDTH_IN_CELLS,
                                center = androidx.compose.ui.geometry.Offset(
                                    size.width * (0.5f + pip.x / DIE_FACE_WIDTH_IN_CELLS),
                                    size.height * (0.5f + pip.y / DIE_FACE_WIDTH_IN_CELLS),
                                ),
                            )
                        }
                    }
                }
            }

            if (shouldShowLudoRoll(state, enabled)) {
                val rollDescription = stringResource(R.string.ludo_roll_accessibility)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(cellWidth * 1.8f)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            haptics.mark()
                            onAction(LudoAction.Roll)
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = rollDescription
                        }
                        .testTag("ludo-roll"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                        drawRoundRect(colors.onAccent, style = Stroke(width = 2.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
private fun ludoTokenLocationDescription(location: LudoTokenLocation): String = when (location) {
    LudoTokenLocation.Yard -> stringResource(R.string.ludo_token_location_yard)
    is LudoTokenLocation.Track -> stringResource(R.string.ludo_token_location_track, location.square)
    is LudoTokenLocation.HomeLane -> stringResource(R.string.ludo_token_location_home_lane, location.step)
    LudoTokenLocation.Finished -> stringResource(R.string.ludo_token_location_finished)
}

internal fun shouldShowLudoRoll(state: LudoState, enabled: Boolean): Boolean =
    enabled && state.winner == null && state.pendingRoll == null

internal fun ludoTokenTouchSize(tokenSize: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    tokenSize.coerceAtLeast(48.dp)

internal fun ludoDisplayedDieValue(state: LudoState): Int? = state.pendingRoll ?: if (state.diceRollCount == 0) {
    null
} else {
    SplitMix64(
        state.match.seed xor ((state.diceRollCount - 1).toLong() * DICE_ROLL_MULTIPLIER),
    ).nextInt(DIE_SIDES) + 1
}

internal fun orderLudoTokenLayoutsForDrawing(
    layouts: List<LudoTokenLayout>,
    currentPlayer: Int,
    legalTokens: Set<Int>,
    suggestedAction: LudoAction?,
): List<LudoTokenLayout> = layouts.sortedBy { layout ->
    ludoTokenDrawPriority(layout, currentPlayer, legalTokens, suggestedAction)
}

private fun ludoTokenDrawPriority(
    layout: LudoTokenLayout,
    currentPlayer: Int,
    legalTokens: Set<Int>,
    suggestedAction: LudoAction?,
): Int = when {
    layout.player == currentPlayer && suggestedAction == LudoAction.MoveToken(layout.token) -> 2
    layout.player == currentPlayer && layout.token in legalTokens -> 1
    else -> 0
}

private fun DrawScope.drawLudoPlayerPattern(player: Int, color: androidx.compose.ui.graphics.Color) {
    val inset = size.minDimension * 0.2f
    val step = size.minDimension * 0.2f
    when (player) {
        0 -> for (index in 0..2) {
            val x = inset + index * step
            drawLine(color, androidx.compose.ui.geometry.Offset(x, inset), androidx.compose.ui.geometry.Offset(x, size.height - inset), 1.5.dp.toPx())
        }
        1 -> for (index in 0..2) {
            val y = inset + index * step
            drawLine(color, androidx.compose.ui.geometry.Offset(inset, y), androidx.compose.ui.geometry.Offset(size.width - inset, y), 1.5.dp.toPx())
        }
        2 -> for (index in -1..1) {
            val startX = inset + index * step
            drawLine(color, androidx.compose.ui.geometry.Offset(startX, size.height - inset), androidx.compose.ui.geometry.Offset(startX + size.height - inset * 2, inset), 1.5.dp.toPx())
        }
        else -> for (index in -1..1) {
            val startX = inset + index * step
            drawLine(color, androidx.compose.ui.geometry.Offset(startX, inset), androidx.compose.ui.geometry.Offset(startX + size.height - inset * 2, size.height - inset), 1.5.dp.toPx())
        }
    }
}

private const val DIE_SIDES = 6
private const val DIE_FACE_WIDTH_IN_CELLS = 1.5f
private const val SAFE_MARK_RADIUS = 0.12f
private const val DICE_ROLL_MULTIPLIER = -7046029254386353131L
