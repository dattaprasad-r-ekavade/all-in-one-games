package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.board.drawFittedBoardText
import com.datathecodie.witgrid.ui.theme.NumberStyles

@Composable
fun CrazyEightsBoard(
    state: CrazyEightsState,
    enabled: Boolean,
    suggestedAction: CrazyEightsAction?,
    onAction: (CrazyEightsAction) -> Unit,
    options: CrazyEightsBoardOptions = LocalCrazyEightsBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var pendingWildCard by remember(state.moveCount, state.currentPlayer) { mutableStateOf<Int?>(null) }
    val presentation = remember(state, enabled, suggestedAction) {
        CrazyEightsBoardInput.presentation(state, enabled, suggestedAction)
    }
    val colors = WitgridTheme.colors
    val actionPainters = mapOf(
        ActionCard.COMET to rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_comet)),
        ActionCard.MIRROR to rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_mirror)),
        ActionCard.PRISM to rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_prism)),
    )
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val textMeasurer = rememberTextMeasurer()
    val humanTurn = presentation.humanTurn
    val activeSuitMarker = presentation.activeSuitMarker
    val calledSuit = stringResource(activeSuitMarker.discardSuitResourceId)
    val suggestedPlay = suggestedAction as? CrazyEightsAction.Play
    val pendingCard = state.hands[0].firstOrNull { it.id == (pendingWildCard ?: presentation.suggestedWildCardId) }
    val turnLabel = stringResource(
        if (presentation.currentPlayer == 0) R.string.crazyeights_turn_you else R.string.crazyeights_turn_player,
        presentation.currentPlayer + 1,
    )
    val directionLabel = stringResource(
        if (presentation.direction > 0) R.string.crazyeights_direction_clockwise else R.string.crazyeights_direction_counterclockwise,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.paper)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Only the opponents and the turn line scroll. The piles, the suit choice and the hand
        // stay at the bottom, so they are always visible on a short screen or with large text.
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (player in 1 until state.hands.size) {
                    OpponentHand(
                        cardCount = state.hands[player].size,
                        player = player,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                stringResource(R.string.crazyeights_turn_direction, turnLabel, directionLabel),
                modifier = Modifier.testTag("crazyeights-turn-direction"),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PileCard(
                    card = null,
                    label = if (CrazyEightsRules.stockWillPass(state)) {
                        stringResource(R.string.crazyeights_stock_pass)
                    } else {
                        stringResource(R.string.crazyeights_stock_draw, presentation.stockActionCount)
                    },
                    enabled = humanTurn && presentation.canDraw,
                    selected = suggestedAction == CrazyEightsAction.Draw,
                    testTag = "crazyeights-stock",
                    onTap = {
                        haptics.placement()
                        onAction(CrazyEightsAction.Draw)
                    },
                    textMeasurer = textMeasurer,
                    actionPainters = actionPainters,
                )
                Text(
                    if (CrazyEightsRules.stockWillPass(state)) {
                        stringResource(R.string.crazyeights_stock_pass)
                    } else {
                        stringResource(R.string.crazyeights_stock_action_draw, presentation.stockActionCount)
                    },
                    modifier = Modifier.testTag("crazyeights-stock-action"),
                    textAlign = TextAlign.Center,
                )
            }
            PileCard(
                card = state.discard.lastOrNull(),
                label = stringResource(
                    activeSuitMarker.discardTemplate,
                    presentation.discardCardLabel.resolve(),
                    calledSuit,
                ),
                enabled = false,
                selected = false,
                testTag = "crazyeights-discard",
                onTap = {},
                textMeasurer = textMeasurer,
                actionPainters = actionPainters,
            )
            ActiveSuitMarker(activeSuitMarker)
        }

        pendingCard?.let { card ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (suit in Suit.entries) {
                    SuitChoice(
                        suit = suit,
                        selected = suit == suggestedPlay?.chosenSuit,
                        enabled = humanTurn,
                        onTap = {
                            val action = CrazyEightsBoardInput.playAction(state, card.id, suit)
                            if (action != null) {
                                haptics.placement()
                                pendingWildCard = null
                                onAction(action)
                            }
                        },
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("crazyeights-hand"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (card in state.hands[0]) {
                val hinted = suggestedPlay?.cardId == card.id
                val playable = card.id in presentation.playableCardIds
                PileCard(
                    card = card,
                    label = crazyEightsCardDescription(card).resolve(),
                    enabled = humanTurn && playable,
                    selected = card.id == pendingWildCard || hinted,
                    testTag = "crazyeights-card-${card.id}",
                    onTap = {
                        if (card.isWild) {
                            pendingWildCard = if (pendingWildCard == card.id) null else card.id
                            haptics.mark()
                        } else {
                            CrazyEightsBoardInput.playAction(state, card.id)?.let {
                                haptics.placement()
                                onAction(it)
                            }
                        }
                    },
                    textMeasurer = textMeasurer,
                    actionPainters = actionPainters,
                    modifier = Modifier.width(62.dp).height(90.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveSuitMarker(marker: CrazyEightsActiveSuitMarker) {
    val label = marker.label.resolve()
    val colors = WitgridTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .testTag("crazyeights-active-suit")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(36.dp)) {
            val ink = if (marker.suit.isRed) colors.accent else colors.ink
            drawSuitGlyph(marker.suit, Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.34f, ink)
        }
    }
}

@Composable
private fun OpponentHand(cardCount: Int, player: Int, modifier: Modifier = Modifier) {
    val colors = WitgridTheme.colors
    val seatNumber = player + 1
    val description = stringResource(R.string.crazyeights_opponent_hand_accessibility, seatNumber, cardCount)
    val visibleLabel = stringResource(R.string.crazyeights_opponent_hand_count, seatNumber, cardCount)
    Column(
        modifier = modifier.semantics {
            contentDescription = description
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(cardCount.coerceAtMost(5)) {
                Canvas(Modifier.size(width = 22.dp, height = 32.dp).testTag("crazyeights-opponent-$player")) {
                    drawBack(colors.card, colors.mutedInk)
                }
            }
        }
        Text(
            visibleLabel,
            modifier = Modifier.testTag("crazyeights-opponent-count-$player"),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PileCard(
    card: CrazyEightsCard?,
    label: String,
    enabled: Boolean,
    selected: Boolean,
    testTag: String,
    onTap: () -> Unit,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    actionPainters: Map<ActionCard, Painter>,
    modifier: Modifier = Modifier.size(width = 62.dp, height = 90.dp),
) {
    val colors = WitgridTheme.colors
    val borderColor = if (selected) colors.accent else colors.cardEdge
    Box(
        modifier = modifier
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = label
                this.selected = selected
                onClick {
                    if (enabled) onTap()
                    enabled
                }
            }
            .clickable(enabled = enabled, onClick = onTap),
    ) {
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            if (card == null) {
                drawBack(colors.card, colors.mutedInk)
                drawRoundRect(borderColor, style = Stroke(1.5.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()))
            } else {
                drawCrazyCard(card, selected, colors.card, colors.ink, colors.cardEdge, colors.accent, textMeasurer, actionPainters)
            }
        }
    }
}

@Composable
private fun SuitChoice(suit: Suit, selected: Boolean, enabled: Boolean, onTap: () -> Unit) {
    val label = stringResource(crazyEightsSuitLabel(suit))
    val colors = WitgridTheme.colors
    Box(
        modifier = Modifier
            .size(SUIT_CHOICE_SIZE_DP.dp)
            .semantics {
                role = Role.Button
                contentDescription = label
                this.selected = selected
                onClick {
                    if (enabled) onTap()
                    enabled
                }
            }
            .clickable(enabled = enabled, onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(36.dp)) {
            drawCircle(if (selected) colors.accent else colors.cardEdge, style = Stroke(2.dp.toPx()))
            val ink = if (suit.isRed) colors.accent else colors.ink
            drawSuitGlyph(suit, Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.23f, ink)
        }
    }
}

internal const val SUIT_CHOICE_SIZE_DP = 48

@Composable
internal fun CrazyEightsStringSpec.resolve(): String {
    if (argumentResourceIds.isEmpty()) return stringResource(template)
    val arguments = Array<Any>(argumentResourceIds.size) { "" }
    for (index in argumentResourceIds.indices) {
        arguments[index] = stringResource(argumentResourceIds[index])
    }
    return stringResource(template, *arguments)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrazyCard(
    card: CrazyEightsCard,
    selected: Boolean,
    paper: Color,
    ink: Color,
    edge: Color,
    accent: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    actionPainters: Map<ActionCard, Painter>,
) {
    drawRoundRect(paper, cornerRadius = CornerRadius(5.dp.toPx()))
    val cardInk = if (card.suit?.isRed == true) accent else ink
    card.suit?.let { drawSuitGlyph(it, Offset(size.width * 0.76f, size.height * 0.75f), size.minDimension * 0.15f, cardInk) }
    val actionPainter = card.action?.let(actionPainters::get)
    if (actionPainter != null) {
        val side = size.minDimension * 0.39f
        translate(size.width * 0.5f - side / 2f, size.height * 0.28f - side / 2f) {
            with(actionPainter) { draw(Size(side, side), colorFilter = ColorFilter.tint(cardInk)) }
        }
    }
    if (card.action == ActionCard.TOLL || card.action == null) {
        val face = if (card.action == ActionCard.TOLL) "+2" else requireNotNull(card.rank).let {
            if (it == 1) "A" else if (it == 11) "J" else if (it == 12) "Q" else if (it == 13) "K" else it.toString()
        }
        val text = textMeasurer.measure(AnnotatedString(face), style = NumberStyles.cardFace.copy(color = cardInk), maxLines = 1)
        drawFittedBoardText(
            text,
            Rect(5.dp.toPx(), 4.dp.toPx(), size.width - 5.dp.toPx(), size.height * 0.5f),
            horizontalBias = 0f, verticalBias = 0f,
        )
    }
    drawRoundRect(if (selected) accent else edge, style = Stroke(if (selected) 2.5.dp.toPx() else 1.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBack(paper: Color, ink: Color) {
    drawRoundRect(paper, cornerRadius = CornerRadius(5.dp.toPx()))
    val inset = 5.dp.toPx()
    drawRoundRect(ink.copy(alpha = 0.22f), topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2), cornerRadius = CornerRadius(4.dp.toPx()))
    drawRoundRect(ink, style = Stroke(1.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSuitGlyph(
    suit: Suit,
    center: Offset,
    radius: Float,
    color: Color,
) {
    when (suit) {
        Suit.DIAMONDS -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius * 0.7f, center.y)
                lineTo(center.x, center.y + radius)
                lineTo(center.x - radius * 0.7f, center.y)
                close()
            }
            drawPath(path, color)
        }
        Suit.HEARTS -> {
            val path = Path().apply {
                val start = heartStart(center, radius)
                moveTo(start.x, start.y)
                for (curve in heartCurves(center, radius)) {
                    cubicTo(
                        curve.control1.x,
                        curve.control1.y,
                        curve.control2.x,
                        curve.control2.y,
                        curve.end.x,
                        curve.end.y,
                    )
                }
                close()
            }
            drawPath(path, color)
        }
        Suit.CLUBS -> {
            val lobe = clubLobeRadius(radius)
            for (lobeCenter in clubLobeCenters(center, radius)) {
                drawCircle(color, lobe, lobeCenter)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - radius * 0.12f, center.y + radius * 0.35f),
                size = Size(radius * 0.24f, radius * 0.55f),
                cornerRadius = CornerRadius(radius * 0.08f),
            )
        }
        Suit.SPADES -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius * 0.7f, center.y + radius * 0.4f)
                lineTo(center.x - radius * 0.7f, center.y + radius * 0.4f)
                close()
            }
            drawPath(path, color)
        }
    }
}
