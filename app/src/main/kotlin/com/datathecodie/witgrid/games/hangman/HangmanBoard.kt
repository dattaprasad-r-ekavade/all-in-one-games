package com.datathecodie.witgrid.games.hangman

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun HangmanBoard(
    state: HangmanState,
    onAction: (HangmanAction) -> Unit,
    onUndo: () -> Unit,
    options: HangmanBoardOptions = LocalHangmanBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val highlighted = LocalBoardHighlightCells.current
    val letters = HangmanBoardInput.visibleLetters(state)
    val candleStates = HangmanBoardInput.candles(state)
    val guessesLeft = HangmanBoardInput.wrongGuessesLeft(state)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value
        val slots = HangmanBoardLayout.slots(widthDp, letters.size)
        val candleMetrics = HangmanBoardLayout.candles(widthDp, candleStates.size, heightDp)
        val keys = HangmanBoardLayout.keys(widthDp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            MetricRows(
                count = letters.size,
                metrics = slots,
            ) { index ->
                val letter = letters[index]
                val spoken = HangmanBoardInput.slotLabel(letter)
                val label = if (spoken.args.isEmpty()) {
                    stringResource(spoken.stringResId)
                } else {
                    stringResource(spoken.stringResId, *spoken.args.toTypedArray())
                }
                LetterSlot(
                    letter = letter,
                    label = label,
                    sizeDp = slots.itemSizeDp,
                    modifier = Modifier.testTag("hangman-slot-$index"),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                MetricRows(
                    count = candleStates.size,
                    metrics = candleMetrics,
                ) { index ->
                    val burned = candleStates[index]
                    val label = stringResource(
                        HangmanBoardInput.candleLabelRes(burned),
                        index + 1,
                        candleStates.size,
                    )
                    CandleFace(
                        burned = burned,
                        label = label,
                        widthDp = candleMetrics.itemSizeDp,
                        modifier = Modifier.testTag("hangman-candle-$index"),
                    )
                }
                Text(
                    text = stringResource(R.string.hangman_wrong_left, guessesLeft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hangman-status"),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            MetricRows(
                count = HangmanBoardInput.ALPHABET.length,
                metrics = keys,
            ) { index ->
                val letter = HangmanBoardInput.ALPHABET[index]
                val mark = HangmanBoardInput.keyMark(state, letter)
                val action = HangmanBoardInput.guess(state, letter)
                val label = stringResource(HangmanBoardInput.keyLabelRes(mark), letter.toString())
                LetterKey(
                    letter = letter,
                    mark = mark,
                    hinted = HangmanBoardInput.isHinted(letter, highlighted),
                    label = label,
                    enabled = action != null,
                    sizeDp = keys.itemSizeDp,
                    onClick = {
                        val chosen = action ?: return@LetterKey
                        if (HangmanBoardInput.wouldBeCorrect(state, letter)) {
                            haptics.placement()
                        } else {
                            haptics.mark()
                        }
                        onAction(chosen)
                    },
                )
            }
        }
    }
}

@Composable
private fun MetricRows(
    count: Int,
    metrics: HangmanFlowMetrics,
    item: @Composable (index: Int) -> Unit,
) {
    val rows = (count + metrics.columns - 1) / metrics.columns
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.gapDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        repeat(rows) { row ->
            val start = row * metrics.columns
            val end = minOf(start + metrics.columns, count)
            Row(
                horizontalArrangement = Arrangement.spacedBy(metrics.gapDp.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (index in start until end) {
                    item(index)
                }
            }
        }
    }
}

@Composable
private fun CandleFace(
    burned: Boolean,
    label: String,
    widthDp: Float,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    Box(
        modifier = modifier
            .size(width = widthDp.dp, height = (widthDp * 1.75f).dp)
            .semantics { contentDescription = label },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCandle(burned, colors)
        }
    }
}

@Composable
private fun LetterSlot(
    letter: Char?,
    label: String,
    sizeDp: Float,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawSlotFace(letter != null, colors)
        }
        if (letter != null) {
            FittedLetter(letter, sizeDp)
        }
    }
}

@Composable
private fun LetterKey(
    letter: Char,
    mark: HangmanKeyMark,
    hinted: Boolean,
    label: String,
    enabled: Boolean,
    sizeDp: Float,
    onClick: () -> Unit,
) {
    val colors = WitgridTheme.colors
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag("hangman-key-$letter")
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawKeyFace(mark, hinted, colors)
        }
        FittedLetter(letter, sizeDp)
    }
}

