package com.datathecodie.witgrid.games.klondike

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.klondike.CardMove
import com.datathecodie.witgrid.engine.klondike.KlondikePuzzle
import com.datathecodie.witgrid.engine.klondike.KlondikeRules
import com.datathecodie.witgrid.engine.klondike.KlondikeState
import com.datathecodie.witgrid.games.cards.cardMoveDurationMillis
import com.datathecodie.witgrid.games.cards.cardIndicesDrawnDuringDrag
import com.datathecodie.witgrid.games.cards.CardPileLayout
import com.datathecodie.witgrid.games.cards.CardPileMetrics
import com.datathecodie.witgrid.games.cards.CardRunFlight
import com.datathecodie.witgrid.games.cards.cardRunDrag
import com.datathecodie.witgrid.games.cards.CardRunOverlay
import com.datathecodie.witgrid.games.cards.FlyCardRunToPile
import com.datathecodie.witgrid.games.cards.drawCardFace
import com.datathecodie.witgrid.games.cards.drawEmptySlot
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun KlondikeBoard(
    state: KlondikeState,
    onAction: (CardMove) -> Unit,
    onUndo: () -> Unit,
    options: KlondikeBoardOptions = LocalKlondikeBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selection by remember(state.puzzle.bankId, state.puzzle.seed) { mutableStateOf<KlondikeSelection?>(null) }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragOrigin by remember { mutableStateOf<Offset?>(null) }
    var returnFlight by remember { mutableStateOf<CardRunFlight?>(null) }
    var dragAccepted by remember { mutableStateOf(false) }
    var hiddenRun by remember { mutableStateOf<KlondikeSelection?>(null) }

    // Undo, restart, and Continue replace the piles under the selection.
    LaunchedEffect(state.tableau, state.waste, state.foundations, state.stock, state.moveCount) {
        selection = KlondikeBoardInput.activeSelection(state, selection)
        hiddenRun = null
    }
    LaunchedEffect(state.tableau, state.waste, state.foundations, state.stock, state.moveCount, options.reduceMotion) {
        if (!KlondikeRules.isWon(state)) KlondikeBoardInput.autoCompleteMove(state)?.let(onAction)
    }

    val onHit: (KlondikeHit) -> Unit = { hit ->
        val result = KlondikeBoardInput.tap(state, selection, hit)
        selection = result.selection
        when (result.feedback) {
            KlondikeTapFeedback.SELECTED, KlondikeTapFeedback.DESELECTED -> haptics.mark()
            KlondikeTapFeedback.MOVED -> {
                haptics.placement()
                result.action?.let(onAction)
            }
            KlondikeTapFeedback.NONE -> Unit
        }
    }

    val container = modifier
        .fillMaxWidth()
        .twoFingerUndoGesture(hapticsEnabled = options.hapticsEnabled, onUndo = onUndo)

    BoxWithConstraints(modifier = container, contentAlignment = Alignment.TopCenter) {
        val boundedHeight = constraints.hasBoundedHeight
        val layoutWidthDp = maxWidth.value
        val layoutHeightDp = if (boundedHeight) maxHeight.value else maxWidth.value * PORTRAIT_HEIGHT_RATIO
        val tallest = state.tableau.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val metrics = remember(layoutWidthDp, layoutHeightDp, tallest) {
            KlondikeBoardLayout.calculate(layoutWidthDp, layoutHeightDp, tallest)
        }
        val boxModifier = if (boundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()

        val density = LocalDensity.current
        val dragAnchor = with(density) {
            Offset(metrics.cardWidthDp.dp.toPx() / 2f, metrics.cardHeightDp.dp.toPx() / 4f)
        }

        Box(modifier = boxModifier, contentAlignment = Alignment.TopCenter) {
            // Content-sized, so drag overlays (Column-local positions) share the Column's origin when the board is centred.
            Box {
                Column(
                    modifier = Modifier.cardRunDrag(
                        boardKey = state to metrics,
                        hitAt = { x, y, forDrop -> KlondikeBoardLayout.hitAt(x, y, state, metrics, forDrop) },
                        sourceAt = { hit -> KlondikeBoardInput.selectionAt(state, hit) },
                        onTap = onHit,
                        onDrag = { source, position ->
                            if (dragPosition == null) {
                                dragOrigin = position
                                dragAccepted = false
                            }
                            selection = source
                        hiddenRun = source
                            dragPosition = position
                        },
                        onDrop = { source, destination ->
                            KlondikeBoardInput.dragMove(state, source, destination)?.let { move ->
                                haptics.placement()
                                onAction(move)
                                selection = null
                                dragAccepted = true
                            }
                        },
                        onDragEnd = {
                            val source = selection
                            if (!dragAccepted && source != null && dragPosition != null) {
                                val cards = KlondikeBoardInput.cardsForSelection(state, source)
                                val origin = dragOrigin ?: dragPosition!!
                                returnFlight = CardRunFlight(cards, dragPosition!! - dragAnchor, origin - dragAnchor)
                            }
                            dragPosition = null
                            dragOrigin = null
                        },
                    ),
                    verticalArrangement = Arrangement.spacedBy(metrics.rowGapDp.dp),
                ) {
                    TopRow(
                        state = state,
                        selection = selection,
                        hiddenRun = hiddenRun,
                        metrics = metrics,
                        colors = colors,
                        textMeasurer = textMeasurer,
                        onHit = onHit,
                    )
                    TableauRow(
                        state = state,
                        selection = selection,
                        hiddenRun = hiddenRun,
                        metrics = metrics,
                        colors = colors,
                        textMeasurer = textMeasurer,
                        onHit = onHit,
                    )
                }
                if (dragPosition != null) {
                    CardRunOverlay(
                        cards = KlondikeBoardInput.cardsForSelection(state, selection),
                        topLeft = { (dragPosition ?: Offset.Zero) - dragAnchor },
                        metrics = metrics,
                        colors = colors,
                        textMeasurer = textMeasurer,
                        selected = true,
                    )
                }
                returnFlight?.let { flight ->
                    FlyCardRunToPile(flight, metrics, colors, textMeasurer, options.reduceMotion, durationMillis = 150) {
                        returnFlight = null
                        hiddenRun = null
                    }
                }
            }
        }
    }
}

@Composable
private fun TopRow(
    state: KlondikeState,
    selection: KlondikeSelection?,
    hiddenRun: KlondikeSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (KlondikeHit) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp)) {
        PileSlot(
            pile = KlondikePile.Stock,
            state = state,
            selection = selection,
            metrics = metrics,
            colors = colors,
            textMeasurer = textMeasurer,
            testTag = "klondike-stock",
            onHit = onHit,
        ) { legalDest ->
            val top = state.stock.lastOrNull()
            if (top == null) {
                drawEmptySlot(colors, suit = null, legalDest = legalDest, recycle = KlondikeBoardInput.shouldShowRecycle(state))
            } else {
                drawCardFace(top, selected = false, legalDest = legalDest, colors = colors, textMeasurer = textMeasurer)
            }
        }
        PileSlot(
            pile = KlondikePile.Waste,
            state = state,
            selection = selection,
            metrics = metrics,
            colors = colors,
            textMeasurer = textMeasurer,
            testTag = "klondike-waste",
            onHit = onHit,
        ) { legalDest ->
            val top = state.waste.lastOrNull()
            val selectedWaste = selection is KlondikeSelection.Waste
            if (top == null) {
                drawEmptySlot(colors, suit = null, legalDest = legalDest)
            } else {
                if (hiddenRun != KlondikeSelection.Waste) drawCardFace(top, selectedWaste, legalDest, colors, textMeasurer)
            }
        }
        Spacer(modifier = Modifier.size(width = metrics.cardWidthDp.dp, height = metrics.cardHeightDp.dp))
        for (suit in Suit.entries) {
            PileSlot(
                pile = KlondikePile.Foundation(suit),
                state = state,
                selection = selection,
                metrics = metrics,
                colors = colors,
                textMeasurer = textMeasurer,
                testTag = "klondike-foundation-${suit.name.lowercase()}",
                onHit = onHit,
            ) { legalDest ->
                val top = state.foundations[suit].orEmpty().lastOrNull()
                val selectedSuit = selection is KlondikeSelection.Foundation && selection.suit == suit
                if (top == null) {
                    drawEmptySlot(colors, suit = suit, legalDest = legalDest)
                } else {
                    drawCardFace(top, selectedSuit, legalDest, colors, textMeasurer)
                }
            }
        }
    }
}

