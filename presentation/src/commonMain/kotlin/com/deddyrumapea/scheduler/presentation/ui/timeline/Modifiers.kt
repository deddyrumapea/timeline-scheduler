package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DashLength = 5.dp
private const val DashGapRatio = 0.7f
private const val PinchPointerCount = 2

fun Modifier.dashedBorder(
    color: Color,
    width: Dp,
    radius: Dp,
): Modifier = drawBehind {
    val strokeWidth = width.toPx()
    val dashLength = DashLength.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(
            x = strokeWidth / 2,
            y = strokeWidth / 2,
        ),
        size = Size(
            width = size.width - strokeWidth,
            height = size.height - strokeWidth,
        ),
        cornerRadius = CornerRadius(x = radius.toPx()),
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(
                    dashLength,
                    dashLength * DashGapRatio,
                ),
            ),
        ),
    )
}

/**
 * Two finger pinch, reported as a zoom factor and the focal x between the fingers.
 *
 * Listens in the Initial pass so it sees events before the bars and the scrollable, and only
 * consumes once a second finger is down. One finger gestures pass through untouched.
 */
@Composable
fun Modifier.pinchToZoom(
    enabled: Boolean,
    onZoom: (zoom: Float, focalX: Float) -> Unit,
): Modifier {
    val currentOnZoom by rememberUpdatedState(newValue = onZoom)
    val currentEnabled by rememberUpdatedState(newValue = enabled)
    // Always installed, gated by state: dropping the modifier while a drag starts would change the
    // ancestor's modifier chain mid-gesture and cancel the drag.
    return pointerInput(key1 = Unit) {
        awaitEachGesture {
            awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            do {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                if (currentEnabled && event.changes.count { it.pressed } >= PinchPointerCount) {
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
