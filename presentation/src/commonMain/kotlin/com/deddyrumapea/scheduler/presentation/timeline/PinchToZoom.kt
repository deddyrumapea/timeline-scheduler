package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

private const val PinchPointerCount = 2

@Composable
fun Modifier.pinchToZoom(
    enabled: Boolean,
    onZoom: (zoomFactor: Float, focalXBetweenFingers: Float) -> Unit,
): Modifier {
    val currentOnZoom by rememberUpdatedState(newValue = onZoom)
    val currentEnabled by rememberUpdatedState(newValue = enabled)
    // Always installed and gated by state: changing the modifier chain mid-gesture cancels the drag.
    return pointerInput(key1 = Unit) {
        awaitEachGesture {
            awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            do {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val isPinching = event.changes.count { it.pressed } >= PinchPointerCount
                if (currentEnabled && isPinching) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        currentOnZoom(
                            zoom,
                            event.calculateCentroid(useCurrent = true).x,
                        )
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}
