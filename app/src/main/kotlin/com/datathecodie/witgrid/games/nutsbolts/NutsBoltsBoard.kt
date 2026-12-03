package com.datathecodie.witgrid.games.nutsbolts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor

@Composable
fun NutsBoltsBoard(
    state: NutsBoltsState,
    onAction: (NutsBoltsAction) -> Unit,
    onUndo: () -> Unit,
    options: NutsBoltsBoardOptions = LocalNutsBoltsBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selectedBolt by remember(state.puzzle.bankId) { mutableStateOf<Int?>(null) }
    var pendingMove by remember(state.puzzle.bankId) { mutableStateOf<PendingBoltMove?>(null) }
    val transferProgress = remember(state.puzzle.bankId) { Animatable(1f) }
    val shakeProgress = remember(state.puzzle.bankId) { Animatable(0f) }
    var shakeBolt by remember(state.puzzle.bankId) { mutableStateOf<Int?>(null) }
    var shakeToken by remember(state.puzzle.bankId) { mutableStateOf(0) }
    val shineProgress = remember(state.puzzle.bankId) { Animatable(1f) }
    val latestOnAction = rememberUpdatedState(onAction)
    val latestState = rememberUpdatedState(state)
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val highlightedBolts = LocalBoardHighlightCells.current.map { it.index }.toSet()

    LaunchedEffect(state.bolts) {
        val current = selectedBolt
        if (current != null && (current !in state.bolts.indices || state.bolts[current].isEmpty())) {
            selectedBolt = null
        }
    }
    LaunchedEffect(pendingMove, state.bolts, options.reduceMotion) {
        val move = pendingMove ?: return@LaunchedEffect
        // Undo (or any other board change) during the flight cancels the transfer.
        if (!NutsBoltsBoardInput.transferStillValid(move.startBolts, latestState.value, move.action)) {
            pendingMove = null
            return@LaunchedEffect
        }
        if (!options.reduceMotion) {
            transferProgress.snapTo(0f)
            transferProgress.animateTo(1f, tween(NutsBoltsMotion.transferDurationMillis(reduceMotion = false), easing = NutsBoltsMotion.landingEasing()))
        }
        if (!NutsBoltsBoardInput.transferStillValid(move.startBolts, latestState.value, move.action)) {
            pendingMove = null
            return@LaunchedEffect
        }
        latestOnAction.value(move.action)
        pendingMove = null
    }
    LaunchedEffect(shakeToken, options.reduceMotion) {
        if (shakeToken == 0 || options.reduceMotion) return@LaunchedEffect
        shakeProgress.snapTo(0f)
        shakeProgress.animateTo(
            1f,
            keyframes {
                durationMillis = NutsBoltsMotion.shakeDurationMillis(reduceMotion = false)
                0f at 0
                1f at 24
                -1f at 48
                1f at 72
                -1f at 96
                1f at 120
                -1f at 144
                0f at 200
            },
        )
        shakeBolt = null
    }
    LaunchedEffect(state.bolts, options.reduceMotion) {
        val hasCompletedBolt = state.bolts.any { bolt ->
            bolt.size == NutsBoltsRules.capacityFor(state.puzzle.pack) && bolt.distinct().size == 1
        }
        if (hasCompletedBolt && !options.reduceMotion) {
            shineProgress.snapTo(0f)
            shineProgress.animateTo(1f, tween(NutsBoltsMotion.shineDurationMillis(reduceMotion = false)))
        } else {
            shineProgress.snapTo(1f)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().twoFingerUndoGesture(options.hapticsEnabled, onUndo),
        contentAlignment = Alignment.Center,
    ) {
        val boundedHeight = constraints.hasBoundedHeight
        val layoutWidth = maxWidth.value
        val layoutHeight = if (boundedHeight) maxHeight.value else maxWidth.value
        val metrics = remember(state.bolts.size, layoutWidth, layoutHeight) {
            NutsBoltsBoardLayout.calculate(state.bolts.size, layoutWidth, layoutHeight)
        }
        val boardModifier = if (boundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(1f)
        Box(modifier = boardModifier, contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.verticalGapDp.dp),
            ) {
                metrics.rows.forEach { rowIndices ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(metrics.horizontalGapDp.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        rowIndices.forEach { boltIndex ->
                            val bolt = state.bolts[boltIndex]
                            BoltItem(
                                boltIndex = boltIndex,
                                bolt = bolt,
                                capacity = NutsBoltsRules.capacityFor(state.puzzle.pack),
                                isSelected = selectedBolt == boltIndex,
                                selectionLiftDp = metrics.selectionLiftDp,
                                shakeNutLift = shakeBolt == boltIndex && !options.reduceMotion,
                                shakeOffset = if (shakeBolt == boltIndex && !options.reduceMotion) shakeProgress.value else 0f,
                                isHinted = boltIndex in highlightedBolts,
                                isLegalDestination = NutsBoltsBoardInput.isLegalDestination(state, selectedBolt, boltIndex),
                                movingUnits = pendingMove?.takeIf { it.action.from == boltIndex }?.unitCount ?: 0,
                                shineProgress = shineProgress.value,
                                metrics = metrics,
                                reduceMotion = options.reduceMotion,
                                colors = colors,
                                onClick = {
                                    if (pendingMove != null) return@BoltItem
                                    val result = NutsBoltsBoardInput.tapBolt(state, selectedBolt, boltIndex)
                                    if (selectedBolt != null && result.feedback == BoltTapFeedback.SELECTED && result.selectedBolt != selectedBolt) {
                                        shakeBolt = selectedBolt
                                        shakeToken += 1
                                    }
                                    selectedBolt = result.selectedBolt
                                    when (result.feedback) {
                                        BoltTapFeedback.SELECTED, BoltTapFeedback.DESELECTED -> haptics.mark()
                                        BoltTapFeedback.MOVED -> {
                                            haptics.placement()
                                            result.action?.let { action ->
                                                pendingMove = PendingBoltMove(
                                                    action = action,
                                                    startBolts = state.bolts,
                                                    unitCount = NutsBoltsRules.moveUnits(
                                                        state.bolts,
                                                        action.from,
                                                        action.to,
                                                        NutsBoltsRules.capacityFor(state.puzzle.pack),
                                                    ),
                                                )
                                            }
                                        }
                                        BoltTapFeedback.NONE -> Unit
                                    }
                                },
                            )
                        }
                    }
                }
            }
            val moving = pendingMove
            if (moving != null && !options.reduceMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawMovingRun(
                        state = state,
                        move = moving,
                        rows = metrics.rows,
                        boltWidthDp = metrics.boltWidthDp,
                        boltHeightDp = metrics.boltHeightDp,
                        selectionLiftDp = metrics.selectionLiftDp,
                        horizontalGapDp = metrics.horizontalGapDp,
                        verticalGapDp = metrics.verticalGapDp,
                        progress = transferProgress.value,
                        liftHeightDp = metrics.selectionLiftDp + metrics.boltHeightDp * 0.28f,
                        colors = colors,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoltItem(
    boltIndex: Int,
    bolt: List<Int>,
    capacity: Int,
    isSelected: Boolean,
    selectionLiftDp: Float,
    shakeNutLift: Boolean,
    shakeOffset: Float,
    isHinted: Boolean,
    isLegalDestination: Boolean,
    movingUnits: Int,
    shineProgress: Float,
    metrics: BoltGridMetrics,
    reduceMotion: Boolean,
    colors: WitgridColors,
    onClick: () -> Unit,
) {
    val liftProgress by animateFloatAsState(
        targetValue = if (isSelected || shakeNutLift) 1f else 0f,
        animationSpec = tween(NutsBoltsMotion.selectionDurationMillis(reduceMotion), easing = NutsBoltsMotion.selectionEasing()),
        label = "nut-lift",
    )
    val content = describeBolt(boltIndex, bolt, isSelected)
    Box(
        modifier = Modifier
            .testTag("nutsbolts-bolt-$boltIndex")
            .width(metrics.boltWidthDp.dp)
            .height((metrics.boltHeightDp + metrics.selectionLiftDp).dp)
            .sizeIn(minWidth = Spacing.minTouchTarget, minHeight = Spacing.minTouchTarget)
            .graphicsLayer {
                rotationZ = if (isSelected && !reduceMotion) -1.5f else 0f
                translationX = shakeOffset * metrics.boltWidthDp.dp.toPx() * 0.12f
            }
            .semantics {
                selected = isSelected
                contentDescription = content
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(
            modifier = Modifier
                .width(metrics.boltWidthDp.dp)
                .height(metrics.boltHeightDp.dp),
        ) {
            drawBolt(bolt, capacity, isSelected, isHinted, isLegalDestination, movingUnits, liftProgress, selectionLiftDp, shineProgress, colors)
        }
    }
}

@Composable
private fun describeBolt(index: Int, bolt: List<Int>, isSelected: Boolean): String {
    val contents = if (bolt.isEmpty()) {
        stringResource(R.string.nutsbolts_bolt_empty_accessibility)
    } else {
        val colourDescriptions = mutableListOf<String>()
        for (colour in bolt) {
            colourDescriptions += stringResource(R.string.nutsbolts_region_accessibility, nutsBoltsRegionMark(colour))
        }
        stringResource(
            R.string.nutsbolts_bolt_colours_accessibility,
            colourDescriptions.joinToString(),
        )
    }
    val description = stringResource(R.string.nutsbolts_bolt_accessibility, index + 1, contents)
    return if (isSelected) {
        stringResource(R.string.nutsbolts_bolt_selected_accessibility, description)
    } else {
        description
    }
}

private fun DrawScope.drawBolt(
    bolt: List<Int>,
    capacity: Int,
    isSelected: Boolean,
    isHinted: Boolean,
    isLegalDestination: Boolean,
    movingUnits: Int,
    liftProgress: Float,
    selectionLiftDp: Float,
    shineProgress: Float,
    colors: WitgridColors,
) {
    val outline = when {
        isSelected || isHinted -> colors.accent
        isLegalDestination -> colors.accent.copy(alpha = 0.72f)
        else -> colors.ink.copy(alpha = 0.68f)
    }
    val widthPx = size.width
    val stemWidth = widthPx * 0.34f
    val stemLeft = (widthPx - stemWidth) / 2f
    val top = 12.dp.toPx()
    val bottom = size.height - 7.dp.toPx()
    val unitHeight = (bottom - top) / capacity
    val nutWidth = widthPx * 0.82f

    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(colors.ink.copy(alpha = 0.55f), Color.LightGray, Color.White.copy(alpha = 0.9f), Color.LightGray, colors.ink.copy(alpha = 0.55f)), stemLeft, stemLeft + stemWidth),
        topLeft = Offset(stemLeft, top),
        size = Size(stemWidth, bottom - top),
        cornerRadius = CornerRadius(stemWidth * 0.18f),
    )
    clipRect(stemLeft, top, stemLeft + stemWidth, bottom) {
        var threadY = top - stemWidth
        while (threadY < bottom) {
            drawLine(colors.ink.copy(alpha = 0.55f), Offset(stemLeft, threadY + stemWidth), Offset(stemLeft + stemWidth, threadY), strokeWidth = 1.dp.toPx())
            threadY += stemWidth * 0.48f
        }
    }
    drawRoundRect(colors.ink.copy(alpha = 0.55f), Offset(stemLeft - stemWidth * 0.13f, top - 3.dp.toPx()), Size(stemWidth * 1.26f, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
    drawRoundRect(Brush.horizontalGradient(listOf(colors.mutedInk, Color.LightGray, Color.White, Color.LightGray, colors.mutedInk), stemLeft, stemLeft + stemWidth * 1.26f), Offset(stemLeft - stemWidth * 0.13f, top - 4.dp.toPx()), Size(stemWidth * 1.26f, 7.dp.toPx()), CornerRadius(4.dp.toPx()))
    bolt.take((bolt.size - movingUnits).coerceAtLeast(0)).forEachIndexed { level, colour ->
        val nutBottom = bottom - level * unitHeight
        val lift = if (level == bolt.lastIndex - movingUnits) selectionLiftDp.dp.toPx() * liftProgress else 0f
        val rect = androidx.compose.ui.geometry.Rect(
            left = (widthPx - nutWidth) / 2f,
            top = nutBottom - unitHeight * 0.84f - lift,
            right = (widthPx + nutWidth) / 2f,
            bottom = nutBottom - unitHeight * 0.08f - lift,
        )
        val nutColor = colors.regions.getOrNull(colour - 1)?.color ?: colors.accent
        drawHexNut(rect, nutColor, colors.ink, nutsBoltsRegionMark(colour))
        if (bolt.size == capacity && bolt.distinct().size == 1 && shineProgress < 1f) {
            val sweepX = rect.left + rect.width * shineProgress
            drawLine(Color.White.copy(alpha = 0.8f), Offset(sweepX, rect.top), Offset(sweepX + rect.height * 0.45f, rect.bottom), strokeWidth = rect.height * 0.14f)
        }
    }
    drawSticker(
        topLeft = Offset(widthPx * 0.04f, bottom - 2.dp.toPx()),
        size = Size(widthPx * 0.92f, 10.dp.toPx()),
        cornerRadius = 5.dp.toPx(),
        colors = stickerColorsFor(colors.cardEdge),
        outlineWidth = 1.dp.toPx(),
        lipHeight = 2.dp.toPx(),
    )
    if (isLegalDestination) {
        drawCircle(outline, radius = 3.dp.toPx(), center = Offset(widthPx / 2f, 3.dp.toPx()))
    }
}

private fun DrawScope.drawHexNut(rect: androidx.compose.ui.geometry.Rect, fill: Color, ink: Color, mark: Char) {
    val bevel = rect.height * 0.28f
    val path = Path().apply {
        moveTo(rect.left + bevel, rect.top)
        lineTo(rect.right - bevel, rect.top)
        lineTo(rect.right, rect.top + rect.height * 0.32f)
        lineTo(rect.right - bevel * 0.55f, rect.bottom - rect.height * 0.12f)
        lineTo(rect.right - bevel, rect.bottom)
        lineTo(rect.left + bevel, rect.bottom)
        lineTo(rect.left + bevel * 0.55f, rect.bottom - rect.height * 0.12f)
        lineTo(rect.left, rect.top + rect.height * 0.32f)
        close()
    }
    val lighter = Color(
        red = (fill.red + (1f - fill.red) * 0.28f).coerceIn(0f, 1f),
        green = (fill.green + (1f - fill.green) * 0.28f).coerceIn(0f, 1f),
        blue = (fill.blue + (1f - fill.blue) * 0.28f).coerceIn(0f, 1f),
        alpha = fill.alpha,
    )
    drawPath(path, fill)
    val topFace = Path().apply {
        moveTo(rect.left + bevel, rect.top)
        lineTo(rect.right - bevel, rect.top)
        lineTo(rect.right - bevel * 0.32f, rect.top + rect.height * 0.28f)
        lineTo(rect.left + bevel * 0.32f, rect.top + rect.height * 0.28f)
        close()
    }
    drawPath(topFace, lighter)
    drawRoundRect(lighter.copy(alpha = 0.48f), Offset(rect.left + bevel * 0.35f, rect.top + rect.height * 0.4f), Size(rect.width - bevel * 0.7f, rect.height * 0.2f), CornerRadius(rect.height * 0.08f))
    drawRoundRect(ink.copy(alpha = 0.28f), Offset(rect.left + bevel * 0.55f, rect.bottom - rect.height * 0.16f), Size(rect.width - bevel * 1.1f, rect.height * 0.12f), CornerRadius(rect.height * 0.05f))
    drawPath(path, ink.copy(alpha = 0.85f), style = Stroke(width = 1.5.dp.toPx()))
    drawIntoCanvas { canvas ->
        val paint = nutMarkPaint.apply {
            color = ink.toArgb()
            textSize = rect.height * 0.58f
        }
        val label = mark.toString()
        val width = paint.measureText(label).coerceAtLeast(1f)
        val height = (paint.descent() - paint.ascent()).coerceAtLeast(1f)
        paint.textSize *= minOf(1f, rect.width * 0.8f / width, rect.height * 0.8f / height)
        val baseline = rect.center.y - (paint.ascent() + paint.descent()) / 2f
        canvas.nativeCanvas.drawText(label, rect.center.x, baseline, paint)
    }
}

// One shared paint: drawing runs on the main thread, and building a Paint and a bold Typeface per nut
// on every flight frame was the main per-frame cost.
// Lazy so JVM unit tests that call functions in this file never build an Android Paint.
private val nutMarkPaint by lazy(LazyThreadSafetyMode.NONE) {
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
}

internal fun nutsBoltsRegionMark(colour: Int): Char {
    require(colour in 1..8)
    return 'A' + colour - 1
}

private data class PendingBoltMove(val action: NutsBoltsAction, val startBolts: List<List<Int>>, val unitCount: Int)

private fun DrawScope.drawMovingRun(
    state: NutsBoltsState,
    move: PendingBoltMove,
    rows: List<List<Int>>,
    boltWidthDp: Float,
    boltHeightDp: Float,
    selectionLiftDp: Float,
    horizontalGapDp: Float,
    verticalGapDp: Float,
    progress: Float,
    liftHeightDp: Float,
    colors: WitgridColors,
) {
    val capacity = NutsBoltsRules.capacityFor(state.puzzle.pack)
    val itemHeight = boltHeightDp + selectionLiftDp
    val fullHeight = rows.size * itemHeight + (rows.size - 1) * verticalGapDp
    val unitHeight = boltHeightDp / capacity
    val nutWidth = boltWidthDp * 0.76f
    val nutHeight = unitHeight * 0.76f
    val colour = NutsBoltsBoardInput.movingRunColour(state, move.action) ?: return
    if (move.action.from !in state.bolts.indices || move.action.to !in state.bolts.indices) return

    fun boltPosition(index: Int, level: Float): Offset {
        val rowIndex = rows.indexOfFirst { index in it }
        val row = rows[rowIndex]
        val columnIndex = row.indexOf(index)
        val rowWidth = row.size * boltWidthDp + (row.size - 1) * horizontalGapDp
        val centerX = (size.width / density - rowWidth) / 2f +
            columnIndex * (boltWidthDp + horizontalGapDp) + boltWidthDp / 2f
        val rowTop = (size.height / density - fullHeight) / 2f + rowIndex * (itemHeight + verticalGapDp)
        val centerY = rowTop + itemHeight - (state.bolts[index].size - level) * unitHeight
        return Offset(centerX * density, centerY * density)
    }

    val from = boltPosition(move.action.from, move.unitCount / 2f)
    val to = boltPosition(move.action.to, -move.unitCount / 2f)
    val arcPoint = NutsBoltsMotion.arcPosition(
        NutsBoltsPoint(from.x, from.y),
        NutsBoltsPoint(to.x, to.y),
        progress,
        liftHeightDp * density,
    )
    val center = Offset(arcPoint.x, arcPoint.y)
    val fill = colors.regions.getOrNull(colour - 1)?.color ?: colors.accent
    for (unit in 0 until move.unitCount) {
        val unitCenter = Offset(
            center.x,
            center.y + (unit - (move.unitCount - 1) / 2f) * unitHeight * density,
        )
        val rect = androidx.compose.ui.geometry.Rect(
            left = unitCenter.x - nutWidth * density / 2f,
            top = unitCenter.y - nutHeight * density / 2f,
            right = unitCenter.x + nutWidth * density / 2f,
            bottom = unitCenter.y + nutHeight * density / 2f,
        )
        val wobble = kotlin.math.sin(progress * Math.PI * 2.0).toFloat() * 8f
        val landingBounce = if (progress > 0.84f) kotlin.math.sin(((progress - 0.84f) / 0.16f) * Math.PI).toFloat() * 0.08f else 0f
        scale(1f + landingBounce, pivot = unitCenter) {
            rotate(wobble, pivot = unitCenter) {
                drawHexNut(rect, fill, colors.ink, nutsBoltsRegionMark(colour))
            }
        }
    }
}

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
