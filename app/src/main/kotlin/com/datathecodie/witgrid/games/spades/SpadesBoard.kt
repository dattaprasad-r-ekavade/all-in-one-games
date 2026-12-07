package com.datathecodie.witgrid.games.spades

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.engine.spades.SpadesState
import com.datathecodie.witgrid.games.cards.cardMoveDurationMillis
import com.datathecodie.witgrid.games.cards.drawCardFace
import com.datathecodie.witgrid.games.cards.drawEmptySlot
import com.datathecodie.witgrid.games.klondike.rankLabelRes
import com.datathecodie.witgrid.games.klondike.suitLabelRes
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.components.WholeWordText
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun SpadesBoard(
    state: SpadesState,
    enabled: Boolean,
    suggestedAction: SpadesAction?,
    onAction: (SpadesAction) -> Unit,
    options: SpadesBoardOptions = LocalSpadesBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val legalActions = remember(state) { SpadesEngine.legalActions(state).toSet() }
    val canAct = enabled && state.turn == SpadesRules.HUMAN_SEAT &&
        SpadesEngine.outcome(state) == MatchOutcome.ONGOING
    val submit: (SpadesAction) -> Unit = { action ->
        if (canAct && action in legalActions) {
            haptics.placement()
            onAction(action)
        }
    }
    val isBidding = SpadesBoardInput.isBiddingPhase(state)
    val hand = remember(state.hands[SpadesRules.HUMAN_SEAT]) {
        SpadesBoardInput.displayedHand(state)
    }
    val playable = remember(state) {
        SpadesBoardInput.playableCards(state).toSet()
    }
    val bidActions = remember(state) {
        SpadesBoardInput.bidActions(state)
    }
    val scoreLine = stringResource(
        R.string.spades_score_line,
        state.teamScores[0],
        state.teamBags[0],
        state.teamScores[1],
        state.teamBags[1],
        SpadesRules.TARGET_SCORE,
    )
    val scoreDescription = stringResource(
        R.string.spades_score_line_accessibility,
        state.teamScores[0],
        state.teamBags[0],
        state.teamScores[1],
        state.teamBags[1],
        SpadesRules.TARGET_SCORE,
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val boundedHeight = constraints.hasBoundedHeight
        val layoutWidthDp = maxWidth.value
        val layoutHeightDp = if (boundedHeight) maxHeight.value else maxWidth.value * UNBOUNDED_HEIGHT_RATIO
        val metrics = remember(layoutWidthDp, layoutHeightDp, isBidding, hand.size, bidActions.size) {
            SpadesBoardLayout.calculate(
                availableWidthDp = layoutWidthDp,
                availableHeightDp = layoutHeightDp,
                isBidding = isBidding,
                handCardCount = hand.size,
                bidCount = bidActions.size.coerceAtLeast(1),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(metrics.boardPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionGapDp.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val scoreStyle = if (metrics.scoreRowHeightDp <= 20f) {
                MaterialTheme.typography.labelMedium
            } else {
                MaterialTheme.typography.labelLarge
            }
            // Only the table scrolls. Bids and the hand stay at the bottom, so the player's cards
            // are always visible on a short screen or with large text.
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionGapDp.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = metrics.scoreRowHeightDp.dp)
                        .testTag("spades-score-line")
                        .semantics(mergeDescendants = true) {
                            contentDescription = scoreDescription
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.spades_hand_number, state.handNumber + 1),
                        modifier = Modifier.weight(0.7f),
                        style = scoreStyle,
                        color = colors.mutedInk,
                    )
                    Text(
                        text = scoreLine,
                        modifier = Modifier.weight(1f),
                        style = scoreStyle,
                        color = colors.ink,
                        textAlign = TextAlign.End,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.seatGapDp.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.bids.forEachIndexed { seat, bid ->
                        val seatLabel = stringResource(SpadesBoardInput.seat(seat).stringResourceId)
                        val seatDescription = stringResource(R.string.spades_seat_accessibility, seat + 1)
                        val bidDescription = stringResource(R.string.spades_bid_accessibility, bid?.toString() ?: "-")
                        val tricksDescription = stringResource(R.string.spades_tricks_accessibility, state.tricksWon[seat])
                        Box(
                            modifier = Modifier
                                .width(metrics.seatWidthDp.dp)
                                .heightIn(min = metrics.seatHeightDp.dp)
                                .testTag("spades-seat-$seat")
                                .semantics {
                                    contentDescription = listOf(seatDescription, bidDescription, tricksDescription)
                                        .joinToString(", ")
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawEmptySlot(colors, suit = null, legalDest = seat == state.turn)
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                WholeWordText(
                                    text = seatLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink,
                                    textAlign = TextAlign.Center,
                                )
                                FittedBoardText(
                                    text = if (bid == null) {
                                        stringResource(R.string.spades_unbid_tricks_display, state.tricksWon[seat])
                                    } else {
                                        stringResource(R.string.spades_bid_tricks_display, bid, state.tricksWon[seat])
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink,
                                )
                            }
                        }
                    }
                }

                if (metrics.showTrickArea) {
                    val displayedTrick = SpadesBoardInput.displayedTrick(state)
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("spades-trick"),
                        horizontalArrangement = Arrangement.spacedBy(metrics.trickGapDp.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        (0 until SpadesRules.SEAT_COUNT).forEach { seat ->
                            val card = displayedTrick.firstOrNull { it.seat == seat }?.card
                            val seatLabel = stringResource(SpadesBoardInput.seat(seat).stringResourceId)
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .widthIn(min = metrics.trickCardWidthDp.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                FittedBoardText(
                                    text = seatLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink,
                                )
                                if (card == null) {
                                    Canvas(
                                        modifier = Modifier.size(
                                            width = metrics.trickCardWidthDp.dp,
                                            height = metrics.trickCardHeightDp.dp,
                                        ),
                                    ) {
                                        drawEmptySlot(colors, suit = null, legalDest = false)
                                    }
                                } else {
                                    SpadesCardFace(
                                        card = card,
                                        widthDp = metrics.trickCardWidthDp,
                                        heightDp = metrics.trickCardHeightDp,
                                        selected = false,
                                        hinted = false,
                                        enabled = false,
                                        options = options,
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (metrics.showBidControls) {
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("spades-bids"),
                    verticalArrangement = Arrangement.spacedBy(metrics.bidPromptGapDp.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.spades_bid_prompt),
                        modifier = Modifier.heightIn(min = metrics.bidPromptHeightDp.dp),
                        style = if (metrics.bidPromptHeightDp <= 18f) {
                            MaterialTheme.typography.labelMedium
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = colors.ink,
                    )
                    if (metrics.bidScrollable) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(metrics.bidGapDp.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            bidActions.forEach { action ->
                                BidButton(
                                    action = action,
                                    widthDp = metrics.bidButtonWidthDp,
                                    heightDp = metrics.bidButtonHeightDp,
                                    hinted = action == suggestedAction,
                                    enabled = canAct,
                                    options = options,
                                    onClick = { submit(action) },
                                )
                            }
                        }
                    } else {
                        val columns = ((bidActions.size + metrics.bidRows - 1) / metrics.bidRows).coerceAtLeast(1)
                        bidActions.chunked(columns).forEach { rowBids ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(metrics.bidGapDp.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                rowBids.forEach { action ->
                                    BidButton(
                                        action = action,
                                        widthDp = metrics.bidButtonWidthDp,
                                        heightDp = metrics.bidButtonHeightDp,
                                        hinted = action == suggestedAction,
                                        enabled = canAct,
                                        options = options,
                                        onClick = { submit(action) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (hand.isNotEmpty() && metrics.handColumns > 0) {
                val handRows = remember(hand, metrics.handColumns) {
                    hand.chunked(metrics.handColumns)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("spades-hand"),
                    verticalArrangement = Arrangement.spacedBy(metrics.handVerticalGapDp.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    handRows.forEach { rowCards ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(metrics.handHorizontalGapDp.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rowCards.forEach { card ->
                                val legal = !isBidding && card in playable
                                SpadesCardFace(
                                    card = card,
                                    widthDp = metrics.handCardWidthDp,
                                    heightDp = metrics.handCardHeightDp,
                                    selected = false,
                                    hinted = !isBidding && suggestedAction == SpadesAction.Play(card),
                                    enabled = canAct && legal,
                                    options = options,
                                    onClick = { SpadesBoardInput.actionForCard(state, card)?.let(submit) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpadesThumbnail(state: SpadesState, modifier: Modifier = Modifier) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val previewCard = (
        SpadesBoardInput.displayedTrick(state).lastOrNull()?.card
            ?: state.hands.firstOrNull()?.firstOrNull()
            ?: Card(1, Suit.SPADES, true)
        ).withFaceUp(true)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(32.dp, 44.dp)) {
            drawCardFace(previewCard, selected = false, legalDest = false, colors, textMeasurer)
        }
    }
}

@Composable
private fun BidButton(
    action: SpadesAction.Bid,
    widthDp: Float,
    heightDp: Float,
    hinted: Boolean,
    enabled: Boolean,
    options: SpadesBoardOptions,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    val description = stringResource(R.string.spades_bid_button_accessibility, action.tricks)
    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .animateContentSize(tween(cardMoveDurationMillis(options.reduceMotion)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawEmptySlot(colors, suit = null, legalDest = hinted && enabled)
        }
        FittedBoardText(action.tricks.toString(), MaterialTheme.typography.bodyLarge, color = colors.ink)
    }
}

@Composable
private fun SpadesCardFace(
    card: Card,
    widthDp: Float,
    heightDp: Float,
    selected: Boolean,
    hinted: Boolean,
    enabled: Boolean,
    options: SpadesBoardOptions,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val description = stringResource(
        R.string.klondike_card_accessibility,
        stringResource(rankLabelRes(card.rank)),
        stringResource(suitLabelRes(card.suit)),
    )
    Canvas(
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .animateContentSize(tween(cardMoveDurationMillis(options.reduceMotion)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
            },
    ) {
        drawCardFace(
            card = card,
            selected = selected || hinted,
            legalDest = enabled,
            colors = colors,
            textMeasurer = textMeasurer,
        )
    }
}

private const val UNBOUNDED_HEIGHT_RATIO = 1.25f