@Composable
private fun FittedLetter(letter: Char, boxDp: Float) {
    // toSp() divides by font scale, so a scale of 2.0 keeps the glyph at this dp size inside the box.
    val fontSize = with(LocalDensity.current) { HangmanBoardLayout.letterSizeDp(boxDp).dp.toSp() }
    Text(
        text = letter.toString(),
        modifier = Modifier.clearAndSetSemantics { },
        color = WitgridTheme.colors.ink,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = fontSize,
            lineHeight = fontSize,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

private fun DrawScope.drawCandle(burned: Boolean, colors: WitgridColors) {
    val bodyWidth = size.width * 0.46f
    val left = (size.width - bodyWidth) / 2f
    val stroke = size.minDimension * 0.06f
    if (burned) {
        val stubTop = size.height * 0.62f
        drawRoundRect(
            color = colors.mutedInk,
            topLeft = Offset(left, stubTop),
            size = Size(bodyWidth, size.height * 0.28f),
            cornerRadius = CornerRadius(bodyWidth * 0.2f),
        )
        drawLine(
            color = colors.ink,
            start = Offset(size.width * 0.32f, size.height * 0.4f),
            end = Offset(size.width * 0.68f, size.height * 0.56f),
            strokeWidth = stroke,
        )
        drawLine(
            color = colors.ink,
            start = Offset(size.width * 0.68f, size.height * 0.4f),
            end = Offset(size.width * 0.32f, size.height * 0.56f),
            strokeWidth = stroke,
        )
        return
    }
    drawRoundRect(
        color = colors.card,
        topLeft = Offset(left, size.height * 0.4f),
        size = Size(bodyWidth, size.height * 0.5f),
        cornerRadius = CornerRadius(bodyWidth * 0.16f),
    )
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(left, size.height * 0.4f),
        size = Size(bodyWidth, size.height * 0.5f),
        cornerRadius = CornerRadius(bodyWidth * 0.16f),
        style = Stroke(stroke),
    )
    val flame = Path().apply {
        moveTo(size.width / 2f, size.height * 0.08f)
        lineTo(size.width * 0.68f, size.height * 0.4f)
        lineTo(size.width * 0.32f, size.height * 0.4f)
        close()
    }
    drawPath(flame, colors.accent)
    drawPath(flame, colors.ink, style = Stroke(stroke))
}

private fun DrawScope.drawSlotFace(revealed: Boolean, colors: WitgridColors) {
    val radius = CornerRadius(size.minDimension * 0.16f)
    drawRoundRect(color = colors.card, cornerRadius = radius)
    drawRoundRect(color = colors.ink, cornerRadius = radius, style = Stroke(size.minDimension * 0.045f))
    if (!revealed) {
        drawLine(
            color = colors.ink,
            start = Offset(size.width * 0.18f, size.height * 0.78f),
            end = Offset(size.width * 0.82f, size.height * 0.78f),
            strokeWidth = size.minDimension * 0.06f,
        )
    }
}

private fun DrawScope.drawKeyFace(mark: HangmanKeyMark, hinted: Boolean, colors: WitgridColors) {
    val stroke = if (hinted) size.minDimension * 0.08f else size.minDimension * 0.045f
    val outline = if (hinted) colors.accent else colors.ink
    when (mark) {
        HangmanKeyMark.UNUSED -> {
            val radius = CornerRadius(size.minDimension * 0.18f)
            drawRoundRect(colors.card, cornerRadius = radius)
            drawRoundRect(outline, cornerRadius = radius, style = Stroke(stroke))
        }
        HangmanKeyMark.CORRECT -> {
            val radius = size.minDimension * 0.42f
            drawCircle(colors.accentSoft, radius)
            drawCircle(outline, radius, style = Stroke(stroke))
        }
        HangmanKeyMark.WRONG -> {
            val diamond = diamondPath()
            drawPath(diamond, colors.cardEdge)
            drawPath(diamond, outline, style = Stroke(stroke))
            drawLine(
                colors.ink,
                Offset(size.width * 0.72f, size.height * 0.22f),
                Offset(size.width * 0.88f, size.height * 0.38f),
                strokeWidth = stroke,
            )
            drawLine(
                colors.ink,
                Offset(size.width * 0.88f, size.height * 0.22f),
                Offset(size.width * 0.72f, size.height * 0.38f),
                strokeWidth = stroke,
            )
        }
    }
    if (hinted) {
        val tip = size.minDimension * 0.28f
        val corner = Path().apply {
            moveTo(0f, 0f)
            lineTo(tip, 0f)
            lineTo(0f, tip)
            close()
        }
        drawPath(corner, colors.ink)
    }
}

private fun DrawScope.diamondPath(): Path = Path().apply {
    val inset = size.minDimension * 0.08f
    moveTo(size.width / 2f, inset)
    lineTo(size.width - inset, size.height / 2f)
    lineTo(size.width / 2f, size.height - inset)
    lineTo(inset, size.height / 2f)
    close()
}
