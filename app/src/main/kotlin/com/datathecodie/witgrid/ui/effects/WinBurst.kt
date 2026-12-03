package com.datathecodie.witgrid.ui.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.datathecodie.witgrid.ui.style.motionDuration
import com.datathecodie.witgrid.ui.theme.WitgridTheme

private val BURST_COLORS = listOf(
    Color(0xFFFFC857),
    Color(0xFFFF6B6B),
    Color(0xFF45C4B0),
    Color(0xFF78A9FF),
)

/** Draws a brief, deterministic burst when a result changes to a win. */
@Composable
fun WinBurst(trigger: Any?, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    val accent = WitgridTheme.colors.accent
    val colors = remember(accent) { listOf(accent) + BURST_COLORS }
    // Saved across rotation so a burst plays once per result, not again on every recreation.
    var playedFor by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(trigger, reduceMotion) {
        if (trigger != null && !reduceMotion && playedFor != trigger.hashCode()) {
            playedFor = trigger.hashCode()
            progress.snapTo(0f)
            progress.animateTo(1f, tween(motionDuration(BURST_DURATION_MILLIS, reduceMotion)))
        } else {
            progress.snapTo(1f)
        }
    }
    if (trigger == null || reduceMotion) return

    Canvas(modifier.fillMaxSize()) {
        drawBurst(progress.value, trigger.hashCode(), colors)
    }
}

private fun DrawScope.drawBurst(progress: Float, seed: Int, colors: List<Color>) {
    if (progress >= 1f) return
    val centerX = size.width / 2f
    val startY = size.height * 0.28f
    val travelScale = size.minDimension.coerceAtMost(500f)
    val fade = (1f - progress).coerceIn(0f, 1f)

    repeat(PIECE_COUNT) { index ->
        val mixed = mixSeed(seed, index)
        val horizontal = ((mixed and 0x3FF) / 511.5f - 1f) * travelScale * 0.44f
        val upward = 0.12f + ((mixed ushr 10) and 0xFF) / 255f * 0.30f
        val gravity = progress * progress * travelScale * 0.34f
        val x = centerX + horizontal * progress
        val y = startY - upward * travelScale * (1f - progress) + gravity
        val pieceSize = travelScale * (0.018f + ((mixed ushr 18) and 0xF) / 1000f)
        val color = colors[(mixed ushr 22).toInt() % colors.size]
            .copy(alpha = fade * colorAlpha(colorIndex = index))
        val rotation = ((mixed ushr 26) and 0x7F) - 63
        rotate(rotation.toFloat() * progress, pivot = Offset(x, y)) {
            if (index % 3 == 0) {
                drawCircle(color, pieceSize * 0.42f, Offset(x, y))
            } else {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x - pieceSize * 0.48f, y - pieceSize * 0.26f),
                    size = Size(pieceSize * 0.96f, pieceSize * 0.52f),
                    cornerRadius = CornerRadius(pieceSize * 0.2f),
                )
                drawRoundRect(
                    color = color.copy(
                        red = color.red * 0.2f,
                        green = color.green * 0.2f,
                        blue = color.blue * 0.2f,
                        alpha = fade * 0.8f,
                    ),
                    topLeft = Offset(x - pieceSize * 0.48f, y - pieceSize * 0.26f),
                    size = Size(pieceSize * 0.96f, pieceSize * 0.52f),
                    cornerRadius = CornerRadius(pieceSize * 0.2f),
                    style = Stroke(width = (pieceSize * 0.06f).coerceAtLeast(1f)),
                )
            }
        }
    }
}

private fun mixSeed(seed: Int, index: Int): Int {
    var value = seed + index * -1640531527
    value = (value xor (value ushr 16)) * -2048144789
    value = (value xor (value ushr 13)) * -1028477387
    return value xor (value ushr 16)
}

private fun colorAlpha(colorIndex: Int): Float = 0.72f + (colorIndex % 5) * 0.056f

private const val PIECE_COUNT = 24
private const val BURST_DURATION_MILLIS = 1_200
