package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private val EdgeZone = 48.dp
private val MaxAutoScrollSpeedPerSecond = 900.dp
private const val NanosPerSecond = 1_000_000_000f

@Composable
internal fun EdgeAutoScroll(
    state: TimelineState,
    isDragRunning: Boolean,
    session: () -> DragSession?,
    onAutoScrolled: (scrolledPx: Float) -> Unit,
) {
    val density = LocalDensity.current
    LaunchedEffect(key1 = isDragRunning) {
        if (!isDragRunning) return@LaunchedEffect
        val zonePx = with(density) { EdgeZone.toPx() }
        val maxSpeedPx = with(density) { MaxAutoScrollSpeedPerSecond.toPx() }
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val liveSession = session()
                if (lastFrameNanos != 0L && liveSession != null && liveSession.fingerMoved) {
                    val elapsedSeconds = (frameNanos - lastFrameNanos) / NanosPerSecond
                    val signedDepth = signedDepthIntoEdgeZone(
                        pointerX = liveSession.pointerViewportX,
                        viewportWidth = state.viewportWidth,
                        zonePx = zonePx,
                    )
                    if (signedDepth != 0f) {
                        val scrolledPx = state.scrollByReturningConsumed(delta = signedDepth * maxSpeedPx * elapsedSeconds)
                        if (scrolledPx != 0f) onAutoScrolled(scrolledPx)
                    }
                }
                lastFrameNanos = frameNanos
            }
        }
    }
}

private fun signedDepthIntoEdgeZone(
    pointerX: Float,
    viewportWidth: Float,
    zonePx: Float,
): Float = when {
    pointerX < zonePx -> -(zonePx - pointerX) / zonePx
    pointerX > viewportWidth - zonePx -> (pointerX - (viewportWidth - zonePx)) / zonePx
    else -> 0f
}.coerceIn(
    -1f,
    1f,
)
