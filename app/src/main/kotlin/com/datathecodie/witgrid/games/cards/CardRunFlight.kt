package com.datathecodie.witgrid.games.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.text.TextMeasurer
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun cardMoveDurationMillis(reduceMotion: Boolean): Int = if (reduceMotion) 0 else 180

internal data class CardRunFlight(
    val cards: List<Card>,
    val start: Offset,
    val destination: Offset,
) {
    fun positionAt(progress: Float): Offset = lerp(start, destination, progress)
}

/**
 * Draws a run between two top-left positions in the same parent, in pixels.
 * The caller owns the pile state and removes the flight in [onArrival].
 */
@Composable
internal fun FlyCardRunToPile(
    flight: CardRunFlight,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    reduceMotion: Boolean,
    durationMillis: Int = cardMoveDurationMillis(reduceMotion),
    onArrival: () -> Unit,
) {
    val latestOnArrival = rememberUpdatedState(onArrival)
    val progress = remember(flight, reduceMotion) { Animatable(0f) }
    LaunchedEffect(progress) {
        if (!reduceMotion) {
            progress.animateTo(1f, tween(durationMillis = durationMillis))
        }
        latestOnArrival.value()
    }
    if (!reduceMotion) {
        CardRunOverlay(flight.cards, { flight.positionAt(progress.value) }, metrics, colors, textMeasurer, selected = false)
    }
}