@Composable
private fun TableauRow(
    state: KlondikeState,
    selection: KlondikeSelection?,
    hiddenRun: KlondikeSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (KlondikeHit) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp),
        verticalAlignment = Alignment.Top,
    ) {
        for (column in 0 until KlondikeBoardLayout.COLUMN_COUNT) {
            TableauColumn(
                column = column,
                state = state,
                selection = selection,
                hiddenRun = hiddenRun,
                metrics = metrics,
                colors = colors,
                textMeasurer = textMeasurer,
                onHit = onHit,
            )
        }
    }
}

@Composable
private fun PileSlot(
    pile: KlondikePile,
    state: KlondikeState,
    selection: KlondikeSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    testTag: String,
    onHit: (KlondikeHit) -> Unit,
    draw: DrawScope.(legalDest: Boolean) -> Unit,
) {
    val isHinted = klondikePileHighlightIndex(pile)?.let { Cell(it) in LocalBoardHighlightCells.current } == true
    val description = describePile(state, pile, selection)
    val label = KlondikeBoardInput.pileLabel(state, pile, selection)
    val legalDest = KlondikeBoardInput.isLegalDestination(state, selection, KlondikeBoardInput.accessibilityHit(state, pile))
    Box(
        modifier = Modifier
            .testTag(testTag)
            .size(width = metrics.cardWidthDp.dp, height = metrics.cardHeightDp.dp)
            .animateContentSize(animationSpec = tween(cardMoveDurationMillis(LocalKlondikeBoardOptions.current.reduceMotion)))
            .semantics {
                role = Role.Button
                selected = label.selected
                contentDescription = description
                onClick {
                    onHit(KlondikeBoardInput.accessibilityHit(state, pile))
                    true
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            draw(legalDest)
            if (isHinted) {
                drawRoundRect(colors.accent, style = Stroke(width = 3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
            }
        }
    }
}

@Composable
private fun TableauColumn(
    column: Int,
    state: KlondikeState,
    selection: KlondikeSelection?,
    hiddenRun: KlondikeSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (KlondikeHit) -> Unit,
) {
    val isHinted = Cell(7 + column) in LocalBoardHighlightCells.current
    val pile = state.tableau[column]
    val geometry = CardPileLayout.columnGeometry(pile, metrics)
    val pileId = KlondikePile.Tableau(column)
    val description = describePile(state, pileId, selection)
    val label = KlondikeBoardInput.pileLabel(state, pileId, selection)
    val legalDest = KlondikeBoardInput.isLegalDestination(
        state,
        selection,
        KlondikeHit.Tableau(column, null),
    )
    val run = selection as? KlondikeSelection.Tableau
    Box(
        modifier = Modifier
            .testTag("klondike-column-$column")
            .width(metrics.cardWidthDp.dp)
            .height(geometry.columnHeightDp.dp)
            .animateContentSize(animationSpec = tween(cardMoveDurationMillis(LocalKlondikeBoardOptions.current.reduceMotion)))
            .semantics {
                role = Role.Button
                selected = label.selected
                contentDescription = description
                onClick {
                    onHit(KlondikeBoardInput.accessibilityHit(state, pileId))
                    true
                }
            },
    ) {
        if (pile.isEmpty()) {
            Canvas(modifier = Modifier.size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)) {
                drawEmptySlot(colors, suit = null, legalDest = legalDest)
                if (isHinted) drawRoundRect(colors.accent, style = Stroke(width = 3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
            }
        } else {
            val hiddenTableauRun = hiddenRun as? KlondikeSelection.Tableau
            val draggedFrom = hiddenTableauRun?.takeIf { it.column == column }?.cardIndex
            val drawnIndices = cardIndicesDrawnDuringDrag(pile.size, draggedFrom)
            pile.forEachIndexed { index, card ->
                if (index !in drawnIndices) return@forEachIndexed
                val inRun = run != null && run.column == column && index >= run.cardIndex
                val showDest = legalDest && index == pile.lastIndex
                Canvas(
                    modifier = Modifier
                        .offset(y = geometry.cardTopsDp[index].dp)
                        .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp),
                ) {
                    drawCardFace(card, selected = inRun, legalDest = showDest, colors = colors, textMeasurer = textMeasurer)
                }
            }
        }
    }
}

@Composable
private fun describePile(state: KlondikeState, pile: KlondikePile, selection: KlondikeSelection?): String {
    val label = KlondikeBoardInput.pileLabel(state, pile, selection)
    val top = describeTop(label.topCard)
    val base = when (pile) {
        KlondikePile.Stock -> stringResource(R.string.klondike_stock_accessibility, top, label.faceDownCount)
        KlondikePile.Waste -> stringResource(R.string.klondike_waste_accessibility, top, label.faceDownCount)
        is KlondikePile.Foundation -> stringResource(foundationLabelRes(pile.suit), top, label.faceDownCount)
        is KlondikePile.Tableau -> stringResource(
            R.string.klondike_column_accessibility,
            pile.column + 1,
            top,
            label.faceDownCount,
        )
    }
    return if (label.selected) stringResource(R.string.klondike_pile_selected_accessibility, base) else base
}

@Composable
private fun describeTop(card: Card?): String = when (val speech = KlondikeBoardInput.topCardSpeech(card)) {
    KlondikeTopSpeech.Empty -> stringResource(R.string.klondike_pile_empty)
    KlondikeTopSpeech.FaceDown -> stringResource(R.string.klondike_card_face_down)
    is KlondikeTopSpeech.FaceUp -> stringResource(
        R.string.klondike_card_accessibility,
        stringResource(rankLabelRes(speech.card.rank)),
        stringResource(suitLabelRes(speech.card.suit)),
    )
}

internal fun foundationLabelRes(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.klondike_foundation_clubs_accessibility
    Suit.DIAMONDS -> R.string.klondike_foundation_diamonds_accessibility
    Suit.HEARTS -> R.string.klondike_foundation_hearts_accessibility
    Suit.SPADES -> R.string.klondike_foundation_spades_accessibility
}

internal fun suitLabelRes(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.klondike_suit_clubs
    Suit.DIAMONDS -> R.string.klondike_suit_diamonds
    Suit.HEARTS -> R.string.klondike_suit_hearts
    Suit.SPADES -> R.string.klondike_suit_spades
}

internal fun rankLabelRes(rank: Int): Int = when (rank) {
    1 -> R.string.klondike_rank_ace
    2 -> R.string.klondike_rank_2
    3 -> R.string.klondike_rank_3
    4 -> R.string.klondike_rank_4
    5 -> R.string.klondike_rank_5
    6 -> R.string.klondike_rank_6
    7 -> R.string.klondike_rank_7
    8 -> R.string.klondike_rank_8
    9 -> R.string.klondike_rank_9
    10 -> R.string.klondike_rank_10
    11 -> R.string.klondike_rank_jack
    12 -> R.string.klondike_rank_queen
    13 -> R.string.klondike_rank_king
    else -> throw IllegalArgumentException("Rank must be 1..13, got $rank")
}

@Composable
private fun Modifier.twoFingerUndoGesture(
    hapticsEnabled: Boolean,
    onUndo: () -> Unit,
): Modifier {
    val haptics = rememberBoardHaptics(hapticsEnabled)
    val viewConfiguration = LocalViewConfiguration.current
    val latestOnUndo = rememberUpdatedState(onUndo)

    return pointerInput(haptics, viewConfiguration) {
        awaitEachGesture {
            val firstDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downTime = firstDown.uptimeMillis
            val initialPositions = mutableMapOf(firstDown.id to firstDown.position)
            var sawMultiTouch = false
            var moved = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val active = event.changes.filter { it.pressed }
                event.changes.forEach { change ->
                    val start = initialPositions.getOrPut(change.id) { change.position }
                    if ((change.position - start).getDistance() > viewConfiguration.touchSlop) {
                        moved = true
                    }
                }
                if (active.size >= 2 && !moved) {
                    sawMultiTouch = true
                }
                if (sawMultiTouch) {
                    event.changes.forEach(PointerInputChange::consume)
                }
                if (active.isEmpty()) {
                    val elapsed = (event.changes.maxOfOrNull { it.uptimeMillis } ?: downTime) - downTime
                    if (sawMultiTouch && !moved && elapsed <= viewConfiguration.longPressTimeoutMillis) {
                        haptics.undo()
                        latestOnUndo.value()
                    }
                    break
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun KlondikeBoardPreview() {
    WitgridTheme(darkTheme = false) {
        KlondikeBoard(
            state = previewState(),
            onAction = {},
            onUndo = {},
            modifier = Modifier.padding(Spacing.screenMargin),
        )
    }
}

private fun previewState(): KlondikeState {
    fun card(rank: Int, suit: Suit, faceUp: Boolean = true) = Card(rank, suit, faceUp)
    val foundations = Suit.entries.associateWith { emptyList<Card>() }.toMutableMap()
    foundations[Suit.HEARTS] = listOf(card(1, Suit.HEARTS))
    return KlondikeState(
        puzzle = KlondikePuzzle(bankId = "kl-preview", pack = Pack.EASY, difficulty = "d1", seed = 1L),
        tableau = listOf(
            listOf(card(13, Suit.SPADES, false), card(12, Suit.HEARTS), card(11, Suit.CLUBS)),
            listOf(card(1, Suit.DIAMONDS)),
            listOf(card(5, Suit.CLUBS, false), card(4, Suit.HEARTS)),
            emptyList(),
            listOf(card(9, Suit.SPADES)),
            listOf(card(7, Suit.DIAMONDS, false), card(6, Suit.CLUBS)),
            listOf(card(3, Suit.HEARTS)),
        ),
        foundations = foundations,
        stock = listOf(card(2, Suit.CLUBS, false), card(8, Suit.SPADES, false)),
        waste = listOf(card(9, Suit.HEARTS)),
    )
}

private const val PORTRAIT_HEIGHT_RATIO = 1.7f

/** Hint-highlight cell for a pile; the stock is never hinted, and a negative Cell would crash (FIX5). */
internal fun klondikePileHighlightIndex(pile: KlondikePile): Int? = when (pile) {
    KlondikePile.Stock -> null
    KlondikePile.Waste -> 1
    is KlondikePile.Foundation -> 3
    is KlondikePile.Tableau -> 7 + pile.column
}
