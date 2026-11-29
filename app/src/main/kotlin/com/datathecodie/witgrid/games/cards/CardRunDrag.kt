package com.datathecodie.witgrid.games.cards

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration

@Composable
internal fun <Hit : Any, Source : Any> Modifier.cardRunDrag(
    boardKey: Any,
    hitAt: (xDp: Float, yDp: Float, forDrop: Boolean) -> Hit?,
    sourceAt: (Hit) -> Source?,
    onTap: (Hit) -> Unit,
    onDrag: (Source, Offset) -> Unit,
    onDrop: (Source, Hit) -> Unit,
    onDragEnd: () -> Unit,
): Modifier {
    val viewConfiguration = LocalViewConfiguration.current
    val latestHitAt = rememberUpdatedState(hitAt)
    val latestSourceAt = rememberUpdatedState(sourceAt)
    val latestOnTap = rememberUpdatedState(onTap)
    val latestOnDrag = rememberUpdatedState(onDrag)
    val latestOnDrop = rememberUpdatedState(onDrop)
    val latestOnDragEnd = rememberUpdatedState(onDragEnd)

    return pointerInput(boardKey, viewConfiguration) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val start = latestHitAt.value(down.position.x.toDp().value, down.position.y.toDp().value, false)
                ?: return@awaitEachGesture
            val candidate = latestSourceAt.value(start)
            var source: Source? = null
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (change.isConsumed) return@awaitEachGesture

                    val position = change.position
                    if (source == null && (position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        source = candidate
                    }
                    val activeSource = source
                    if (activeSource != null) {
                        latestOnDrag.value(activeSource, position)
                        change.consume()
                    }

                    if (!change.pressed) {
                        if (activeSource == null) {
                            latestOnTap.value(start)
                        } else {
                            val target = latestHitAt.value(position.x.toDp().value, position.y.toDp().value, true)
                            if (target != null) latestOnDrop.value(activeSource, target)
                        }
                        break
                    }
                }
            } finally {
                if (source != null) latestOnDragEnd.value()
            }
        }
    }
}
