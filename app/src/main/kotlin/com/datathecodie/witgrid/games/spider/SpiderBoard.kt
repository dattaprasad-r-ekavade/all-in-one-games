package com.datathecodie.witgrid.games.spider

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderState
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
import com.datathecodie.witgrid.games.klondike.foundationLabelRes
import com.datathecodie.witgrid.games.klondike.rankLabelRes
import com.datathecodie.witgrid.games.klondike.suitLabelRes
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun SpiderBoard(
    state: SpiderState,
    onAction: (SpiderAction) -> Unit,
    onUndo: () -> Unit,
    options: SpiderBoardOptions = LocalSpiderBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selection by remember(state.puzzle.bankId, state.puzzle.seed) { mutableStateOf<SpiderSelection?>(null) }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragOrigin by remember { mutableStateOf<Offset?>(null) }
    var returnFlight by remember { mutableStateOf<CardRunFlight?>(null) }
    var dragAccepted by remember { mutableStateOf(false) }
    var hiddenRun by remember { mutableStateOf<SpiderSelection?>(null) }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(state.tableau, state.stock, state.completedRuns, state.moveCount) {
        selection = SpiderBoardInput.activeSelection(state, selection)
        hiddenRun = null
    }

    val handleHit: (SpiderHit) -> Unit = { hit ->
        val result = SpiderBoardInput.tap(state, selection, hit)
        selection = result.selection
        when (result.feedback) {
            SpiderTapFeedback.SELECTED, SpiderTapFeedback.DESELECTED -> haptics.mark()
            SpiderTapFeedback.MOVED -> {
                haptics.placement()
                result.action?.let(onAction)
            }
            SpiderTapFeedback.NONE -> Unit
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().twoFingerUndoGesture(options.hapticsEnabled, onUndo),
        contentAlignment = Alignment.TopCenter,
    ) {
        val boundedHeight = constraints.hasBoundedHeight
        val boardHeightDp = if (boundedHeight) maxHeight.value else maxWidth.value * PORTRAIT_HEIGHT_RATIO
        val tallest = state.tableau.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        val metrics = remember(maxWidth.value, boardHeightDp, tallest) {
            SpiderBoardLayout.calculate(maxWidth.value, boardHeightDp, tallest)
        }
        val density = LocalDensity.current
        val dragAnchor = with(density) { Offset(metrics.cardWidthDp.dp.toPx() / 2f, metrics.cardHeightDp.dp.toPx() / 4f) }
        val boardModifier = if (boundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()

        Box(modifier = boardModifier, contentAlignment = Alignment.TopCenter) {
            // Content-sized, so drag overlays (Column-local positions) share the Column's origin when the board is centred.
            Box {
                Column(
                    modifier = Modifier.cardRunDrag(
                        boardKey = state to metrics,
                        hitAt = { x, y, forDrop -> SpiderBoardLayout.hitAt(x, y, state, metrics, forDrop) },
                        sourceAt = { hit -> SpiderBoardInput.selectionAt(state, hit) },
                        onTap = handleHit,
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
                            SpiderBoardInput.dragMove(state, source, destination)?.let { action ->
                                haptics.placement()
                                onAction(action)
                                selection = null
                                dragAccepted = true
                            }
                        },
                        onDragEnd = {
                            val source = selection
                            if (!dragAccepted && source != null && dragPosition != null) {
                                val cards = SpiderBoardInput.cardsForSelection(state, source)
                                val origin = dragOrigin ?: dragPosition!!
                                returnFlight = CardRunFlight(cards, dragPosition!! - dragAnchor, origin - dragAnchor)
                            }
                            dragPosition = null
                            dragOrigin = null
                        },
                    ),
                    verticalArrangement = Arrangement.spacedBy(metrics.rowGapDp.dp),
                ) {
                    SpiderTopRow(state, metrics, colors, textMeasurer, handleHit)
                    Row(horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp), verticalAlignment = Alignment.Top) {
                        state.tableau.forEachIndexed { column, pile ->
                            SpiderTableauColumn(
                                column = column,
                                state = state,
                                selection = selection,
                                dragging = hiddenRun != null,
                                metrics = metrics,
                                colors = colors,
                                textMeasurer = textMeasurer,
                                options = options,
                                onHit = handleHit,
                            )
                        }
                    }
                }
                if (dragPosition != null) {
                    CardRunOverlay(
                        cards = SpiderBoardInput.cardsForSelection(state, selection),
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
private fun SpiderTopRow(
    state: SpiderState,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    onHit: (SpiderHit) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(metrics.columnGapDp.dp)) {
        val stockTop = state.stock.lastOrNull()
        val stockDescription = if (stockTop == null) {
            stringResource(R.string.klondike_stock_accessibility, stringResource(R.string.klondike_pile_empty), 0)
        } else {
            stringResource(R.string.klondike_stock_accessibility, stringResource(R.string.klondike_card_face_down), state.stock.size)
        }
        Box(
            modifier = Modifier
                .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = stockDescription
                    onClick {
                        onHit(SpiderHit.Stock)
                        true
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (stockTop == null) drawEmptySlot(colors, suit = null, legalDest = false)
                else drawCardFace(stockTop, selected = false, legalDest = false, colors = colors, textMeasurer = textMeasurer)
            }
        }
        for (runIndex in 0 until TOTAL_COMPLETED_RUN_SLOTS) {
            val suit = state.completedRuns.getOrNull(runIndex)
            if (suit == null) {
                SpacerCardSlot(metrics)
            } else {
                val description = stringResource(
                    foundationLabelRes(suit),
                    stringResource(R.string.klondike_card_accessibility, stringResource(rankLabelRes(1)), stringResource(suitLabelRes(suit))),
                    0,
                )
                Box(
                    modifier = Modifier
                        .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)
                        .semantics {
                            contentDescription = description
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCardFace(Card(1, suit, faceUp = true), selected = false, legalDest = false, colors = colors, textMeasurer = textMeasurer)
                    }
                }
            }
        }
        SpacerCardSlot(metrics)
    }
}

@Composable
private fun SpacerCardSlot(metrics: CardPileMetrics) {
    androidx.compose.foundation.layout.Spacer(Modifier.size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp))
}

@Composable
private fun SpiderTableauColumn(
    column: Int,
    state: SpiderState,
    selection: SpiderSelection?,
    dragging: Boolean,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    options: SpiderBoardOptions,
    onHit: (SpiderHit) -> Unit,
) {
    val pile = state.tableau[column]
    val geometry = CardPileLayout.columnGeometry(pile, metrics)
    val label = SpiderBoardInput.columnLabel(state, column, selection)
    val top = when {
        label.topCard == null -> stringResource(R.string.klondike_pile_empty)
        !label.topCard.faceUp -> stringResource(R.string.klondike_card_face_down)
        else -> stringResource(
            R.string.klondike_card_accessibility,
            stringResource(rankLabelRes(label.topCard.rank)),
            stringResource(suitLabelRes(label.topCard.suit)),
        )
    }
    val description = stringResource(R.string.klondike_column_accessibility, column + 1, top, label.faceDownCount)
    val legalDestination = SpiderBoardInput.isLegalDestination(state, selection, SpiderHit.Tableau(column, null))
    val run = SpiderBoardInput.activeSelection(state, selection)
    val suffixActions = SpiderBoardInput.selectableRunBases(pile).map { index ->
        val cardName = stringResource(
            R.string.klondike_card_accessibility,
            stringResource(rankLabelRes(pile[index].rank)),
            stringResource(suitLabelRes(pile[index].suit)),
        )
        index to stringResource(R.string.freecell_select_suffix, cardName)
    }
    val hinted = Cell(column) in LocalBoardHighlightCells.current
    Box(
        modifier = Modifier
            .testTag("spider-column-$column")
            .width(metrics.cardWidthDp.dp)
            .height(geometry.columnHeightDp.dp)
            .animateContentSize(tween(cardMoveDurationMillis(options.reduceMotion)))
            .semantics {
                role = Role.Button
                selected = label.selected
                contentDescription = description
                customActions = suffixActions.map { (index, actionLabel) ->
                    CustomAccessibilityAction(actionLabel) {
                        onHit(SpiderHit.Tableau(column, index))
                        true
                    }
                }
                onClick {
                    onHit(SpiderBoardInput.accessibilityHit(state, column, selection))
                    true
                }
            },
    ) {
        if (pile.isEmpty()) {
            Canvas(Modifier.size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp)) {
                drawEmptySlot(colors, suit = null, legalDest = legalDestination)
                if (hinted) drawRoundRect(colors.accent, style = Stroke(width = 3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
            }
        } else {
            val draggedFrom = run?.takeIf { dragging && it.column == column }?.cardIndex
            val drawnIndices = cardIndicesDrawnDuringDrag(pile.size, draggedFrom)
            pile.forEachIndexed { index, card ->
                if (index !in drawnIndices) return@forEachIndexed
                val selected = run?.column == column && index >= run.cardIndex
                Canvas(
                    modifier = Modifier
                        .offset(y = geometry.cardTopsDp[index].dp)
                        .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp),
                ) {
                    drawCardFace(card, selected, legalDestination && index == pile.lastIndex, colors, textMeasurer)
                    if (hinted && index == pile.lastIndex) {
                        drawRoundRect(colors.accent, style = Stroke(width = 3.dp.toPx()), cornerRadius = CornerRadius(6.dp.toPx()))
                    }
                }
            }
        }
    }
}

private const val TOTAL_COMPLETED_RUN_SLOTS = 8
private const val PORTRAIT_HEIGHT_RATIO = 1.7f

@Composable
private fun Modifier.twoFingerUndoGesture(hapticsEnabled: Boolean, onUndo: () -> Unit): Modifier {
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
                    if ((change.position - start).getDistance() > viewConfiguration.touchSlop) moved = true
                }
                if (active.size >= 2 && !moved) sawMultiTouch = true
                if (sawMultiTouch) event.changes.forEach(PointerInputChange::consume)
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
