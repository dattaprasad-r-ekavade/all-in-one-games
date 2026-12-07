package com.datathecodie.witgrid.games.freecell

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.games.cards.CardPileLayout
import com.datathecodie.witgrid.games.cards.CardPileMetrics
import com.datathecodie.witgrid.games.cards.CardRunFlight
import com.datathecodie.witgrid.games.cards.CardRunOverlay
import com.datathecodie.witgrid.games.cards.FlyCardRunToPile
import com.datathecodie.witgrid.games.cards.cardMoveDurationMillis
import com.datathecodie.witgrid.games.cards.cardIndicesDrawnDuringDrag
import com.datathecodie.witgrid.games.cards.cardRunDrag
import com.datathecodie.witgrid.games.cards.drawCardFace
import com.datathecodie.witgrid.games.cards.drawEmptySlot
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import androidx.compose.ui.tooling.preview.Preview

/** Pile animation length from the board option, not from the composition local's default. */
internal fun freeCellPileMotionMillis(reduceMotion: Boolean): Int = cardMoveDurationMillis(reduceMotion)

@Composable
fun FreeCellBoard(
    state: FreeCellState,
    onAction: (CardMove) -> Unit,
    onUndo: () -> Unit,
    options: FreeCellBoardOptions = LocalFreeCellBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selection by remember(state.puzzle.bankId, state.puzzle.seed) { mutableStateOf<FreeCellSelection?>(null) }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragOrigin by remember { mutableStateOf<Offset?>(null) }
    var returnFlight by remember { mutableStateOf<CardRunFlight?>(null) }
    var dragAccepted by remember { mutableStateOf(false) }
    var hiddenRun by remember { mutableStateOf<FreeCellSelection?>(null) }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(state.tableau, state.freeCells, state.foundations, state.moveCount) {
        selection = FreeCellBoardInput.activeSelection(state, selection)
        hiddenRun = null
    }

    val onHit: (FreeCellHit) -> Unit = { hit ->
        val result = FreeCellBoardInput.tap(state, selection, hit)
        selection = result.selection
        when (result.feedback) {
            FreeCellTapFeedback.SELECTED, FreeCellTapFeedback.DESELECTED -> haptics.mark()
            FreeCellTapFeedback.MOVED -> {
                haptics.placement()
                result.action?.let(onAction)
            }
            FreeCellTapFeedback.NONE -> Unit
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().freeCellUndoGesture(options.hapticsEnabled, onUndo),
        contentAlignment = Alignment.TopCenter,
    ) {
        val boardHeight = if (constraints.hasBoundedHeight) maxHeight.value else maxWidth.value * PORTRAIT_HEIGHT_RATIO
        val tallest = state.tableau.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val metrics = remember(maxWidth.value, boardHeight, tallest) {
            FreeCellBoardLayout.calculate(maxWidth.value, boardHeight, tallest)
        }
        val container = if (constraints.hasBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        val density = LocalDensity.current
        val dragAnchor = with(density) { Offset(metrics.cardWidthDp.dp.toPx() / 2f, metrics.cardHeightDp.dp.toPx() / 4f) }
        Box(modifier = container, contentAlignment = Alignment.TopCenter) {
            // Content-sized, so drag overlays (Column-local positions) share the Column's origin when the board is centred.
            Box {
                Column(
                    modifier = Modifier.cardRunDrag(
                        boardKey = state to metrics,
                        hitAt = { x, y, forDrop -> FreeCellBoardLayout.hitAt(x, y, state, metrics, forDrop) },
                        sourceAt = { hit -> FreeCellBoardInput.selectionAt(state, hit) },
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
                            FreeCellBoardInput.dragMove(state, source, destination)?.let { action ->
                                haptics.placement()
                                onAction(action)
                                selection = null
                                dragAccepted = true
                            }
                        },
                        onDragEnd = {
                            val source = selection
                            if (!dragAccepted && source != null && dragPosition != null) {
                                val cards = FreeCellBoardInput.cardsForSelection(state, source)
                                val origin = dragOrigin ?: dragPosition!!
                                returnFlight = CardRunFlight(cards, dragPosition!! - dragAnchor, origin - dragAnchor)
                            }
                            dragPosition = null
                            dragOrigin = null
                        },
                    ),
                    verticalArrangement = Arrangement.spacedBy(metrics.rowGapDp.dp),
                ) {
                    TopRow(state, selection, hiddenRun, metrics, colors, textMeasurer, onHit, options.reduceMotion)
                    TableauRow(state, selection, hiddenRun, metrics, colors, textMeasurer, onHit, { selection = it }, options.reduceMotion)
                }
                if (dragPosition != null) {
                    CardRunOverlay(
                        cards = FreeCellBoardInput.cardsForSelection(state, selection),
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
    state: FreeCellState,
    selection: FreeCellSelection?,
    hiddenRun: FreeCellSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (FreeCellHit) -> Unit,
    reduceMotion: Boolean,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp)) {
        for (index in state.freeCells.indices) {
            val pile = FreeCellPile.FreeCell(index)
            TopSlot(state, pile, selection, metrics, colors, textMeasurer, "freecell-cell-$index", onHit, reduceMotion) { legal ->
                val card = state.freeCells[index]
                if (card == null) drawEmptySlot(colors, null, legal)
                else if (hiddenRun == FreeCellSelection.FreeCell(index)) Unit
                else drawCardFace(card, selection == FreeCellSelection.FreeCell(index), legal, colors, textMeasurer)
            }
        }
        for (suit in Suit.entries) {
            val pile = FreeCellPile.Foundation(suit)
            TopSlot(state, pile, selection, metrics, colors, textMeasurer, "freecell-foundation-${suit.name.lowercase()}", onHit, reduceMotion) { legal ->
                val card = state.foundations[suit].orEmpty().lastOrNull()
                if (card == null) drawEmptySlot(colors, suit, legal)
                else drawCardFace(card, false, legal, colors, textMeasurer)
            }
        }
    }
}

@Composable
private fun TopSlot(
    state: FreeCellState,
    pile: FreeCellPile,
    selection: FreeCellSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    testTag: String,
    onHit: (FreeCellHit) -> Unit,
    reduceMotion: Boolean,
    draw: DrawScope.(legalDestination: Boolean) -> Unit,
) {
    val hit = FreeCellBoardInput.accessibilityHit(state, pile)
    val label = FreeCellBoardInput.pileLabel(state, pile, selection)
    val description = pileDescription(pile, label.topCard, label.selected)
    val legal = FreeCellBoardInput.isLegalDestination(state, selection, hit)
    val hintCell = when (pile) {
        is FreeCellPile.FreeCell -> Cell(pile.index)
        is FreeCellPile.Foundation -> Cell(4 + pile.suit.ordinal)
        is FreeCellPile.Tableau -> Cell(8 + pile.column)
    } in LocalBoardHighlightCells.current
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .testTag(testTag)
            .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)
            .animateContentSize(tween(freeCellPileMotionMillis(reduceMotion)))
            .semantics {
                role = Role.Button
                selected = label.selected
                contentDescription = description
                onClick {
                    onHit(hit)
                    true
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            draw(legal)
            if (hintCell) drawRoundRect(colors.accent, style = Stroke(3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
        }
    }
}

@Composable
private fun TableauRow(
    state: FreeCellState,
    selection: FreeCellSelection?,
    hiddenRun: FreeCellSelection?,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (FreeCellHit) -> Unit,
    onSelect: (FreeCellSelection) -> Unit,
    reduceMotion: Boolean,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp), verticalAlignment = Alignment.Top) {
        for (column in state.tableau.indices) {
            val pile = state.tableau[column]
            val geometry = CardPileLayout.columnGeometry(pile, metrics)
            val pileId = FreeCellPile.Tableau(column)
            val hit = FreeCellBoardInput.accessibilityHit(state, pileId)
            val label = FreeCellBoardInput.pileLabel(state, pileId, selection)
            val description = pileDescription(pileId, label.topCard, label.selected)
            val legal = FreeCellBoardInput.isLegalDestination(state, selection, FreeCellHit.Tableau(column, null))
            val hinted = Cell(8 + column) in LocalBoardHighlightCells.current
            val run = selection as? FreeCellSelection.Tableau
            val suffixActions = FreeCellBoardInput.legalSuffixes(pile).map { index ->
                val card = pile[index]
                val cardName = stringResource(
                    R.string.klondike_card_accessibility,
                    stringResource(rankLabelRes(card.rank)),
                    stringResource(suitLabelRes(card.suit)),
                )
                index to stringResource(R.string.freecell_select_suffix, cardName)
            }
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .testTag("freecell-column-$column")
                    .width(metrics.cardWidthDp.dp)
                    .height(geometry.columnHeightDp.dp)
                    .animateContentSize(tween(freeCellPileMotionMillis(reduceMotion)))
                    .semantics {
                        role = Role.Button
                        selected = label.selected
                        contentDescription = description
                        customActions = suffixActions.map { (index, actionLabel) ->
                            CustomAccessibilityAction(actionLabel) {
                                // Only selects: a tap could move the card that is already selected.
                                val source = FreeCellBoardInput.selectionAt(state, FreeCellHit.Tableau(column, index))
                                source?.let(onSelect) != null
                            }
                        }
                        onClick {
                            onHit(hit)
                            true
                        }
                    },
            ) {
                if (pile.isEmpty()) {
                    Canvas(Modifier.size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)) {
                        drawEmptySlot(colors, null, legal)
                        if (hinted) drawRoundRect(colors.accent, style = Stroke(3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
                    }
                } else {
                    val hiddenTableauRun = hiddenRun as? FreeCellSelection.Tableau
                    val draggedFrom = hiddenTableauRun?.takeIf { it.column == column }?.cardIndex
                    val drawnIndices = cardIndicesDrawnDuringDrag(pile.size, draggedFrom)
                    pile.forEachIndexed { index, card ->
                        if (index !in drawnIndices) return@forEachIndexed
                        val selected = run != null && run.column == column && index >= run.cardIndex
                        val isLegalCard = legal && index == pile.lastIndex
                        Canvas(
                            Modifier.offset(y = geometry.cardTopsDp[index].dp)
                                .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp),
                        ) {
                            drawCardFace(card, selected, isLegalCard, colors, textMeasurer)
                            if (hinted && index == pile.lastIndex) {
                                drawRoundRect(colors.accent, style = Stroke(3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun pileDescription(pile: FreeCellPile, card: Card?, selected: Boolean): String {
    val top = when {
        card == null -> stringResource(R.string.klondike_pile_empty)
        !card.faceUp -> stringResource(R.string.klondike_card_face_down)
        else -> stringResource(
            R.string.klondike_card_accessibility,
            stringResource(rankLabelRes(card.rank)),
            stringResource(suitLabelRes(card.suit)),
        )
    }
    val base = when (pile) {
        is FreeCellPile.FreeCell -> stringResource(R.string.freecell_cell_accessibility, pile.index + 1, top)
        is FreeCellPile.Foundation -> stringResource(
            foundationLabelRes(pile.suit),
            top,
        )
        is FreeCellPile.Tableau -> stringResource(R.string.freecell_column_accessibility, pile.column + 1, top)
    }
    return if (selected) stringResource(R.string.klondike_pile_selected_accessibility, base) else base
}

private fun rankLabelRes(rank: Int): Int = when (rank) {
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

private fun suitLabelRes(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.klondike_suit_clubs
    Suit.DIAMONDS -> R.string.klondike_suit_diamonds
    Suit.HEARTS -> R.string.klondike_suit_hearts
    Suit.SPADES -> R.string.klondike_suit_spades
}

private fun foundationLabelRes(suit: Suit): Int = when (suit) {
    Suit.CLUBS -> R.string.freecell_foundation_clubs_accessibility
    Suit.DIAMONDS -> R.string.freecell_foundation_diamonds_accessibility
    Suit.HEARTS -> R.string.freecell_foundation_hearts_accessibility
    Suit.SPADES -> R.string.freecell_foundation_spades_accessibility
}

@Composable
private fun Modifier.freeCellUndoGesture(hapticsEnabled: Boolean, onUndo: () -> Unit): Modifier {
    val haptics = rememberBoardHaptics(hapticsEnabled)
    val configuration = LocalViewConfiguration.current
    val latestOnUndo = rememberUpdatedState(onUndo)
    return pointerInput(haptics, configuration) {
        awaitEachGesture {
            val firstDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startTime = firstDown.uptimeMillis
            val starts = mutableMapOf(firstDown.id to firstDown.position)
            var multiTouch = false
            var moved = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val active = event.changes.filter { it.pressed }
                event.changes.forEach { change ->
                    val start = starts.getOrPut(change.id) { change.position }
                    if ((change.position - start).getDistance() > configuration.touchSlop) moved = true
                }
                if (active.size >= 2 && !moved) multiTouch = true
                if (multiTouch) event.changes.forEach(PointerInputChange::consume)
                if (active.isEmpty()) {
                    val endTime = event.changes.maxOfOrNull { it.uptimeMillis } ?: startTime
                    if (multiTouch && !moved && endTime - startTime <= configuration.longPressTimeoutMillis) {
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
private fun FreeCellBoardPreview() {
    WitgridTheme(darkTheme = false) {
        FreeCellBoard(previewState(), onAction = {}, onUndo = {}, modifier = Modifier.padding(Spacing.screenMargin))
    }
}

private fun previewState(): FreeCellState {
    val puzzle = FreeCellPuzzle("fc-preview", Pack.EASY, "d1", 1L)
    val dealt = FreeCellEngine.initialState(puzzle)
    return dealt.copy(freeCells = listOf(null, null, null, null))
}

private const val PORTRAIT_HEIGHT_RATIO = 1.7f
