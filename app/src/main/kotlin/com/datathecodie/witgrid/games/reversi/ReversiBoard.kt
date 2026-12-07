package com.datathecodie.witgrid.games.reversi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiState
import com.datathecodie.witgrid.ui.board.LocalBoardViewportMode
import com.datathecodie.witgrid.ui.board.MIN_BOARD_CELL_SIZE
import com.datathecodie.witgrid.ui.board.PannableBoardViewport
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun ReversiBoard(
    state: ReversiState,
    enabled: Boolean,
    suggestedAction: ReversiAction?,
    onAction: (ReversiAction) -> Unit,
    options: ReversiBoardOptions = LocalReversiBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val enlarged = LocalBoardViewportMode.current.enlarged
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val legalCells = remember(state) {
        ReversiEngine.legalActions(state).filterIsInstance<ReversiAction.Place>().map { it.cell }.toSet()
    }
    val forcedPass = remember(state) { shouldShowReversiPass(state) }
    val isHumanTurn = state.currentPlayerId == HUMAN_PLAYER_ID
    val suggestedCell = (suggestedAction as? ReversiAction.Place)?.cell
    val passHinted = isReversiPassHinted(forcedPass, suggestedAction)

    // Disc counts live in the score pill above the board (UX8E).
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            val fitSide = maxWidth.coerceAtLeast(1.dp)
            val contentSide = if (enlarged) {
                maxOf(fitSide, MIN_BOARD_CELL_SIZE * BOARD_SIZE + (BOARD_SIZE - 1).dp)
            } else {
                fitSide
            }
            PannableBoardViewport(
                modifier = Modifier.fillMaxSize(),
                contentWidth = contentSide,
                contentHeight = contentSide,
                enabled = enlarged,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    repeat(BOARD_SIZE) { row ->
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            repeat(BOARD_SIZE) { column ->
                                val cell = row * BOARD_SIZE + column
                                val disc = state.board[cell]
                                val legal = enabled && isHumanTurn && cell in legalCells
                                val hinted = cell == suggestedCell
                                val contentLabel = when (reversiSquareContent(disc, legal)) {
                                    ReversiSquareContent.EMPTY -> stringResource(R.string.reversi_square_empty)
                                    ReversiSquareContent.LEGAL_MOVE -> stringResource(R.string.reversi_square_empty_legal_move)
                                    ReversiSquareContent.BLACK -> stringResource(R.string.reversi_square_black_disc)
                                    ReversiSquareContent.WHITE -> stringResource(R.string.reversi_square_white_disc)
                                }
                                val label = stringResource(
                                    R.string.reversi_square_accessibility,
                                    row + 1,
                                    column + 1,
                                    contentLabel,
                                )
                                val accessibleLabel = if (hinted) {
                                    stringResource(R.string.board_highlighted_cell_accessibility, label)
                                } else {
                                    label
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .semantics {
                                            contentDescription = accessibleLabel
                                            selected = hinted
                                        }
                                        .clickable(
                                            enabled = legal,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                        ) {
                                            haptics.placement()
                                            onAction(ReversiAction.Place(cell))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                        drawRect(reversiSquareColor(colors.isDark, colors.card))
                                        drawRect(colors.ink.copy(alpha = 0.58f), style = Stroke(1.dp.toPx()))
                                        if (disc != ReversiDisc.EMPTY) {
                                            drawCircle(
                                                color = reversiDiscColor(disc),
                                                radius = size.minDimension * 0.37f,
                                                style = if (disc == ReversiDisc.WHITE) {
                                                    Stroke(1.5.dp.toPx())
                                                } else {
                                                    Stroke(0.5.dp.toPx())
                                                },
                                            )
                                            drawCircle(reversiDiscColor(disc), radius = size.minDimension * 0.34f)
                                        } else if (legal) {
                                            drawCircle(colors.accent.copy(alpha = 0.82f), radius = size.minDimension * 0.1f)
                                        }
                                        if (hinted) {
                                            drawCircle(colors.accent, radius = size.minDimension * 0.44f, style = Stroke(2.dp.toPx()))
                                        }
                                        if (disc != ReversiDisc.EMPTY) {
                                            // An ink rim on both colours: in dark theme the ink is light, so a
                                            // black disc stays visible on the dark board.
                                            drawCircle(colors.ink, radius = size.minDimension * 0.34f, style = Stroke(1.5.dp.toPx()))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (forcedPass) {
                val passLabel = stringResource(R.string.reversi_pass)
                val accessiblePassLabel = if (passHinted) {
                    stringResource(R.string.board_highlighted_cell_accessibility, passLabel)
                } else {
                    passLabel
                }
                val passColors = reversiPassVisualColors(colors, passHinted)
                Button(
                    onClick = {
                        haptics.placement()
                        onAction(ReversiAction.Pass)
                    },
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = passColors.containerColor,
                        contentColor = passColors.contentColor,
                    ),
                    border = passColors.borderColor?.let { BorderStroke(3.dp, it) },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .semantics {
                            contentDescription = accessiblePassLabel
                            selected = passHinted
                        }
                        .testTag("reversi-pass"),
                ) {
                    Text(passLabel)
                }
            }
        }
    }
}

internal fun isReversiForcedPass(state: ReversiState): Boolean =
    ReversiEngine.legalActions(state) == listOf(ReversiAction.Pass)

internal fun shouldShowReversiPass(state: ReversiState): Boolean =
    state.currentPlayerId == HUMAN_PLAYER_ID && isReversiForcedPass(state)

internal fun isReversiPassHinted(forcedPass: Boolean, suggestedAction: ReversiAction?): Boolean =
    forcedPass && suggestedAction == ReversiAction.Pass

internal data class ReversiPassVisualColors(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color?,
)

internal fun reversiPassVisualColors(
    colors: WitgridColors,
    passHinted: Boolean,
): ReversiPassVisualColors = if (passHinted) {
    ReversiPassVisualColors(
        containerColor = colors.accentSoft,
        contentColor = colors.ink,
        borderColor = colors.accent,
    )
} else {
    ReversiPassVisualColors(
        containerColor = colors.accent,
        contentColor = colors.onAccent,
        borderColor = null,
    )
}

internal fun reversiSquareContent(disc: ReversiDisc, legal: Boolean): ReversiSquareContent = when {
    disc == ReversiDisc.BLACK -> ReversiSquareContent.BLACK
    disc == ReversiDisc.WHITE -> ReversiSquareContent.WHITE
    legal -> ReversiSquareContent.LEGAL_MOVE
    else -> ReversiSquareContent.EMPTY
}

internal enum class ReversiSquareContent {
    EMPTY,
    LEGAL_MOVE,
    BLACK,
    WHITE,
}

private const val BOARD_SIZE = 8
private const val HUMAN_PLAYER_ID = 0

internal data class ReversiDiscCounts(val you: Int, val computer: Int)

internal fun reversiDiscCounts(state: ReversiState): ReversiDiscCounts = ReversiDiscCounts(
    you = state.board.count { it == ReversiDisc.BLACK },
    computer = state.board.count { it == ReversiDisc.WHITE },
)

/** A green felt in dark theme, so a black disc does not merge with a near-black square. */
internal fun reversiSquareColor(isDark: Boolean, lightSquare: Color): Color =
    if (isDark) Color(0xFF2F5D48) else lightSquare

internal fun reversiDiscColor(disc: ReversiDisc): Color = when (disc) {
    ReversiDisc.BLACK -> Color(0xFF161616)
    ReversiDisc.WHITE -> Color(0xFFFFFEF8)
    ReversiDisc.EMPTY -> Color.Transparent
}
