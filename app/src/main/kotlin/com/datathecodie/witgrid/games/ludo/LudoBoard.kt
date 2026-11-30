package com.datathecodie.witgrid.games.ludo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoState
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
) {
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
        val tokenSize = cellWidth * 0.82f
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

                val center = cellSize * 7.5f
                drawCircle(colors.card, radius = cellSize * 2.35f, center = androidx.compose.ui.geometry.Offset(center, center))
                drawCircle(
                    colors.ink,
                    radius = cellSize * 2.35f,
                    center = androidx.compose.ui.geometry.Offset(center, center),
                    style = Stroke(width = 2.dp.toPx()),
                )
                state.pendingRoll?.let { roll ->
                    val pipRadius = cellSize * 0.22f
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

            for (player in 0..3) {
                for (token in 0..3) {
                    val tokenDescription = stringResource(R.string.ludo_token_accessibility, player + 1, token + 1)
                    val point = LudoBoardGeometry.tokenPosition(player, token, state.tokenProgress[player][token])
                    val isLegal = enabled && state.currentPlayer == player &&
                        state.pendingRoll != null && LudoAction.MoveToken(token) in
                        com.datathecodie.witgrid.engine.ludo.LudoEngine.legalActions(state)
                    val isSuggested = suggestedAction == LudoAction.MoveToken(token) && player == state.currentPlayer
                    val tokenColor = playerColors[player]
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * point.x - tokenSize / 2, y = cellWidth * point.y - tokenSize / 2)
                            .size(tokenSize)
                            .clip(CircleShape)
                            .background(if (isSuggested) colors.accent else tokenColor)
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
                        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                            drawCircle(colors.ink, style = Stroke(width = 1.5.dp.toPx()))
                            if (isSuggested) {
                                drawCircle(colors.onAccent, style = Stroke(width = 2.dp.toPx()))
                            }
                        }
                    }
                }
            }

            if (state.pendingRoll == null && enabled) {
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
                        val radius = size.minDimension * 0.07f
                        listOf(
                            androidx.compose.ui.geometry.Offset(size.width * 0.32f, size.height * 0.32f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.68f, size.height * 0.32f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.32f, size.height * 0.68f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.68f, size.height * 0.68f),
                        ).forEach { drawCircle(colors.onAccent, radius = radius, center = it) }
                    }
                }
            }
        }
    }
}
