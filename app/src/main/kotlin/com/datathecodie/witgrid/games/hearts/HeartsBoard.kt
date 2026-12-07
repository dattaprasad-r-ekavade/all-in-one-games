package com.datathecodie.witgrid.games.hearts

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsRules
import com.datathecodie.witgrid.engine.hearts.HeartsState
import com.datathecodie.witgrid.games.cards.drawCardFace
import com.datathecodie.witgrid.games.cards.drawEmptySlot
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun HeartsBoard(
    state: HeartsState,
    enabled: Boolean,
    suggestedAction: HeartsAction?,
    onAction: (HeartsAction) -> Unit,
    options: HeartsBoardOptions = LocalHeartsBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selectedCards by remember(state.round, state.turn, state.phase) { mutableStateOf(emptyList<Card>()) }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val legalActions = remember(state) { HeartsRules.legalActions(state).toSet() }
    val playerHand = state.hands.firstOrNull().orEmpty()
    val isHumanTurn = enabled && state.turn == 0
    val passPrompt = when (HeartsBoardInput.passDirection(state.round)) {
        HeartsPassDirection.LEFT -> stringResource(R.string.hearts_pass_left)
        HeartsPassDirection.RIGHT -> stringResource(R.string.hearts_pass_right)
        HeartsPassDirection.ACROSS -> stringResource(R.string.hearts_pass_across)
        HeartsPassDirection.HOLD -> null
    }

    LaunchedEffect(state.round, state.turn, state.phase, enabled) {
        if (isHumanTurn && state.phase == HeartsPhase.PASSING && state.round % 4 == 3) {
            onAction(HeartsAction.Pass(emptyList()))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(if (options.reduceMotion) 0 else 180))
            .padding(Spacing.screenMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Only the table scrolls. The pass prompt and the hand stay at the bottom, so the
        // player's cards are always visible on a short screen or with large text.
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.hands.indices.filter { it != 0 }.forEach { player ->
                    OpponentPile(
                        cardCount = state.hands[player].size,
                        label = stringResource(HeartsBoardInput.seat(player).stringResourceId),
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HeartsBoardInput.displayedTrick(state).forEach { played ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayingCard(
                            card = played.card.withFaceUp(true),
                            selected = false,
                            highlighted = suggestedAction == HeartsAction.Play(played.card),
                            enabled = false,
                            description = stringResource(
                                R.string.cards_trick_card_accessibility,
                                stringResource(HeartsBoardInput.seat(played.playerId).stringResourceId),
                                cardDescription(played.card),
                            ),
                            onClick = {},
                        )
                        FittedBoardText(
                            text = stringResource(HeartsBoardInput.seat(played.playerId).stringResourceId),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.ink,
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                state.scores.forEachIndexed { player, score ->
                    ScoreChip(
                        label = stringResource(HeartsBoardInput.seat(player).stringResourceId),
                        score = score,
                    )
                }
            }
        }
        if (state.phase == HeartsPhase.PASSING && passPrompt != null) {
            Text(
                text = passPrompt,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier
                    .testTag("hearts-pass-direction")
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = passPrompt
                    },
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            playerHand.forEach { card ->
                val isSelected = card in selectedCards
                val isSuggested = suggestedAction == HeartsAction.Play(card) ||
                    (suggestedAction is HeartsAction.Pass && card in suggestedAction.cards)
                PlayingCard(
                    card = card.withFaceUp(true),
                    selected = isSelected,
                    highlighted = isSuggested,
                    enabled = isHumanTurn && when (state.phase) {
                        HeartsPhase.PASSING -> state.round % 4 != 3
                        HeartsPhase.PLAYING -> HeartsAction.Play(card) in legalActions
                        HeartsPhase.COMPLETE -> false
                    },
                    description = cardDescription(card),
                    onClick = {
                        if (state.phase == HeartsPhase.PASSING) {
                            selectedCards = HeartsBoardInput.toggleSelection(selectedCards, card)
                            haptics.mark()
                            if (selectedCards.size == HeartsRules.PASS_COUNT) {
                                onAction(HeartsAction.Pass(selectedCards.sortedWith(cardOrder)))
                                selectedCards = emptyList()
                                haptics.placement()
                            }
                        } else {
                            HeartsBoardInput.actionForCard(state, card, selectedCards)?.let(onAction)
                            haptics.placement()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayingCard(
    card: Card,
    selected: Boolean,
    highlighted: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    Canvas(
        modifier = Modifier
            .size(48.dp, 54.dp)
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = description
            }
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        drawCardFace(card, selected || highlighted, legalDest = false, colors, textMeasurer)
    }
}

@Composable
private fun OpponentPile(cardCount: Int, label: String) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val description = stringResource(R.string.hearts_pile_accessibility, label, cardCount)
    Canvas(
        modifier = Modifier
            .size(36.dp, 50.dp)
            .semantics { contentDescription = description },
    ) {
        drawEmptySlot(colors, suit = null, legalDest = false)
        if (cardCount > 0) drawCardFace(Card(1, Suit.SPADES, false), false, false, colors, textMeasurer)
    }
}

@Composable
private fun ScoreChip(label: String, score: Int) {
    val colors = WitgridTheme.colors
    val description = stringResource(R.string.hearts_score_accessibility, label, score)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = Spacing.minTouchTarget, minHeight = Spacing.minTouchTarget)
            .clearAndSetSemantics { contentDescription = description }
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.hearts_score_display, label, score),
            style = NumberStyles.score,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun HeartsThumbnail(state: HeartsState, modifier: Modifier) {
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val previewCard = (state.hands.firstOrNull()?.firstOrNull() ?: Card(1, Suit.HEARTS, true)).withFaceUp(true)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(32.dp, 44.dp)) {
            drawCardFace(previewCard, false, false, colors, textMeasurer)
        }
    }
}

private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })

@Composable
private fun cardDescription(card: Card): String = stringResource(
    R.string.hearts_card_accessibility,
    card.rankEnum.symbol,
    stringResource(
        when (card.suit) {
            Suit.CLUBS -> R.string.klondike_suit_clubs
            Suit.DIAMONDS -> R.string.klondike_suit_diamonds
            Suit.HEARTS -> R.string.klondike_suit_hearts
            Suit.SPADES -> R.string.klondike_suit_spades
        },
    ),
)
